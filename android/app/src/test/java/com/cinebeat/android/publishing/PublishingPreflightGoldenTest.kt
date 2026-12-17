package com.cinebeat.android.publishing

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.time.Duration
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class PublishingPreflightGoldenTest {
    private fun resource(name: String) = javaClass.classLoader
        ?.getResourceAsStream(name)
        ?: error("Missing test resource: $name")

    private fun readRegistry(): CapabilityRegistry =
        resource("provider-capability-registry-v1.json").bufferedReader().use(CapabilityRegistryJson::decode)

    private fun applyOverride(registry: CapabilityRegistry, json: JsonObject?): CapabilityRegistry {
        if (json == null) return registry
        val override = CapabilityRegistryJson.parseCapability(json)
        val retained = registry.entries.filterNot {
            it.platform == override.platform && it.deliveryType == override.deliveryType
        }
        return registry.copy(entries = retained + override)
    }

    @Test fun canonicalRegistryJsonDecodesSixDistinctRoutes() {
        val registry = readRegistry()
        assertEquals(1, registry.registryVersion)
        assertEquals(6, registry.entries.size)
        assertEquals(6, registry.entries.map { it.platform to it.deliveryType }.toSet().size)
        assertTrue(registry.entries.all { it.implementationStatus == ImplementationStatus.NOT_IMPLEMENTED })
    }

    @Test fun malformedAndUnknownRegistryValuesAreRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            CapabilityRegistryJson.decode("""{"registryVersion":1.5,"generatedAt":"2026-12-17T11:00:00Z","entries":[]}""".reader())
        }
        assertThrows(IllegalArgumentException::class.java) {
            CapabilityRegistryJson.decode("""{"registryVersion":1,"generatedAt":"2026-12-17T11:00:00Z","entries":[{"platform":"unknown","deliveryType":"social_video","implementationStatus":"not_implemented","freeCostStatus":"unknown","requiresUserSecret":false,"evidence":[]}]}""".reader())
        }
        assertThrows(IllegalArgumentException::class.java) {
            CapabilityRegistryJson.decode("""{"registryVersion":1,"generatedAt":"2026-12-17T11:00:00Z","entries":[{"platform":"youtube","deliveryType":"social_video","implementationStatus":"not_implemented","freeCostStatus":"unknown","evidence":[]}]}""".reader())
        }
        assertThrows(IllegalArgumentException::class.java) {
            CapabilityRegistryJson.decode("""{"registryVersion":1,"generatedAt":"2026-12-17T11:00:00Z","entries":[]} {}""".reader())
        }
    }

    @Test fun sharedGoldenVectorsMatchKotlinEvaluator() {
        val root = resource("preflight-golden-v1.json").bufferedReader().use {
            JsonParser.parseReader(it).asJsonObject
        }
        assertEquals(1, root.get("version").asInt)
        val canonical = readRegistry()
        val scenarios = root.getAsJsonArray("scenarios")
        assertTrue("golden suite must not be empty", scenarios.size() > 0)

        scenarios.forEach { element ->
            val scenario = element.asJsonObject
            val id = scenario.get("id").asString
            val destinationJson = scenario.getAsJsonObject("destination")
            val contextJson = scenario.getAsJsonObject("context")
            val expected = scenario.getAsJsonObject("expected")
            val registry = applyOverride(canonical, scenario.getAsJsonObject("capabilityOverride"))
            val destination = PreflightDestination(
                jobId = destinationJson.get("jobId").asString,
                destinationId = destinationJson.get("destinationId").asString,
                platform = enumValueOf(destinationJson.get("platform").asString.uppercase()),
                deliveryType = enumValueOf(destinationJson.get("deliveryType").asString.uppercase()),
                mediaKinds = destinationJson.getAsJsonArray("mediaKinds").map { it.asString }.toSet(),
            )
            val context = PreflightContext(
                networkAvailable = contextJson.get("networkAvailable").asBoolean,
                accountAuthorized = contextJson.get("accountAuthorized").asBoolean,
                eligibilitySatisfied = contextJson.get("eligibilitySatisfied").asBoolean,
                metadataComplete = contextJson.get("metadataComplete").asBoolean,
                rightsConfirmed = contextJson.get("rightsConfirmed").asBoolean,
                maxEvidenceAge = Duration.ofMillis(contextJson.get("maxEvidenceAgeMs").asLong),
            )
            val checkedAt = Instant.parse(scenario.get("now").asString)
            val report = evaluateDestinationPreflight(registry, destination, context, checkedAt)

            assertEquals("$id status", expected.get("status").asString.uppercase(), report.status.name)
            assertEquals("$id decision", expected.get("decision").asString.uppercase(), report.decision.name)
            assertEquals("$id reasons", expected.getAsJsonArray("reasons").map { it.asString }, report.reasons)
            assertEquals(
                "$id capability snapshot",
                expected.getAsJsonObject("capabilitySnapshot").get("implementationStatus").asString.uppercase(),
                report.capabilitySnapshot.implementationStatus.name,
            )
            assertEquals(
                "$id free-cost snapshot",
                expected.getAsJsonObject("capabilitySnapshot").get("freeCostStatus").asString.uppercase(),
                report.capabilitySnapshot.freeCostStatus.name,
            )
            assertEquals("$id secret snapshot", false, report.capabilitySnapshot.requiresUserSecret)
            val expectedMode = expected.get("resolvedDeliveryMode")
            assertEquals(
                "$id resolved delivery mode",
                if (expectedMode == null) null else expectedMode.asString.uppercase(),
                report.resolvedDeliveryMode?.name,
            )
            val expectedChecks = expected.getAsJsonArray("checks")
            assertEquals("$id check count", expectedChecks.size(), report.checks.size)
            expectedChecks.forEachIndexed { index, check ->
                val item = check.asJsonObject
                assertEquals("$id check[$index] id", item.get("checkId").asString, report.checks[index].checkId)
                assertEquals("$id check[$index] status", item.get("status").asString.uppercase(), report.checks[index].status.name)
            }
        }
    }
    @Test fun publishingReadinessPreviewKeepsAllCanonicalRoutesDenied() {
        val registry = readRegistry()
        val destinations = registry.entries.mapIndexed { index, capability ->
            PreflightDestination(
                jobId = "capability-preview",
                destinationId = "${capability.platform.name.lowercase()}-${capability.deliveryType.name.lowercase()}-$index",
                platform = capability.platform,
                deliveryType = capability.deliveryType,
                mediaKinds = when (capability.deliveryType) {
                    DeliveryType.SPOTIFY_AUDIO_RELEASE -> setOf("audio", "cover_art")
                    DeliveryType.SOCIAL_VIDEO, DeliveryType.SPOTIFY_MUSIC_VIDEO -> setOf("video")
                },
            )
        }
        val reports = evaluateDestinations(
            registry = registry,
            destinations = destinations,
            context = PreflightContext(
                networkAvailable = false,
                accountAuthorized = false,
                eligibilitySatisfied = false,
                metadataComplete = false,
                rightsConfirmed = false,
                maxEvidenceAge = Duration.ofDays(30),
            ),
            now = Instant.parse("2026-12-17T12:00:00Z"),
        )

        assertEquals(6, reports.size)
        assertEquals(6, reports.map { it.destinationId }.toSet().size)
        assertTrue(reports.all { it.status == PreflightStatus.UNVERIFIED })
        assertTrue(reports.all { it.decision == PreflightDecision.DENY })
        assertTrue(reports.all {
            it.capabilitySnapshot.implementationStatus == ImplementationStatus.NOT_IMPLEMENTED
        })
    }

}
