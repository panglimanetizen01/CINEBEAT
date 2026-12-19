import { spawn, spawnSync } from "node:child_process";
import { mkdtemp, rm, statfs } from "node:fs/promises";
import { tmpdir } from "node:os";
import { join } from "node:path";
import net from "node:net";
import { setTimeout as delay } from "node:timers/promises";

function reservePort() {
  return new Promise((resolve, reject) => {
    const server = net.createServer();
    server.once("error", reject);
    server.listen(0, "127.0.0.1", () => {
      const port = server.address().port;
      server.close(error => error ? reject(error) : resolve(port));
    });
  });
}

async function waitFor(label, probe, timeoutMs = 60_000) {
  const deadline = Date.now() + timeoutMs;
  let lastError;
  while (Date.now() < deadline) {
    try {
      const value = await probe();
      if (value) return value;
    } catch (error) {
      lastError = error;
    }
    await delay(250);
  }
  throw new Error(`Timed out waiting for ${label}`, { cause: lastError });
}

function stopProcess(child) {
  if (!child?.pid) return;
  try {
    if (process.platform !== "win32") process.kill(-child.pid, "SIGTERM");
    else child.kill("SIGTERM");
  } catch { /* Process already exited. */ }
}

function chooseChrome() {
  for (const candidate of ["google-chrome", "google-chrome-stable", "chromium", "chromium-browser"]) {
    const result = spawnSync(candidate, ["--version"], { encoding: "utf8" });
    if (result.status === 0) return candidate;
  }
  throw new Error("Chromium is required for the Desktop browser integration test.");
}

function connectCdp(url) {
  const socket = new WebSocket(url);
  let nextId = 0;
  const pending = new Map();
  socket.addEventListener("message", event => {
    const message = JSON.parse(String(event.data));
    if (!message.id) return;
    const request = pending.get(message.id);
    if (!request) return;
    pending.delete(message.id);
    clearTimeout(request.timer);
    if (message.error) request.reject(new Error(message.error.message));
    else request.resolve(message.result);
  });
  const ready = new Promise((resolve, reject) => {
    socket.addEventListener("open", resolve, { once: true });
    socket.addEventListener("error", reject, { once: true });
  });
  return {
    async ready() { await ready; },
    call(method, params = {}) {
      const id = ++nextId;
      return new Promise((resolve, reject) => {
        const timer = setTimeout(() => {
          pending.delete(id);
          reject(new Error(`CDP command timed out: ${method}`));
        }, 30_000);
        pending.set(id, { resolve, reject, timer });
        socket.send(JSON.stringify({ id, method, params }));
      });
    },
    close() { socket.close(); },
  };
}

async function evaluate(cdp, expression) {
  const response = await cdp.call("Runtime.evaluate", {
    expression,
    awaitPromise: true,
    returnByValue: true,
    userGesture: true,
  });
  if (response.exceptionDetails) {
    throw new Error(response.exceptionDetails.exception?.description ?? response.exceptionDetails.text);
  }
  return response.result?.value;
}

