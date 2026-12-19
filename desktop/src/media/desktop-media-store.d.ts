export type StoragePersistenceStatus = "granted" | "denied" | "unavailable";
export class DesktopMediaStoreError extends Error {
  code: string;
  constructor(code: string, message: string, options?: ErrorOptions);
}
export interface DesktopAudioMetadata {
  assetId?: string;
  displayName: string;
  mimeType: string;
  byteSize: number;
  durationMs: number;
  sampleRateHz: number;
  channels: number;
}
export function inspectAudioFile(file: File, options?: {
  indexedDB?: IDBFactory;
  crypto?: Crypto;
  createAudioContext?: () => AudioContext;
  maxEncodedBytes?: number;
  maxDurationSeconds?: number;
  maxDecodedSamples?: number;
}): Promise<DesktopAudioMetadata & { blob: Blob }>;
export function createDesktopMediaStore(options?: {
  indexedDB?: IDBFactory;
  crypto?: Crypto;
  createAudioContext?: () => AudioContext;
  maxEncodedBytes?: number;
  maxDurationSeconds?: number;
  maxDecodedSamples?: number;
  storageManager?: Pick<StorageManager, "persist" | "persisted">;
}): {
  createProject(name: string): Promise<import("../project/project-format-v1.js").ProjectV1>;
  importAudioForProject(projectId: string, file: File): Promise<import("../project/project-format-v1.js").ProjectV1>;
  listProjects(): Promise<import("../project/project-format-v1.js").ProjectV1[]>;
  getAudioBlob(projectId: string, assetId: string): Promise<Blob>;
  getStoragePersistenceStatus(): Promise<StoragePersistenceStatus>;
  requestPersistentStorage(): Promise<StoragePersistenceStatus>;
};
