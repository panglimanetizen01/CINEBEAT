import { parseProjectV1 } from "../project/project-format-v1.js";

export class DesktopMediaStoreError extends Error {
  constructor(code, message, options) {
    super(message, options);
    this.name = "DesktopMediaStoreError";
    this.code = code;
  }
}

const DATABASE_NAME = "cinebeat-desktop";
const DATABASE_VERSION = 1;
const PROJECTS_STORE = "projects";
const ASSETS_STORE = "assets";
const MAX_ENCODED_BYTES = 50 * 1024 * 1024;
const MAX_DURATION_SECONDS = 10 * 60;
const MAX_DECODED_SAMPLES = 40_000_000;
const SUPPORTED_MIME_TYPES = new Set([
  "audio/aac", "audio/flac", "audio/mp4", "audio/mpeg",
  "audio/ogg", "audio/wav", "audio/webm", "audio/x-wav",
]);

function requestResult(request) {
  return new Promise((resolve, reject) => {
    request.onsuccess = () => resolve(request.result);
    request.onerror = () => reject(request.error ?? new Error("IndexedDB request failed"));
  });
}

function transactionResult(transaction) {
  return new Promise((resolve, reject) => {
    transaction.oncomplete = () => resolve();
    transaction.onabort = () => reject(transaction.error ?? new Error("IndexedDB transaction aborted"));
    transaction.onerror = () => reject(transaction.error ?? new Error("IndexedDB transaction failed"));
  });
}

function createId(cryptoProvider) {
  if (typeof cryptoProvider?.randomUUID !== "function") {
    throw new DesktopMediaStoreError("CRYPTO_UNAVAILABLE", "Secure project identifiers are unavailable in this browser context.");
  }
  return cryptoProvider.randomUUID();
}

function openDatabase(indexedDb) {
  if (!indexedDb || typeof indexedDb.open !== "function") {
    return Promise.reject(new DesktopMediaStoreError("STORAGE_UNAVAILABLE", "This browser does not provide IndexedDB storage."));
  }
  return new Promise((resolve, reject) => {
    const request = indexedDb.open(DATABASE_NAME, DATABASE_VERSION);
    request.onupgradeneeded = () => {
      const db = request.result;
      if (!db.objectStoreNames.contains(PROJECTS_STORE)) db.createObjectStore(PROJECTS_STORE, { keyPath: "projectId" });
      if (!db.objectStoreNames.contains(ASSETS_STORE)) {
        const assets = db.createObjectStore(ASSETS_STORE, { keyPath: "assetId" });
        assets.createIndex("projectId", "projectId", { unique: false });
      }
    };
    request.onsuccess = () => resolve(request.result);
    request.onerror = () => reject(request.error ?? new Error("Could not open local project storage"));
    request.onblocked = () => reject(new DesktopMediaStoreError("STORAGE_BLOCKED", "Local project storage is blocked by another open CINEBEAT tab."));
  });
}

export async function inspectAudioFile(file, options = {}) {
  if (!file || typeof file.arrayBuffer !== "function" || !Number.isSafeInteger(file.size)) {
    throw new DesktopMediaStoreError("INVALID_FILE", "The selected file is not a readable local file.");
  }
  const mimeType = String(file.type ?? "").split(";")[0].trim().toLowerCase();
  if (!SUPPORTED_MIME_TYPES.has(mimeType)) {
    throw new DesktopMediaStoreError("UNSUPPORTED_MIME", "This audio MIME type is not supported by the Desktop import policy.");
  }
  if (file.size <= 0 || file.size > (options.maxEncodedBytes ?? MAX_ENCODED_BYTES)) {
    throw new DesktopMediaStoreError("FILE_SIZE_LIMIT", "The audio file is empty or exceeds the Desktop import size budget (50 MiB).");
  }

  const createAudioContext = options.createAudioContext ?? (() => {
    const Constructor = globalThis.AudioContext;
    if (typeof Constructor !== "function") throw new DesktopMediaStoreError("DECODER_UNAVAILABLE", "This browser does not expose the Web Audio decoder.");
    return new Constructor();
  });
  const context = createAudioContext();
  try {
    const encoded = await file.arrayBuffer();
    if (!(encoded instanceof ArrayBuffer) || encoded.byteLength !== file.size || encoded.byteLength <= 0 ||
        encoded.byteLength > (options.maxEncodedBytes ?? MAX_ENCODED_BYTES)) {
      throw new DesktopMediaStoreError("FILE_SIZE_MISMATCH", "The file byte count changed or exceeded the Desktop import budget.");
    }
    let decoded;
    try {
      decoded = await context.decodeAudioData(encoded.slice(0));
    } catch (error) {
      throw new DesktopMediaStoreError("DECODE_FAILED", "The selected file could not be decoded as supported audio.", { cause: error });
    }
    if (!Number.isFinite(decoded.duration) || decoded.duration <= 0 || decoded.duration > (options.maxDurationSeconds ?? MAX_DURATION_SECONDS)) {
      throw new DesktopMediaStoreError("DURATION_LIMIT", "Decoded audio must be longer than zero and no longer than 10 minutes.");
    }
    if (!Number.isSafeInteger(decoded.sampleRate) || decoded.sampleRate < 1 || decoded.sampleRate > 192_000 ||
        !Number.isSafeInteger(decoded.numberOfChannels) || decoded.numberOfChannels < 1 || decoded.numberOfChannels > 8 ||
        !Number.isSafeInteger(decoded.length) || decoded.length < 1 ||
        decoded.length * decoded.numberOfChannels > (options.maxDecodedSamples ?? MAX_DECODED_SAMPLES)) {
      throw new DesktopMediaStoreError("DECODED_RESOURCE_LIMIT", "Decoded audio exceeds the Desktop decoder resource budget.");
    }
    const displayName = String(file.name ?? "audio")
      .replace(/[\/\u0000-\u001f\u007f]/g, "_")
      .replace(/\\/g, "_")
      .slice(0, 255) || "audio";
    return {
      blob: new Blob([encoded], { type: mimeType }),
      displayName,
      mimeType,
      byteSize: encoded.byteLength,
      durationMs: Math.round(decoded.duration * 1000),
      sampleRateHz: decoded.sampleRate,
      channels: decoded.numberOfChannels,
    };
  } finally {
    if (typeof context.close === "function" && context.state !== "closed") {
      try { await context.close(); } catch { /* Decoder teardown must not mask the import result. */ }
    }
  }
}

