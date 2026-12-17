export type ProjectTrackKind = "video" | "audio" | "lyrics" | "overlay";

export interface ProjectClipV1 {
  clipId: string;
  assetId: string;
  startMs: number;
  durationMs: number;
  sourceInMs?: number;
  sourceOutMs?: number;
}

export interface ProjectTrackV1 {
  trackId: string;
  kind: ProjectTrackKind;
  clips: ProjectClipV1[];
}

export interface ProjectV1 {
  schemaVersion: 1;
  projectId: string;
  name: string;
  createdAt: string;
  updatedAt?: string;
  audio?: {
    assetId?: string;
    displayName?: string;
    durationMs?: number;
    sampleRateHz?: number;
    channels?: number;
  } | null;
  timeline: {
    durationMs: number;
    tracks: ProjectTrackV1[];
  };
  analysis?: {
    algorithmVersion?: string;
    bpm?: number;
    confidence?: number;
    beatTimesMs?: number[];
  };
}

export class ProjectFormatError extends TypeError {
  constructor(message: string) {
    super(message);
    this.name = "ProjectFormatError";
  }
}

export class UnsupportedProjectVersionError extends ProjectFormatError {
  constructor(version: unknown) {
    super(`Unsupported project schemaVersion: ${String(version)}`);
    this.name = "UnsupportedProjectVersionError";
  }
}

type JsonRecord = Record<string, unknown>;

function isRecord(value: unknown): value is JsonRecord {
  return value !== null && typeof value === "object" && !Array.isArray(value);
}

function fail(path: string, message: string): never {
  throw new ProjectFormatError(`${path}: ${message}`);
}

function assertKeys(value: JsonRecord, allowed: readonly string[], path: string): void {
  for (const key of Object.keys(value)) {
    if (!allowed.includes(key)) fail(path, `unknown property "${key}"`);
  }
}

function record(value: unknown, path: string): JsonRecord {
  if (!isRecord(value)) fail(path, "must be an object");
  return value;
}

function string(value: unknown, path: string, min: number, max: number): string {
  if (typeof value !== "string" || value.length < min || value.length > max) {
    fail(path, `must be a string with length ${min}..${max}`);
  }
  return value;
}

function integer(value: unknown, path: string, minimum = 0): number {
  if (typeof value !== "number" || !Number.isSafeInteger(value) || value < minimum) {
    fail(path, `must be a safe integer >= ${minimum}`);
  }
  return value;
}

function dateTime(value: unknown, path: string): string {
  const result = string(value, path, 1, 64);
  const pattern = /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(?:\.\d+)?(?:Z|[+-]\d{2}:\d{2})$/;
  if (!pattern.test(result) || !Number.isFinite(Date.parse(result))) {
    fail(path, "must be an RFC 3339 date-time");
  }
  return result;
}

function parseClip(value: unknown, path: string): ProjectClipV1 {
  const item = record(value, path);
  assertKeys(item, ["clipId", "assetId", "startMs", "durationMs", "sourceInMs", "sourceOutMs"], path);
  const result: ProjectClipV1 = {
    clipId: string(item.clipId, `${path}.clipId`, 1, 128),
    assetId: string(item.assetId, `${path}.assetId`, 1, 128),
    startMs: integer(item.startMs, `${path}.startMs`),
    durationMs: integer(item.durationMs, `${path}.durationMs`),
  };
  if (item.sourceInMs !== undefined) result.sourceInMs = integer(item.sourceInMs, `${path}.sourceInMs`);
  if (item.sourceOutMs !== undefined) result.sourceOutMs = integer(item.sourceOutMs, `${path}.sourceOutMs`);
  return result;
}

function parseTrack(value: unknown, path: string): ProjectTrackV1 {
  const item = record(value, path);
  assertKeys(item, ["trackId", "kind", "clips"], path);
  const kind = item.kind;
  if (kind !== "video" && kind !== "audio" && kind !== "lyrics" && kind !== "overlay") {
    fail(`${path}.kind`, "must be video, audio, lyrics, or overlay");
  }
  if (!Array.isArray(item.clips)) fail(`${path}.clips`, "must be an array");
  return {
    trackId: string(item.trackId, `${path}.trackId`, 1, 128),
    kind,
    clips: item.clips.map((clip, index) => parseClip(clip, `${path}.clips[${index}]`)),
  };
}

