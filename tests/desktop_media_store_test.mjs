import test from "node:test";
import assert from "node:assert/strict";
import { inspectAudioFile, DesktopMediaStoreError } from "../desktop/src/media/desktop-media-store.js";

class FakeRequest {}

class FakeTransaction {
  constructor(database, names, mode) {
    this.database = database;
    this.names = Array.isArray(names) ? names : [names];
    this.mode = mode;
    this.pending = 0;
    this.aborted = false;
    this.completed = false;
  }
  objectStore(name) {
    if (!this.names.includes(name)) throw new Error(`Store not in transaction: ${name}`);
    const store = this.database.stores.get(name);
    if (!store) throw new Error(`Missing store: ${name}`);
    return new FakeObjectStore(this, store);
  }
  abort(error) {
    if (this.aborted || this.completed) return;
    this.error = error ?? new Error("IndexedDB transaction aborted");
    this.aborted = true;
    queueMicrotask(() => this.onabort?.({ target: this }));
  }
  schedule(operation) {
    const request = new FakeRequest();
    this.pending += 1;
    queueMicrotask(() => {
      if (this.aborted) return;
      try {
        request.result = operation();
        request.onsuccess?.({ target: request });
      } catch (error) {
        request.error = error;
        request.onerror?.({ target: request });
        this.abort(error);
      } finally {
        this.pending -= 1;
        if (this.pending === 0 && !this.aborted && !this.completed) {
          queueMicrotask(() => {
            if (this.pending === 0 && !this.aborted && !this.completed) {
              this.completed = true;
              this.oncomplete?.({ target: this });
            }
          });
        }
      }
    });
    return request;
  }
}

class FakeObjectStore {
  constructor(transaction, store) {
    this.transaction = transaction;
    this.store = store;
  }
  add(value) {
    return this.transaction.schedule(() => {
      if (this.store.quotaExceededOnAdd) {
        const error = new Error("Simulated IndexedDB quota exhaustion");
        error.name = "QuotaExceededError";
        throw error;
      }
      const key = value[this.store.keyPath];
      if (this.store.values.has(key)) {
        const error = new Error("ConstraintError");
        error.name = "ConstraintError";
        throw error;
      }
      this.store.values.set(key, structuredClone(value));
      return key;
    });
  }
  put(value) {
    return this.transaction.schedule(() => {
      const key = value[this.store.keyPath];
      this.store.values.set(key, structuredClone(value));
      return key;
    });
  }
  get(key) {
    return this.transaction.schedule(() => {
      const value = this.store.values.get(key);
      return value === undefined ? undefined : structuredClone(value);
    });
  }
  getAll() {
    return this.transaction.schedule(() => [...this.store.values.values()].map(value => structuredClone(value)));
  }
  delete(key) {
    return this.transaction.schedule(() => this.store.values.delete(key));
  }
  createIndex(name, keyPath) {
    this.store.indexes.set(name, keyPath);
  }
  index(name) {
    const keyPath = this.store.indexes.get(name);
    if (!keyPath) throw new Error(`Missing index: ${name}`);
    return {
      getAll: key => this.transaction.schedule(() =>
        [...this.store.values.values()]
          .filter(value => key === undefined || value[keyPath] === key)
          .map(value => structuredClone(value))),
    };
  }
}

class FakeDatabase {
  constructor(options = {}) {
    this.options = options;
    this.stores = new Map();
    this.objectStoreNames = { contains: name => this.stores.has(name) };
  }
  createObjectStore(name, options) {
    const store = {
      name,
      keyPath: options.keyPath,
      values: new Map(),
      indexes: new Map(),
      quotaExceededOnAdd: name === "assets" && this.options.quotaExceededOnAssetAdd === true,
    };
    this.stores.set(name, store);
    return new FakeObjectStore({ schedule: operation => {
      const request = new FakeRequest();
      request.result = operation();
      return request;
    } }, store);
  }
  transaction(names, mode) {
    return new FakeTransaction(this, names, mode);
  }
  close() {}
}

class FakeIndexedDB {
  constructor(options = {}) {
    this.options = options;
    this.databases = new Map();
  }
  open(name) {
    const request = new FakeRequest();
    queueMicrotask(() => {
      let database = this.databases.get(name);
      const upgrade = !database;
      if (!database) {
        database = new FakeDatabase(this.options);
        this.databases.set(name, database);
      }
      request.result = database;
      if (upgrade) request.onupgradeneeded?.({ target: request });
      request.onsuccess?.({ target: request });
    });
    return request;
  }
}

