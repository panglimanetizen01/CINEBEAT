/**
 * Strict Project Format v1 decoder shared by the Desktop UI and Node golden tests.
 * @typedef {"video"|"audio"|"lyrics"|"overlay"} ProjectTrackKind
 */
export class ProjectFormatError extends TypeError {
  constructor(message) { super(message); this.name = "ProjectFormatError"; }
}
export class UnsupportedProjectVersionError extends ProjectFormatError {
  constructor(version) {
    super(`Unsupported project schemaVersion: ${String(version)}`);
    this.name = "UnsupportedProjectVersionError";
  }
}
const isRecord = (value) => value !== null && typeof value === "object" && !Array.isArray(value);
function fail(path, message) { throw new ProjectFormatError(`${path}: ${message}`); }
function record(value, path) { if (!isRecord(value)) fail(path, "must be an object"); return value; }
function assertKeys(value, allowed, path) {
  for (const key of Object.keys(value)) if (!allowed.includes(key)) fail(path, `unknown property "${key}"`);
}
function string(value, path, min, max) {
  if (typeof value !== "string" || value.length < min || value.length > max) fail(path, `must be a string with length ${min}..${max}`);
  return value;
}
function integer(value, path, minimum = 0) {
  if (typeof value !== "number" || !Number.isSafeInteger(value) || value < minimum) fail(path, `must be a safe integer >= ${minimum}`);
  return value;
}
function dateTime(value, path) {
  const result = string(value, path, 1, 64);
  const pattern = /^([0-9]{4})-([0-9]{2})-([0-9]{2})T([0-9]{2}):([0-9]{2}):([0-9]{2})(?:\.([0-9]+))?(Z|([+-])([0-9]{2}):([0-9]{2}))$/;
  const match = pattern.exec(result);
  if (!match) fail(path, "must be an RFC 3339 date-time");
  const [, year, month, day, hour, minute, second, , , offsetHour, offsetMinute] = match;
  const y = Number(year), m = Number(month), d = Number(day);
  const leap = y % 4 === 0 && (y % 100 !== 0 || y % 400 === 0);
  const monthDays = [31, leap ? 29 : 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31];
  if (m < 1 || m > 12 || d < 1 || d > monthDays[m - 1] ||
      Number(hour) > 23 || Number(minute) > 59 || Number(second) > 59 ||
      (offsetHour !== undefined && (Number(offsetHour) > 23 || Number(offsetMinute) > 59)) ||
      !Number.isFinite(Date.parse(result))) fail(path, "must be a valid RFC 3339 date-time");
  return result;
}
function parseClip(value, path) {
  const item = record(value, path);
  assertKeys(item, ["clipId", "assetId", "startMs", "durationMs", "sourceInMs", "sourceOutMs"], path);
  const result = {
    clipId: string(item.clipId, `${path}.clipId`, 1, 128),
    assetId: string(item.assetId, `${path}.assetId`, 1, 128),
    startMs: integer(item.startMs, `${path}.startMs`),
    durationMs: integer(item.durationMs, `${path}.durationMs`),
  };
  if (item.sourceInMs !== undefined) result.sourceInMs = integer(item.sourceInMs, `${path}.sourceInMs`);
  if (item.sourceOutMs !== undefined) result.sourceOutMs = integer(item.sourceOutMs, `${path}.sourceOutMs`);
  return result;
}
function parseTrack(value, path) {
  const item = record(value, path);
  assertKeys(item, ["trackId", "kind", "clips"], path);
  if (!["video", "audio", "lyrics", "overlay"].includes(item.kind)) fail(`${path}.kind`, "must be video, audio, lyrics, or overlay");
  if (!Array.isArray(item.clips)) fail(`${path}.clips`, "must be an array");
  return {
    trackId: string(item.trackId, `${path}.trackId`, 1, 128),
    kind: item.kind,
    clips: item.clips.map((clip, index) => parseClip(clip, `${path}.clips[${index}]`)),
  };
}
function parseAudio(value) {
  if (value === null) return null;
  const item = record(value, "audio");
  assertKeys(item, ["assetId", "displayName", "durationMs", "sampleRateHz", "channels"], "audio");
  const result = {};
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
function parseAnalysis(value) {
  const item = record(value, "analysis");
  assertKeys(item, ["algorithmVersion", "bpm", "confidence", "beatTimesMs"], "analysis");
  const result = {};
  if (item.algorithmVersion !== undefined) result.algorithmVersion = string(item.algorithmVersion, "analysis.algorithmVersion", 0, 64);
  if (item.bpm !== undefined) {
    if (typeof item.bpm !== "number" || !Number.isFinite(item.bpm) || item.bpm <= 0 || item.bpm > 400) fail("analysis.bpm", "must be a number > 0 and <= 400");
    result.bpm = item.bpm;
  }
  if (item.confidence !== undefined) {
    if (typeof item.confidence !== "number" || !Number.isFinite(item.confidence) || item.confidence < 0 || item.confidence > 1) fail("analysis.confidence", "must be a number between 0 and 1");
    result.confidence = item.confidence;
  }
  if (item.beatTimesMs !== undefined) {
    if (!Array.isArray(item.beatTimesMs)) fail("analysis.beatTimesMs", "must be an array");
    result.beatTimesMs = item.beatTimesMs.map((beat, index) => integer(beat, `analysis.beatTimesMs[${index}]`));
  }
  return result;
}
/** Parse untrusted JSON into the strict Project Format v1 contract. */
export function parseProjectV1(input) {
  let value = input;
  if (typeof input === "string") {
    try { value = JSON.parse(input); }
    catch (error) { throw new ProjectFormatError(`project: invalid JSON (${error instanceof Error ? error.message : "parse error"})`); }
  }
  const root = record(value, "project");
  if (root.schemaVersion !== 1) throw new UnsupportedProjectVersionError(root.schemaVersion);
  assertKeys(root, ["schemaVersion", "projectId", "name", "createdAt", "updatedAt", "audio", "timeline", "analysis"], "project");
  const timeline = record(root.timeline, "timeline");
  assertKeys(timeline, ["durationMs", "tracks"], "timeline");
  if (!Array.isArray(timeline.tracks)) fail("timeline.tracks", "must be an array");
  const project = {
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
export function migrateProjectToV1(input) { return parseProjectV1(input); }
/** Stable JSON representation for interchange and deterministic round-trip tests. */
export function serializeProjectV1(input) { return JSON.stringify(parseProjectV1(input)); }