function parseAudio(value: unknown): ProjectV1["audio"] {
  if (value === null) return null;
  const item = record(value, "audio");
  assertKeys(item, ["assetId", "displayName", "durationMs", "sampleRateHz", "channels"], "audio");
  const result: NonNullable<ProjectV1["audio"]> = {};
  if (item.assetId !== undefined) result.assetId = string(item.assetId, "audio.assetId", 1, 128);
  if (item.displayName !== undefined) result.displayName = string(item.displayName, "audio.displayName", 0, 255);
  if (item.durationMs !== undefined) result.durationMs = integer(item.durationMs, "audio.durationMs");
  if (item.sampleRateHz !== undefined) result.sampleRateHz = integer(item.sampleRateHz, "audio.sampleRateHz", 1);
  if (item.channels !== undefined) {
    result.channels = integer(item.channels, "audio.channels", 1);
    if (result.channels > 32) fail("audio.channels", "must be <= 32");
  }
  return result;
}

function parseAnalysis(value: unknown): ProjectV1["analysis"] {
  const item = record(value, "analysis");
  assertKeys(item, ["algorithmVersion", "bpm", "confidence", "beatTimesMs"], "analysis");
  const result: NonNullable<ProjectV1["analysis"]> = {};
  if (item.algorithmVersion !== undefined) result.algorithmVersion = string(item.algorithmVersion, "analysis.algorithmVersion", 0, 64);
  if (item.bpm !== undefined) {
    if (typeof item.bpm !== "number" || !Number.isFinite(item.bpm) || item.bpm <= 0 || item.bpm > 400) {
      fail("analysis.bpm", "must be a number > 0 and <= 400");
    }
    result.bpm = item.bpm;
  }
  if (item.confidence !== undefined) {
    if (typeof item.confidence !== "number" || !Number.isFinite(item.confidence) || item.confidence < 0 || item.confidence > 1) {
      fail("analysis.confidence", "must be a number between 0 and 1");
    }
    result.confidence = item.confidence;
  }
  if (item.beatTimesMs !== undefined) {
    if (!Array.isArray(item.beatTimesMs)) fail("analysis.beatTimesMs", "must be an array");
    result.beatTimesMs = item.beatTimesMs.map((beat, index) => integer(beat, `analysis.beatTimesMs[${index}]`));
  }
  return result;
}

/** Parse untrusted JSON into the strict Project Format v1 contract. */
export function parseProjectV1(input: string | unknown): ProjectV1 {
  let value: unknown = input;
  if (typeof input === "string") {
    try {
      value = JSON.parse(input) as unknown;
    } catch (error) {
      throw new ProjectFormatError(`project: invalid JSON (${error instanceof Error ? error.message : "parse error"})`);
    }
  }
  const root = record(value, "project");
  if (root.schemaVersion !== 1) throw new UnsupportedProjectVersionError(root.schemaVersion);
  assertKeys(root, ["schemaVersion", "projectId", "name", "createdAt", "updatedAt", "audio", "timeline", "analysis"], "project");

  const timeline = record(root.timeline, "timeline");
  assertKeys(timeline, ["durationMs", "tracks"], "timeline");
  if (!Array.isArray(timeline.tracks)) fail("timeline.tracks", "must be an array");

  const project: ProjectV1 = {
    schemaVersion: 1,
    projectId: string(root.projectId, "projectId", 1, 128),
    name: string(root.name, "name", 1, 80),
    createdAt: dateTime(root.createdAt, "createdAt"),
    timeline: {
      durationMs: integer(timeline.durationMs, "timeline.durationMs"),
      tracks: timeline.tracks.map((track, index) => parseTrack(track, `timeline.tracks[${index}]`)),
    },
  };
  if (root.updatedAt !== undefined) project.updatedAt = dateTime(root.updatedAt, "updatedAt");
  if (root.audio !== undefined) project.audio = parseAudio(root.audio);
  if (root.analysis !== undefined) project.analysis = parseAnalysis(root.analysis);
  return project;
}

/** Version 1 is currently the only supported source and target; this is an explicit no-op migration. */
export function migrateProjectToV1(input: string | unknown): ProjectV1 {
  return parseProjectV1(input);
}

/** Stable JSON representation for interchange and deterministic round-trip tests. */
export function serializeProjectV1(input: string | unknown): string {
  return JSON.stringify(parseProjectV1(input));
}