function fakeCrypto() {
  let next = 0;
  return { randomUUID: () => `test-id-${++next}` };
}

function fakeAudioContext() {
  return {
    state: "running",
    async decodeAudioData() {
      return { duration: 12, sampleRate: 48_000, numberOfChannels: 2, length: 576_000 };
    },
    async close() { this.state = "closed"; },
  };
}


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
  const result = await inspectAudioFile(fakeFile({ name: "../folder\u0000track.wav" }), { createAudioContext: () => context });
  assert.equal(result.displayName.includes("/"), false);
  assert.equal(result.displayName.includes("\u0000"), false);
});

test("Desktop media store persists projects and imports audio atomically", async () => {
  const { createDesktopMediaStore } = await import("../desktop/src/media/desktop-media-store.js");
  const store = createDesktopMediaStore({
    indexedDB: new FakeIndexedDB(),
    crypto: fakeCrypto(),
    createAudioContext: fakeAudioContext,
  });
  const project = await store.createProject("Local test project");
  assert.equal(project.name, "Local test project");
  const imported = await store.importAudioForProject(project.projectId, fakeFile());
  assert.equal(imported.audio.displayName, "track.wav");
  assert.equal(imported.timeline.tracks[0].clips[0].assetId, imported.audio.assetId);
  const restored = await store.listProjects();
  assert.equal(restored.length, 1);
  assert.equal(restored[0].projectId, project.projectId);
  const blob = await store.getAudioBlob(project.projectId, imported.audio.assetId);
  assert.equal(blob.size, 16);
});

test("Desktop media store removes the replaced project-scoped asset", async () => {
  const { createDesktopMediaStore } = await import("../desktop/src/media/desktop-media-store.js");
  const store = createDesktopMediaStore({
    indexedDB: new FakeIndexedDB(),
    crypto: fakeCrypto(),
    createAudioContext: fakeAudioContext,
  });
  const project = await store.createProject("Replacement test");
  const first = await store.importAudioForProject(project.projectId, fakeFile({ name: "first.wav" }));
  const second = await store.importAudioForProject(project.projectId, fakeFile({ name: "second.wav" }));
  assert.notEqual(first.audio.assetId, second.audio.assetId);
  await assert.rejects(
    store.getAudioBlob(project.projectId, first.audio.assetId),
    error => error instanceof DesktopMediaStoreError && error.code === "ASSET_NOT_FOUND",
  );
  assert.equal((await store.getAudioBlob(project.projectId, second.audio.assetId)).size, 16);
});


test("Desktop media store maps IndexedDB quota failure and preserves the project", async () => {
  const { createDesktopMediaStore } = await import("../desktop/src/media/desktop-media-store.js");
  const indexedDB = new FakeIndexedDB({ quotaExceededOnAssetAdd: true });
  const store = createDesktopMediaStore({
    indexedDB,
    crypto: fakeCrypto(),
    createAudioContext: fakeAudioContext,
  });
  const project = await store.createProject("Quota boundary");

  await assert.rejects(
    store.importAudioForProject(project.projectId, fakeFile()),
    error => error instanceof DesktopMediaStoreError && error.code === "STORAGE_QUOTA",
  );

  const restored = await store.listProjects();
  assert.equal(restored.length, 1);
  assert.equal(restored[0].projectId, project.projectId);
  assert.equal(restored[0].audio, null);
  assert.equal(restored[0].timeline.tracks.length, 0);
  assert.equal(indexedDB.databases.get("cinebeat-desktop").stores.get("assets").values.size, 0);
});


test("Desktop media store reports already-persistent browser storage without requesting again", async () => {
  const { createDesktopMediaStore } = await import("../desktop/src/media/desktop-media-store.js");
  let persistCalls = 0;
  const store = createDesktopMediaStore({
    indexedDB: new FakeIndexedDB(),
    crypto: fakeCrypto(),
    storageManager: {
      persisted: async () => true,
      persist: async () => { persistCalls += 1; return true; },
    },
  });
  assert.equal(await store.getStoragePersistenceStatus(), "granted");
  assert.equal(await store.requestPersistentStorage(), "granted");
  assert.equal(persistCalls, 0);
});

test("Desktop media store requests persistent browser storage once and reports a grant", async () => {
  const { createDesktopMediaStore } = await import("../desktop/src/media/desktop-media-store.js");
  let persistedCalls = 0;
  let persistCalls = 0;
  const store = createDesktopMediaStore({
    indexedDB: new FakeIndexedDB(),
    crypto: fakeCrypto(),
    storageManager: {
      persisted: async () => { persistedCalls += 1; return false; },
      persist: async () => { persistCalls += 1; return true; },
    },
  });
  assert.equal(await store.requestPersistentStorage(), "granted");
  assert.equal(await store.requestPersistentStorage(), "granted");
  assert.equal(persistedCalls, 0);
  assert.equal(persistCalls, 1);
});

