package com.cinebeat.android.project

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.io.Reader
import java.math.BigDecimal
import java.time.Instant

enum class ProjectTrackKind { VIDEO, AUDIO, LYRICS, OVERLAY }

data class ProjectClipV1(
    val clipId: String,
    val assetId: String,
    val startMs: Long,
    val durationMs: Long,
    val sourceInMs: Long? = null,
    val sourceOutMs: Long? = null,
)

data class ProjectTrackV1(
    val trackId: String,
    val kind: ProjectTrackKind,
    val clips: List<ProjectClipV1>,
)

data class ProjectAudioV1(
    val assetId: String? = null,
    val displayName: String? = null,
    val durationMs: Long? = null,
    val sampleRateHz: Long? = null,
    val channels: Int? = null,
)

data class ProjectAnalysisV1(
    val algorithmVersion: String? = null,
    val bpm: Double? = null,
    val confidence: Double? = null,
    val beatTimesMs: List<Long>? = null,
)

data class ProjectV1(
    val schemaVersion: Int = 1,
    val projectId: String,
    val name: String,
    val createdAt: String,
    val updatedAt: String? = null,
    val audio: ProjectAudioV1? = null,
    val audioWasPresent: Boolean = false,
    val timelineDurationMs: Long,
    val tracks: List<ProjectTrackV1>,
    val analysis: ProjectAnalysisV1? = null,
)

open class ProjectFormatException(message: String, cause: Throwable? = null) : IllegalArgumentException(message, cause)

class UnsupportedProjectVersionException(version: String) :
    ProjectFormatException("Unsupported project schemaVersion: $version")

/** Strict Project Format v1 decoder. Unknown fields fail closed to preserve interchange safety. */
object ProjectFormatV1Json {
    fun decode(reader: Reader): ProjectV1 = try {
        val root = JsonParser.parseReader(reader).requireObject("project")
        decodeRoot(root)
    } catch (error: ProjectFormatException) {
        throw error
    } catch (error: Exception) {
        throw ProjectFormatException("Malformed Project Format v1 JSON", error)
    }

    fun decode(json: String): ProjectV1 = json.reader().use(::decode)

    fun encode(project: ProjectV1): String {
        requireProject(project.schemaVersion == 1, "Only Project Format v1 can be encoded")
        val root = JsonObject().apply {
            addProperty("schemaVersion", 1)
            addProperty("projectId", project.projectId)
            addProperty("name", project.name)
            addProperty("createdAt", project.createdAt)
            project.updatedAt?.let { addProperty("updatedAt", it) }
            if (project.audioWasPresent || project.audio != null) {
                val audio = project.audio
                if (audio == null) add("audio", com.google.gson.JsonNull.INSTANCE)
                else add("audio", JsonObject().apply {
                    audio.assetId?.let { addProperty("assetId", it) }
                    audio.displayName?.let { addProperty("displayName", it) }
                    audio.durationMs?.let { addProperty("durationMs", it) }
                    audio.sampleRateHz?.let { addProperty("sampleRateHz", it) }
                    audio.channels?.let { addProperty("channels", it) }
                })
            }
            add("timeline", JsonObject().apply {
                addProperty("durationMs", project.timelineDurationMs)
                add("tracks", com.google.gson.JsonArray().apply {
                    project.tracks.forEach { track ->
                        add(JsonObject().apply {
                            addProperty("trackId", track.trackId)
                            addProperty("kind", track.kind.name.lowercase())
                            add("clips", com.google.gson.JsonArray().apply {
                                track.clips.forEach { clip ->
                                    add(JsonObject().apply {
                                        addProperty("clipId", clip.clipId)
                                        addProperty("assetId", clip.assetId)
                                        addProperty("startMs", clip.startMs)
                                        addProperty("durationMs", clip.durationMs)
                                        clip.sourceInMs?.let { addProperty("sourceInMs", it) }
                                        clip.sourceOutMs?.let { addProperty("sourceOutMs", it) }
                                    })
                                }
                            })
                        })
                    }
                })
            })
            project.analysis?.let { analysis ->
                add("analysis", JsonObject().apply {
                    analysis.algorithmVersion?.let { addProperty("algorithmVersion", it) }
                    analysis.bpm?.let { addProperty("bpm", it) }
                    analysis.confidence?.let { addProperty("confidence", it) }
                    analysis.beatTimesMs?.let { beats ->
                        add("beatTimesMs", com.google.gson.JsonArray().apply {
                            beats.forEach { add(it) }
                        })
                    }
                })
            }
        }
        val serialized = com.google.gson.GsonBuilder().serializeNulls().create().toJson(root)
        // Validate in-memory models through the same strict decoder used for imported JSON.
        decode(serialized)
        return serialized
    }

