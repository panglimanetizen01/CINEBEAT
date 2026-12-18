export type ProjectTrackKind = "video" | "audio" | "lyrics" | "overlay";
export interface ProjectClipV1 {
  clipId: string; assetId: string; startMs: number; durationMs: number;
  sourceInMs?: number; sourceOutMs?: number;
}
export interface ProjectTrackV1 { trackId: string; kind: ProjectTrackKind; clips: ProjectClipV1[]; }
export interface ProjectV1 {
  schemaVersion: 1; projectId: string; name: string; createdAt: string; updatedAt?: string;
  audio?: { assetId?: string; displayName?: string; durationMs?: number; sampleRateHz?: number; channels?: number } | null;
  timeline: { durationMs: number; tracks: ProjectTrackV1[] };
  analysis?: { algorithmVersion?: string; bpm?: number; confidence?: number; beatTimesMs?: number[] };
}
export class ProjectFormatError extends TypeError { constructor(message: string); }
export class UnsupportedProjectVersionError extends ProjectFormatError { constructor(version: unknown); }
export function parseProjectV1(input: string | unknown): ProjectV1;
export function migrateProjectToV1(input: string | unknown): ProjectV1;
export function serializeProjectV1(input: string | unknown): string;
