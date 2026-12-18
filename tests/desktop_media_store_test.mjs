import test from "node:test";
import assert from "node:assert/strict";
import { inspectAudioFile, DesktopMediaStoreError } from "../desktop/src/media/desktop-media-store.js";

function fakeFile({ name = "track.wav", type = "audio/wav", size = 16, bytes = new ArrayBuffer(16) } = {}) {
  return { name, type, size, async arrayBuffer() { return bytes; } };
}

function decoder({ duration = 120, sampleRate = 48_000, channels = 2, length = duration * sampleRate * channels } = {}) {
  let closed = false;
  return {
    get closed() { return closed; },
    async decodeAudioData() { return { duration, sampleRate, numberOfChannels: channels, length: Math.floor(length / channels) }; },
    async close() { closed = true; },
  };
}

test("Desktop audio inspection decodes bytes and returns bounded metadata", async () => {
  const context = decoder();
  const result = await inspectAudioFile(fakeFile(), { createAudioContext: () => context });
  assert.equal(result.mimeType, "audio/wav");
  assert.equal(result.durationMs, 120_000);
  assert.equal(result.sampleRateHz, 48_000);
  assert.equal(result.channels, 2);
  assert.equal(result.byteSize, 16);
  assert.equal(context.closed, true);
});

test("Desktop audio inspection rejects MIME metadata outside the allowlist", async () => {
  await assert.rejects(
    inspectAudioFile(fakeFile({ type: "application/octet-stream" }), { createAudioContext: decoder }),
    error => error instanceof DesktopMediaStoreError && error.code === "UNSUPPORTED_MIME",
  );
});

test("Desktop audio inspection rejects files over the encoded byte budget", async () => {
  await assert.rejects(
    inspectAudioFile(fakeFile({ size: 50 * 1024 * 1024 + 1 }), { createAudioContext: decoder }),
    error => error instanceof DesktopMediaStoreError && error.code === "FILE_SIZE_LIMIT",
  );
});

test("Desktop audio inspection rejects undecodable media", async () => {
  const context = { async decodeAudioData() { throw new Error("bad stream"); }, async close() {} };
  await assert.rejects(
    inspectAudioFile(fakeFile(), { createAudioContext: () => context }),
    error => error instanceof DesktopMediaStoreError && error.code === "DECODE_FAILED",
  );
});

test("Desktop audio inspection rejects excessive decoded sample count", async () => {
  const context = decoder({ duration: 600, sampleRate: 192_000, channels: 8, length: 40_000_008 });
  await assert.rejects(
    inspectAudioFile(fakeFile(), { createAudioContext: () => context }),
    error => error instanceof DesktopMediaStoreError && error.code === "DECODED_RESOURCE_LIMIT",
  );
});

test("Desktop audio inspection rejects decoded duration above ten minutes", async () => {
  const context = decoder({ duration: 601, length: 601 * 48_000 * 2 });
  await assert.rejects(
    inspectAudioFile(fakeFile(), { createAudioContext: () => context }),
    error => error instanceof DesktopMediaStoreError && error.code === "DURATION_LIMIT",
  );
});

test("Desktop audio inspection rejects empty and invalid files", async () => {
  await assert.rejects(
    inspectAudioFile(fakeFile({ size: 0 }), { createAudioContext: decoder }),
    error => error instanceof DesktopMediaStoreError && error.code === "FILE_SIZE_LIMIT",
  );
  await assert.rejects(
    inspectAudioFile(null, { createAudioContext: decoder }),
    error => error instanceof DesktopMediaStoreError && error.code === "INVALID_FILE",
  );
});

test("Desktop audio inspection rejects a byte-count mismatch", async () => {
  await assert.rejects(
    inspectAudioFile(fakeFile({ size: 17, bytes: new ArrayBuffer(16) }), { createAudioContext: decoder }),
    error => error instanceof DesktopMediaStoreError && error.code === "FILE_SIZE_MISMATCH",
  );
});

test("Desktop audio inspection sanitizes imported display names", async () => {
  const context = decoder();
  const result = await inspectAudioFile(fakeFile({ name: "../folder\\u0000track.wav" }), { createAudioContext: () => context });
  assert.equal(result.displayName.includes("/"), false);
  assert.equal(result.displayName.includes("\\u0000"), false);
});