test("Desktop media store reports denied persistent storage without blocking local storage", async () => {
  const { createDesktopMediaStore } = await import("../desktop/src/media/desktop-media-store.js");
  const store = createDesktopMediaStore({
    indexedDB: new FakeIndexedDB(),
    crypto: fakeCrypto(),
    storageManager: {
      persisted: async () => false,
      persist: async () => false,
    },
  });
  assert.equal(await store.getStoragePersistenceStatus(), "denied");
  assert.equal(await store.requestPersistentStorage(), "denied");
});

test("Desktop media store reports unavailable persistence APIs and catches API errors", async () => {
  const { createDesktopMediaStore } = await import("../desktop/src/media/desktop-media-store.js");
  const unsupported = createDesktopMediaStore({
    indexedDB: new FakeIndexedDB(),
    crypto: fakeCrypto(),
    storageManager: {},
  });
  assert.equal(await unsupported.getStoragePersistenceStatus(), "unavailable");
  assert.equal(await unsupported.requestPersistentStorage(), "unavailable");

  const rejected = createDesktopMediaStore({
    indexedDB: new FakeIndexedDB(),
    crypto: fakeCrypto(),
    storageManager: {
      persisted: async () => { throw new TypeError("storage unavailable"); },
      persist: async () => { throw new TypeError("storage unavailable"); },
    },
  });
  assert.equal(await rejected.getStoragePersistenceStatus(), "unavailable");
  assert.equal(await rejected.requestPersistentStorage(), "unavailable");
});

test("Desktop media store fails closed when importing into a missing project", async () => {
  const { createDesktopMediaStore } = await import("../desktop/src/media/desktop-media-store.js");
  const store = createDesktopMediaStore({
    indexedDB: new FakeIndexedDB(),
    crypto: fakeCrypto(),
    createAudioContext: fakeAudioContext,
  });
  await assert.rejects(
    store.importAudioForProject("missing-project", fakeFile()),
    error => error instanceof DesktopMediaStoreError,
  );
});

test("Desktop media store keeps multiple projects independently addressable", async () => {
  const { createDesktopMediaStore } = await import("../desktop/src/media/desktop-media-store.js");
  const store = createDesktopMediaStore({
    indexedDB: new FakeIndexedDB(),
    crypto: fakeCrypto(),
    createAudioContext: fakeAudioContext,
  });
  const first = await store.createProject("First project");
  const second = await store.createProject("Second project");
  const projects = await store.listProjects();
  assert.equal(projects.length, 2);
  assert.deepEqual(new Set(projects.map(project => project.name)), new Set(["First project", "Second project"]));
  assert.notEqual(first.projectId, second.projectId);
});

test("Desktop media store rejects blank or oversized project names", async () => {
  const { createDesktopMediaStore } = await import("../desktop/src/media/desktop-media-store.js");
  const store = createDesktopMediaStore({
    indexedDB: new FakeIndexedDB(),
    crypto: fakeCrypto(),
    createAudioContext: fakeAudioContext,
  });
  await assert.rejects(store.createProject("  "), error => error.code === "INVALID_PROJECT_NAME");
  await assert.rejects(store.createProject("x".repeat(81)), error => error.code === "INVALID_PROJECT_NAME");
});

test("Desktop media store invokes persistent-storage request synchronously before awaiting its result", async () => {
  const { createDesktopMediaStore } = await import("../desktop/src/media/desktop-media-store.js");
  let persistCalls = 0;
  let persistedCalls = 0;
  const store = createDesktopMediaStore({
    indexedDB: new FakeIndexedDB(),
    crypto: fakeCrypto(),
    storageManager: {
      persisted: async () => { persistedCalls += 1; return false; },
      persist: () => {
        persistCalls += 1;
        return Promise.resolve(true);
      },
    },
  });

  const pending = store.requestPersistentStorage();
  assert.equal(persistCalls, 1, "persist() must be invoked in the initiating call stack before awaiting");
  assert.equal(persistedCalls, 0, "a preflight await of persisted() must not consume transient user activation");
  assert.equal(await pending, "granted");
  assert.equal(await store.requestPersistentStorage(), "granted");
  assert.equal(persistCalls, 1, "the persistence request must be memoized");
});