export function createDesktopMediaStore(options = {}) {
  const indexedDb = options.indexedDB ?? globalThis.indexedDB;
  const cryptoProvider = options.crypto ?? globalThis.crypto;
  const storageManager = options.storageManager ?? globalThis.navigator?.storage;
  let knownPersistenceStatus;
  let persistenceRequest;

  async function getStoragePersistenceStatus() {
    if (!storageManager || typeof storageManager.persisted !== "function") {
      knownPersistenceStatus = "unavailable";
      return knownPersistenceStatus;
    }
    try {
      knownPersistenceStatus = await storageManager.persisted() ? "granted" : "denied";
    } catch {
      knownPersistenceStatus = "unavailable";
    }
    return knownPersistenceStatus;
  }

  function requestPersistentStorage() {
    if (!persistenceRequest) {
      if (knownPersistenceStatus === "granted") {
        persistenceRequest = Promise.resolve("granted");
      } else if (!storageManager || typeof storageManager.persist !== "function") {
        persistenceRequest = getStoragePersistenceStatus().then(status => status === "granted" ? "granted" : "unavailable");
      } else {
        try {
          // Invoke persist synchronously from the initiating user action before any await.
          persistenceRequest = Promise.resolve(storageManager.persist()).then(granted => {
            knownPersistenceStatus = granted ? "granted" : "denied";
            return knownPersistenceStatus;
          }).catch(() => {
            knownPersistenceStatus = "unavailable";
            return knownPersistenceStatus;
          });
        } catch {
          knownPersistenceStatus = "unavailable";
          persistenceRequest = Promise.resolve(knownPersistenceStatus);
        }
      }
    }
    return persistenceRequest;
  }

  async function createProject(name) {
    const normalizedName = String(name ?? "").trim();
    if (normalizedName.length < 1 || normalizedName.length > 80) {
      throw new DesktopMediaStoreError("INVALID_PROJECT_NAME", "Project name must contain 1–80 characters.");
    }
    const now = new Date().toISOString();
    const project = parseProjectV1({
      schemaVersion: 1,
      projectId: createId(cryptoProvider),
      name: normalizedName,
      createdAt: now,
      updatedAt: now,
      audio: null,
      timeline: { durationMs: 0, tracks: [] },
    });
    const db = await openDatabase(indexedDb);
    try {
      const transaction = db.transaction(PROJECTS_STORE, "readwrite");
      const done = transactionResult(transaction);
      transaction.objectStore(PROJECTS_STORE).add({
        projectId: project.projectId,
        document: project,
        updatedAt: now,
      });
      await done;
      return project;
    } catch (error) {
      if (error instanceof DesktopMediaStoreError) throw error;
      throw new DesktopMediaStoreError("PROJECT_SAVE_FAILED", "The project could not be saved to local browser storage.", { cause: error });
    } finally {
      db.close();
    }
  }

  async function importAudioForProject(projectId, file) {
    const inspected = await inspectAudioFile(file, options);
    const db = await openDatabase(indexedDb);
    const assetId = createId(cryptoProvider);
    const now = new Date().toISOString();
    try {
      const transaction = db.transaction([PROJECTS_STORE, ASSETS_STORE], "readwrite");
      const done = transactionResult(transaction);
      const projects = transaction.objectStore(PROJECTS_STORE);
      const assets = transaction.objectStore(ASSETS_STORE);
      const getProject = projects.get(projectId);
      let updatedProject = null;
      let transactionError = null;
      getProject.onsuccess = () => {
        try {
          if (!getProject.result) throw new DesktopMediaStoreError("PROJECT_NOT_FOUND", "The active project no longer exists.");
          const current = parseProjectV1(getProject.result.document);
          const audio = {
            assetId,
            displayName: inspected.displayName,
            durationMs: inspected.durationMs,
            sampleRateHz: inspected.sampleRateHz,
            channels: inspected.channels,
          };
          const existingAudioTrack = current.timeline.tracks.find(track => track.kind === "audio");
          const audioTrack = {
            trackId: existingAudioTrack?.trackId ?? createId(cryptoProvider),
            kind: "audio",
            clips: [{
              clipId: createId(cryptoProvider),
              assetId,
              startMs: 0,
              durationMs: inspected.durationMs,
              sourceInMs: 0,
              sourceOutMs: inspected.durationMs,
            }],
          };
          const next = parseProjectV1({
            ...current,
            updatedAt: now,
            audio,
            timeline: {
              durationMs: Math.max(current.timeline.durationMs, inspected.durationMs),
              tracks: [
                ...current.timeline.tracks.filter(track => track.kind !== "audio"),
                audioTrack,
              ],
            },
          });
          const projectAssets = assets.index("projectId").getAll(projectId);
          projectAssets.onsuccess = () => {
            try {
              const referencedAssetIds = new Set([
                ...(next.audio?.assetId ? [next.audio.assetId] : []),
                ...next.timeline.tracks.flatMap(track => track.clips.map(clip => clip.assetId)),
              ]);
              for (const oldAsset of projectAssets.result) {
                if (!referencedAssetIds.has(oldAsset.assetId)) assets.delete(oldAsset.assetId);
              }
              assets.add({
            assetId,
            projectId,
            blob: inspected.blob,
            displayName: inspected.displayName,
            mimeType: inspected.mimeType,
            byteSize: inspected.byteSize,
            durationMs: inspected.durationMs,
            sampleRateHz: inspected.sampleRateHz,
            channels: inspected.channels,
            importedAt: now,
              });
              projects.put({ projectId, document: next, updatedAt: now });
              updatedProject = next;
            } catch {
              try { transaction.abort(); } catch { /* Already inactive. */ }
            }
          };
          projectAssets.onerror = () => {
            try { transaction.abort(); } catch { /* Already inactive. */ }
          };
        } catch (error) {
          transactionError = error;
          try { transaction.abort(); } catch { /* Already inactive. */ }
        }
      };
      getProject.onerror = () => {
        try { transaction.abort(); } catch { /* Already inactive. */ }
      };
      await done;
      if (transactionError) throw transactionError;
      if (!updatedProject) throw new DesktopMediaStoreError("MEDIA_IMPORT_FAILED", "The project transaction completed without a committed update.");
      return parseProjectV1(updatedProject);
    } catch (error) {
      if (error instanceof DesktopMediaStoreError) throw error;
      const importError = error?.name === "QuotaExceededError"
        ? new DesktopMediaStoreError("STORAGE_QUOTA", "Browser storage is full. The audio import was rolled back.", { cause: error })
        : new DesktopMediaStoreError("MEDIA_IMPORT_FAILED", "Audio import failed and the project was not updated.", { cause: error });
      throw importError;
    } finally {
      db.close();
    }
  }

  async function listProjects() {
    const db = await openDatabase(indexedDb);
    try {
      const transaction = db.transaction(PROJECTS_STORE, "readonly");
      const records = await requestResult(transaction.objectStore(PROJECTS_STORE).getAll());
      return records.map(record => parseProjectV1(record.document))
        .sort((a, b) => b.updatedAt.localeCompare(a.updatedAt) || a.projectId.localeCompare(b.projectId));
    } finally {
      db.close();
    }
  }

  async function getAudioBlob(projectId, assetId) {
    const db = await openDatabase(indexedDb);
    try {
      const transaction = db.transaction(ASSETS_STORE, "readonly");
      const record = await requestResult(transaction.objectStore(ASSETS_STORE).get(assetId));
      if (!record || record.projectId !== projectId) {
        throw new DesktopMediaStoreError("ASSET_NOT_FOUND", "The requested audio asset is not available in this project.");
      }
      return record.blob;
    } finally {
      db.close();
    }
  }

  return Object.freeze({
    createProject,
    importAudioForProject,
    listProjects,
    getAudioBlob,
    getStoragePersistenceStatus,
    requestPersistentStorage,
  });
}
