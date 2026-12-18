package com.cinebeat.android.publishing

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonNull
import com.google.gson.JsonObject
import com.google.gson.JsonPrimitive
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import java.io.Reader
import java.math.BigDecimal
import java.net.URI
import java.time.Instant

/**
 * Strict decoder for the canonical provider-capability-registry-v1.json contract.
 * No Android framework APIs are used, so JVM tests exercise the production decoder.
 */
object CapabilityRegistryJson {
    fun decode(reader: Reader): CapabilityRegistry = try {
        decodeDocument(reader)
    } catch (error: IllegalArgumentException) {
        throw error
    } catch (error: Exception) {
        throw IllegalArgumentException("Malformed provider capability registry JSON", error)
    }

    private fun decodeDocument(reader: Reader): CapabilityRegistry {
        val jsonReader = JsonReader(reader).apply { setStrictness(com.google.gson.Strictness.STRICT) }
        val root = readJsonElement(jsonReader).requireObject("registry")
        require(jsonReader.peek() == JsonToken.END_DOCUMENT) { "registry must contain one JSON document" }
        val version = root.requiredInt("registryVersion")
        val generatedAt = root.requiredInstant("generatedAt")
        val entries = root.requiredArray("entries").mapIndexed { index, element ->
            parseCapability(element.requireObject("entries[$index]"))
        }
        return CapabilityRegistry(version, generatedAt, entries)
    }

    internal fun parseCapability(json: JsonObject): ProviderCapability {
        val platform = enumValue<PublishingPlatform>(json.requiredString("platform"), "platform")
        val deliveryType = enumValue<DeliveryType>(json.requiredString("deliveryType"), "deliveryType")
        val implementation = enumValue<ImplementationStatus>(
            json.requiredString("implementationStatus"), "implementationStatus",
        )
        val cost = enumValue<FreeCostStatus>(json.requiredString("freeCostStatus"), "freeCostStatus")
        val requiresSecret = json.requiredBoolean("requiresUserSecret")
        val evidence = json.requiredArray("evidence").mapIndexed { index, element ->
            val item = element.requireObject("evidence[$index]")
            val sourceType = item.requiredString("sourceType")
            require(sourceType == "official_provider_documentation") {
                "evidence[$index].sourceType must be official_provider_documentation"
            }
            val url = item.requiredString("url")
            val uri = runCatching { URI(url) }.getOrNull()
            require(uri != null && uri.isAbsolute) { "evidence[$index].url must be an absolute URI" }
            ProviderEvidence(
                sourceType = sourceType,
                url = url,
                checkedAt = item.requiredInstant("checkedAt"),
                claim = item.requiredString("claim"),
            )
        }
        val mode = json.optionalString("deliveryMode")?.let {
            enumValue<DeliveryMode>(it, "deliveryMode")
        }
        return ProviderCapability(
            platform = platform,
            deliveryType = deliveryType,
            implementationStatus = implementation,
            freeCostStatus = cost,
            deliveryMode = mode,
            requiresUserSecret = requiresSecret,
            evidence = evidence,
        )
    }

    private inline fun <reified T : Enum<T>> enumValue(value: String, field: String): T =
        enumValues<T>().firstOrNull { it.name.lowercase() == value }
            ?: throw IllegalArgumentException("Unknown $field value: $value")
}

private fun readJsonElement(reader: JsonReader): JsonElement = when (reader.peek()) {
    JsonToken.BEGIN_OBJECT -> JsonObject().apply {
        reader.beginObject()
        while (reader.hasNext()) {
            val name = reader.nextName()
            require(!has(name)) { "Duplicate JSON object member: $name" }
            add(name, readJsonElement(reader))
        }
        reader.endObject()
    }
    JsonToken.BEGIN_ARRAY -> JsonArray().apply {
        reader.beginArray()
        while (reader.hasNext()) add(readJsonElement(reader))
        reader.endArray()
    }
    JsonToken.STRING -> JsonPrimitive(reader.nextString())
    JsonToken.NUMBER -> JsonPrimitive(BigDecimal(reader.nextString()))
    JsonToken.BOOLEAN -> JsonPrimitive(reader.nextBoolean())
    JsonToken.NULL -> {
        reader.nextNull()
        JsonNull.INSTANCE
    }
    else -> throw IllegalArgumentException("Unexpected JSON token: ${reader.peek()}")
}

private fun JsonElement.requireObject(label: String): JsonObject =
    takeIf { it.isJsonObject }?.asJsonObject
        ?: throw IllegalArgumentException("$label must be a JSON object")

private fun JsonObject.requiredString(field: String): String {
    val value = get(field)
    require(value != null && value.isJsonPrimitive && value.asJsonPrimitive.isString) {
        "$field must be a string"
    }
    return value.asString
}

private fun JsonObject.optionalString(field: String): String? {
    val value = get(field) ?: return null
    if (value.isJsonNull) return null
    require(value.isJsonPrimitive && value.asJsonPrimitive.isString) {
        "$field must be a string when present"
    }
    return value.asString
}

private fun JsonObject.requiredBoolean(field: String): Boolean {
    val value = get(field)
    require(value != null && value.isJsonPrimitive && value.asJsonPrimitive.isBoolean) {
        "$field must be a boolean"
    }
    return value.asBoolean
}

private fun JsonObject.requiredInt(field: String): Int {
    val value = get(field)
    require(value != null && value.isJsonPrimitive && value.asJsonPrimitive.isNumber) {
        "$field must be an integer"
    }
    val number = value.asBigDecimal
    require(number.stripTrailingZeros().scale() <= 0) { "$field must be an integer" }
    return runCatching { number.intValueExact() }
        .getOrElse { throw IllegalArgumentException("$field is outside the supported integer range") }
}

private fun JsonObject.requiredInstant(field: String): Instant {
    val raw = requiredString(field)
    return runCatching { Instant.parse(raw) }
        .getOrElse { throw IllegalArgumentException("$field must be an ISO-8601 instant", it) }
}

private fun JsonObject.requiredArray(field: String): List<JsonElement> {
    val value = get(field)
    require(value != null && value.isJsonArray) { "$field must be an array" }
    return value.asJsonArray.toList()
}