    /** Version 1 is the only supported source and target; this is an explicit no-op migration. */
    fun migrateToV1(reader: Reader): ProjectV1 = decode(reader)

    fun migrateToV1(json: String): ProjectV1 = decode(json)

    private fun decodeRoot(root: JsonObject): ProjectV1 {
        val version = root.get("schemaVersion")
        if (version == null || !version.isJsonPrimitive || !version.asJsonPrimitive.isNumber ||
            version.asBigDecimalOrNull()?.compareTo(BigDecimal.ONE) != 0
        ) {
            throw UnsupportedProjectVersionException(version?.toString() ?: "missing")
        }
        root.rejectUnknown(setOf("schemaVersion", "projectId", "name", "createdAt", "updatedAt", "audio", "timeline", "analysis"), "project")

        val timeline = root.requiredObject("timeline")
        timeline.rejectUnknown(setOf("durationMs", "tracks"), "timeline")
        val tracks = timeline.requiredArray("tracks").mapIndexed { index, element ->
            parseTrack(element.requireObject("timeline.tracks[$index]"), "timeline.tracks[$index]")
        }

        val audioElement = root.get("audio")
        val audio = when {
            audioElement == null || audioElement.isJsonNull -> null
            else -> parseAudio(audioElement.requireObject("audio"))
        }
        val analysis = root.get("analysis")?.let { parseAnalysis(it.requireObject("analysis")) }

        return ProjectV1(
            projectId = root.requiredString("projectId", 1, 128),
            name = root.requiredString("name", 1, 80),
            createdAt = root.requiredDateTime("createdAt"),
            updatedAt = root.optionalDateTime("updatedAt"),
            audio = audio,
            audioWasPresent = audioElement != null,
            timelineDurationMs = timeline.requiredLong("durationMs"),
            tracks = tracks,
            analysis = analysis,
        )
    }

    private fun parseTrack(item: JsonObject, path: String): ProjectTrackV1 {
        item.rejectUnknown(setOf("trackId", "kind", "clips"), path)
        val kind = enumValue<ProjectTrackKind>(item.requiredString("kind", 1, 16), "$path.kind")
        return ProjectTrackV1(
            trackId = item.requiredString("trackId", 1, 128),
            kind = kind,
            clips = item.requiredArray("clips").mapIndexed { index, element ->
                parseClip(element.requireObject("$path.clips[$index]"), "$path.clips[$index]")
            },
        )
    }

    private fun parseClip(item: JsonObject, path: String): ProjectClipV1 {
        item.rejectUnknown(setOf("clipId", "assetId", "startMs", "durationMs", "sourceInMs", "sourceOutMs"), path)
        return ProjectClipV1(
            clipId = item.requiredString("clipId", 1, 128),
            assetId = item.requiredString("assetId", 1, 128),
            startMs = item.requiredLong("startMs"),
            durationMs = item.requiredLong("durationMs"),
            sourceInMs = item.optionalLong("sourceInMs"),
            sourceOutMs = item.optionalLong("sourceOutMs"),
        )
    }

    private fun parseAudio(item: JsonObject): ProjectAudioV1 {
        item.rejectUnknown(setOf("assetId", "displayName", "durationMs", "sampleRateHz", "channels"), "audio")
        val sampleRate = item.optionalLong("sampleRateHz")?.also {
            requireProject(it >= 1, "audio.sampleRateHz must be >= 1")
        }
        val channels = item.optionalLong("channels")?.also {
            requireProject(it in 1..32, "audio.channels must be between 1 and 32")
        }?.toInt()
        return ProjectAudioV1(
            assetId = item.optionalString("assetId", 1, 128),
            displayName = item.optionalString("displayName", 0, 255),
            durationMs = item.optionalLong("durationMs"),
            sampleRateHz = sampleRate,
            channels = channels,
        )
    }