const desktopDir = new URL("../desktop/", import.meta.url);
const chrome = chooseChrome();
const devPort = await reservePort();
const debugPort = await reservePort();
const profileRoot = process.env.CINEBEAT_CHROME_PROFILE_ROOT ?? tmpdir();
const requireQuotaTest = process.env.CINEBEAT_REQUIRE_QUOTA_TEST === "1";
const profileFs = await statfs(profileRoot);
const profileFsBytes = Number(profileFs.blocks) * Number(profileFs.bsize);
if (requireQuotaTest && (profileFsBytes < 48 * 1024 * 1024 || profileFsBytes > 96 * 1024 * 1024)) {
  throw new Error(`Quota integration requires a bounded 48–96 MiB profile filesystem; ${profileRoot} has ${profileFsBytes} bytes.`);
}
const profileDir = await mkdtemp(join(profileRoot, "cinebeat-chrome-"));
const devServer = spawn("npm", ["run", "dev", "--", "--host", "127.0.0.1", "--port", String(devPort), "--strictPort"], {
  cwd: desktopDir,
  detached: true,
  stdio: "ignore",
});
let browser;
let cdp;
try {
  await waitFor("Vite development server", async () => {
    const response = await fetch(`http://127.0.0.1:${devPort}/`);
    return response.ok;
  });
  browser = spawn(chrome, [
    "--headless=new",
    "--no-sandbox",
    "--disable-gpu",
    "--disable-dev-shm-usage",
    "--no-first-run",
    "--no-default-browser-check",
    "--remote-allow-origins=*",
    `--remote-debugging-port=${debugPort}`,
    `--user-data-dir=${profileDir}`,
    "about:blank",
  ], { detached: true, stdio: "ignore" });
  const version = await waitFor("Chromium DevTools endpoint", async () => {
    const response = await fetch(`http://127.0.0.1:${debugPort}/json/version`);
    return response.ok ? response.json() : null;
  });
  const targetResponse = await fetch(
    `http://127.0.0.1:${debugPort}/json/new?${encodeURIComponent(`http://127.0.0.1:${devPort}/`)}`,
    { method: "PUT" },
  );
  if (!targetResponse.ok) throw new Error(`Could not create Chromium tab: HTTP ${targetResponse.status}`);
  const target = await targetResponse.json();
  cdp = connectCdp(target.webSocketDebuggerUrl);
  await cdp.ready();
  await cdp.call("Page.enable");
  await cdp.call("Runtime.enable");
  await waitFor("Desktop page load", async () => {
    return await evaluate(cdp, "document.readyState === 'complete'");
  });

  const imported = await evaluate(cdp, `(async () => {
    const { createDesktopMediaStore } = await import("/src/media/desktop-media-store.js");
    const sampleRate = 44100;
    const frames = 4410;
    const dataBytes = frames * 2;
    const wav = new ArrayBuffer(44 + dataBytes);
    const view = new DataView(wav);
    const ascii = (offset, value) => {
      for (let index = 0; index < value.length; index += 1) view.setUint8(offset + index, value.charCodeAt(index));
    };
    ascii(0, "RIFF");
    view.setUint32(4, 36 + dataBytes, true);
    ascii(8, "WAVE");
    ascii(12, "fmt ");
    view.setUint32(16, 16, true);
    view.setUint16(20, 1, true);
    view.setUint16(22, 1, true);
    view.setUint32(24, sampleRate, true);
    view.setUint32(28, sampleRate * 2, true);
    view.setUint16(32, 2, true);
    view.setUint16(34, 16, true);
    ascii(36, "data");
    view.setUint32(40, dataBytes, true);
    const bytes = new Int16Array(wav, 44);
    for (let index = 0; index < bytes.length; index += 1) bytes[index] = Math.round(Math.sin(index * 2 * Math.PI * 440 / sampleRate) * 8000);

    const store = createDesktopMediaStore();
    const storagePersistenceStatus = await store.requestPersistentStorage();
    const project = await store.createProject("Chromium IndexedDB integration");
    const firstFile = new File([wav], "browser-smoke.wav", { type: "audio/wav" });
    const first = await store.importAudioForProject(project.projectId, firstFile);
    const persisted = await store.getAudioBlob(project.projectId, first.audio.assetId);
    const secondFile = new File([wav], "replacement.wav", { type: "audio/wav" });
    const second = await store.importAudioForProject(project.projectId, secondFile);
    let oldAssetRemoved = false;
    try {
      await store.getAudioBlob(project.projectId, first.audio.assetId);
    } catch (error) {
      oldAssetRemoved = error.code === "ASSET_NOT_FOUND";
    }
    return {
      projectId: project.projectId,
      firstAssetId: first.audio.assetId,
      secondAssetId: second.audio.assetId,
      persistedBytes: persisted.size,
      decodedDurationMs: second.audio.durationMs,
      oldAssetRemoved,
      storagePersistenceStatus,
      projectCount: (await store.listProjects()).length,
    };
  })()`);
  if (!imported?.projectId || imported.persistedBytes !== 44 + 4410 * 2 ||
      imported.decodedDurationMs <= 0 || !imported.oldAssetRemoved ||
      !["granted", "denied", "unavailable"].includes(imported.storagePersistenceStatus) || imported.projectCount !== 1) {
    throw new Error(`Unexpected Desktop IndexedDB import result: ${JSON.stringify(imported)}`);
  }

  await cdp.call("Page.reload", { ignoreCache: true });
  await waitFor("Desktop reload", async () => await evaluate(
    cdp,
    "document.readyState === 'complete' && performance.getEntriesByType('navigation')[0]?.type === 'reload'",
  ));
  const restored = await evaluate(cdp, `(async () => {
    const { createDesktopMediaStore } = await import("/src/media/desktop-media-store.js");
    const store = createDesktopMediaStore();
    const projects = await store.listProjects();
    const project = projects.find(item => item.projectId === ${JSON.stringify(imported.projectId)});
    if (!project?.audio?.assetId) return { restored: false, projectCount: projects.length };
    const blob = await store.getAudioBlob(project.projectId, project.audio.assetId);
    return { restored: true, projectCount: projects.length, audioBytes: blob.size, audioName: project.audio.displayName };
  })()`);
  if (!restored?.restored || restored.audioBytes !== 44 + 4410 * 2 || restored.projectCount !== 1) {
    throw new Error(`Desktop IndexedDB did not survive a browser reload: ${JSON.stringify(restored)}`);
  }
  const quotaProject = await evaluate(cdp, `(async () => {
    const { createDesktopMediaStore } = await import("/src/media/desktop-media-store.js");
    return await createDesktopMediaStore().createProject("Chromium quota boundary");
  })()`);
  const quotaTest = await evaluate(cdp, `(async () => {
    const { createDesktopMediaStore } = await import("/src/media/desktop-media-store.js");
    const store = createDesktopMediaStore();
    const frames = 10_500_000;
    const channels = 2;
    const sampleRate = 44_100;
    const dataBytes = frames * channels * 2;
    const buffer = new ArrayBuffer(44 + dataBytes);
    const view = new DataView(buffer);
    const writeAscii = (offset, value) => {
      for (let index = 0; index < value.length; index += 1) {
        view.setUint8(offset + index, value.charCodeAt(index));
      }
    };
    writeAscii(0, "RIFF");
    view.setUint32(4, buffer.byteLength - 8, true);
    writeAscii(8, "WAVE");
    writeAscii(12, "fmt ");
    view.setUint32(16, 16, true);
    view.setUint16(20, 1, true);
    view.setUint16(22, channels, true);
    view.setUint32(24, sampleRate, true);
    view.setUint32(28, sampleRate * channels * 2, true);
    view.setUint16(32, channels * 2, true);
    view.setUint16(34, 16, true);
    writeAscii(36, "data");
    view.setUint32(40, dataBytes, true);
    const file = new File([buffer], "quota-boundary.wav", { type: "audio/wav" });
    const estimate = await navigator.storage.estimate();
    let failure = null;
    try {
      await store.importAudioForProject(
        ${JSON.stringify(quotaProject.projectId)},
        file,
      );
    } catch (error) {
      failure = { code: error.code, name: error.name };
    }
    const projects = await store.listProjects();
    const project = projects.find(item => item.projectId === ${JSON.stringify(quotaProject.projectId)});
    const database = await new Promise((resolve, reject) => {
      const request = indexedDB.open("cinebeat-desktop", 1);
      request.onsuccess = () => resolve(request.result);
      request.onerror = () => reject(request.error);
    });
    const assetCount = await new Promise((resolve, reject) => {
      const transaction = database.transaction("assets", "readonly");
      const request = transaction.objectStore("assets").getAll();
      let records = [];
      request.onsuccess = () => { records = request.result; };
      request.onerror = () => reject(request.error);
      transaction.oncomplete = () => resolve(records.filter(asset => asset.projectId === ${JSON.stringify(quotaProject.projectId)}).length);
      transaction.onerror = () => reject(transaction.error);
      transaction.onabort = () => reject(transaction.error ?? new Error("Quota verification transaction aborted"));
    });
    database.close();
    return {
      fileSize: file.size,
      estimatedUsage: estimate.usage,
      estimatedQuota: estimate.quota,
      errorCode: failure?.code ?? null,
      projectAudio: project?.audio ?? null,
      timelineTrackCount: project?.timeline.tracks.length ?? -1,
      assetCount,
    };
  })()`);
  if (requireQuotaTest && (quotaTest.errorCode !== "STORAGE_QUOTA" || quotaTest.projectAudio !== null ||
      quotaTest.timelineTrackCount !== 0 || quotaTest.assetCount !== 0)) {
    throw new Error(`Desktop browser quota rollback failed: ${JSON.stringify(quotaTest)}`);
  }
  if (!requireQuotaTest) {
    quotaTest.status = "SKIPPED";
    quotaTest.reason = "CINEBEAT_REQUIRE_QUOTA_TEST is not enabled; deterministic fake-IndexedDB coverage remains active.";
  }
  console.log(JSON.stringify({ browser: version.Browser, imported, restored, quotaTest }));
} finally {
  cdp?.close();
  stopProcess(browser);
  stopProcess(devServer);
  await rm(profileDir, { recursive: true, force: true });
}