    private fun parseAnalysis(item: JsonObject): ProjectAnalysisV1 {
        item.rejectUnknown(setOf("algorithmVersion", "bpm", "confidence", "beatTimesMs"), "analysis")
        val bpm = item.optionalNumber("bpm")?.toDouble()?.also {
            requireProject(it.isFinite() && it > 0.0 && it <= 400.0, "analysis.bpm must be > 0 and <= 400")
        }
        val confidence = item.optionalNumber("confidence")?.toDouble()?.also {
            requireProject(it.isFinite() && it in 0.0..1.0, "analysis.confidence must be between 0 and 1")
        }
        val beats = item.get("beatTimesMs")?.let { value ->
            requireProject(value.isJsonArray, "analysis.beatTimesMs must be an array")
            value.asJsonArray.mapIndexed { index, element ->
                element.requireNonNegativeLong("analysis.beatTimesMs[$index]")
            }
        }
        return ProjectAnalysisV1(
            algorithmVersion = item.optionalString("algorithmVersion", 0, 64),
            bpm = bpm,
            confidence = confidence,
            beatTimesMs = beats,
        )
    }

    private inline fun <reified T : Enum<T>> enumValue(value: String, path: String): T =
        enumValues<T>().firstOrNull { it.name.lowercase() == value }
            ?: throw ProjectFormatException("$path has an unsupported value: $value")
}

private fun JsonElement.requireObject(path: String): JsonObject {
    requireProject(isJsonObject, "$path must be an object")
    return asJsonObject
}

private fun JsonObject.rejectUnknown(allowed: Set<String>, path: String) {
    val unknown = keySet().firstOrNull { it !in allowed }
    requireProject(unknown == null, "$path has unknown property: $unknown")
}

private fun JsonObject.requiredString(field: String, min: Int, max: Int): String {
    val value = get(field) ?: throw ProjectFormatException("$field is required")
    requireProject(value.isJsonPrimitive && value.asJsonPrimitive.isString, "$field must be a string")
    val result = value.asString
    requireProject(result.length in min..max, "$field length must be $min..$max")
    return result
}

private fun JsonObject.optionalString(field: String, min: Int, max: Int): String? {
    val value = get(field) ?: return null
    requireProject(value.isJsonPrimitive && value.asJsonPrimitive.isString, "$field must be a string")
    val result = value.asString
    requireProject(result.length in min..max, "$field length must be $min..$max")
    return result
}

private fun JsonObject.requiredDateTime(field: String): String {
    val value = requiredString(field, 1, 64)
    parseInstant(value, field)
    return value
}

private fun JsonObject.optionalDateTime(field: String): String? =
    if (has(field)) requiredDateTime(field) else null

private fun parseInstant(value: String, field: String) {
    try {
        Instant.parse(value)
    } catch (error: Exception) {
        throw ProjectFormatException("$field must be an RFC 3339 date-time", error)
    }
}

private fun JsonObject.requiredObject(field: String): JsonObject =
    get(field)?.requireObject(field) ?: throw ProjectFormatException("$field is required")

private fun JsonObject.requiredArray(field: String) =
    get(field)?.let {
        requireProject(it.isJsonArray, "$field must be an array")
        it.asJsonArray
    } ?: throw ProjectFormatException("$field is required")

private fun JsonObject.requiredLong(field: String): Long =
    get(field)?.requireNonNegativeLong(field) ?: throw ProjectFormatException("$field is required")

private fun JsonObject.optionalLong(field: String): Long? =
    if (has(field)) get(field)?.requireNonNegativeLong(field) else null

private fun JsonElement.requireNonNegativeLong(path: String): Long {
    val number = asBigDecimalOrNull()
        ?: throw ProjectFormatException("$path must be an integer")
    requireProject(number.stripTrailingZeros().scale() <= 0, "$path must be an integer")
    val value = try {
        number.longValueExact()
    } catch (error: Exception) {
        throw ProjectFormatException("$path is outside the supported integer range", error)
    }
    requireProject(value >= 0 && value <= 9_007_199_254_740_991L, "$path must be a safe non-negative integer")
    return value
}

private fun JsonObject.optionalNumber(field: String): BigDecimal? {
    if (!has(field)) return null
    return get(field).asBigDecimalOrNull() ?: throw ProjectFormatException("$field must be a number")
}

private fun JsonElement.asBigDecimalOrNull(): BigDecimal? =
    if (isJsonPrimitive && asJsonPrimitive.isNumber) runCatching { asBigDecimal }.getOrNull() else null

private fun requireProject(condition: Boolean, message: String) {
    if (!condition) throw ProjectFormatException(message)
}
