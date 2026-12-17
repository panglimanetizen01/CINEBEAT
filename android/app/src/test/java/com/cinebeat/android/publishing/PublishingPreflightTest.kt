package com.cinebeat.android.publishing

import java.time.Duration
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class PublishingPreflightTest {
    private val now = Instant.parse("2026-12-17T12:00:00Z")
    private val maxAge = Duration.ofHours(24)

    // Synthetic test-only URL; it is not evidence of any real provider capability.
    private fun evidence(
        checkedAt: Instant = now.minusSeconds(3600),
        url: String = "https://developers.example.test/upload",
        sourceType: String = "official_provider_documentation",
    ) = ProviderEvidence(sourceType, url, checkedAt)

    private fun capability(
        platform: PublishingPlatform = PublishingPlatform.YOUTUBE,
        deliveryType: DeliveryType = DeliveryType.SOCIAL_VIDEO,
        implementation: ImplementationStatus = ImplementationStatus.VERIFIED,
        cost: FreeCostStatus = FreeCostStatus.NO_MANDATORY_USER_COST,
        mode: DeliveryMode? = DeliveryMode.DIRECT_FREE,
        secret: Boolean = false,
        evidence: List<ProviderEvidence> = listOf(evidence()),
    ) = ProviderCapability(platform, deliveryType, implementation, cost, mode, secret, evidence)

    private fun registry(vararg entries: ProviderCapability) =
        CapabilityRegistry(1, now, entries.toList())

    private fun destination(
        platform: PublishingPlatform = PublishingPlatform.YOUTUBE,
        deliveryType: DeliveryType = DeliveryType.SOCIAL_VIDEO,
        media: Set<String> = setOf("video"),
        id: String = "destination-1",
    ) = PreflightDestination("job-1", id, platform, deliveryType, media)

    private fun context(
        network: Boolean = true,
        account: Boolean = true,
        eligibility: Boolean = true,
        metadata: Boolean = true,
        rights: Boolean = true,
    ) = PreflightContext(network, account, eligibility, metadata, rights, maxAge)

    private fun evaluate(
        entry: ProviderCapability = capability(),
        target: PreflightDestination = destination(),
        ctx: PreflightContext = context(),
    ) = evaluateDestinationPreflight(registry(entry), target, ctx, now)

    @Test fun verifiedFreeDirectRouteIsReady() {
        val result = evaluate()
        assertEquals(PreflightStatus.READY, result.status)
        assertEquals(PreflightDecision.ALLOW_DIRECT, result.decision)
        assertEquals(DeliveryMode.DIRECT_FREE, result.resolvedDeliveryMode)
        assertTrue(result.reasons.isEmpty())
    }

    @Test fun missingAndDuplicateCapabilitiesFailClosed() {
        val target = destination()
        val missing = evaluateDestinationPreflight(registry(), target, context(), now)
        assertEquals(PreflightStatus.UNVERIFIED, missing.status)
        assertTrue(missing.reasons.contains("capability_missing"))

        val duplicate = evaluateDestinationPreflight(registry(capability(), capability()), target, context(), now)
        assertEquals(PreflightDecision.DENY, duplicate.decision)
        assertTrue(duplicate.reasons.contains("capability_ambiguous"))
    }

    @Test fun allSixCheckedInRoutesRemainDeniedUntilVerified() {
        val entries = listOf(
            capability(PublishingPlatform.YOUTUBE),
            capability(PublishingPlatform.TIKTOK),
            capability(PublishingPlatform.INSTAGRAM),
            capability(PublishingPlatform.FACEBOOK),
            capability(PublishingPlatform.SPOTIFY, DeliveryType.SPOTIFY_AUDIO_RELEASE),
            capability(PublishingPlatform.SPOTIFY, DeliveryType.SPOTIFY_MUSIC_VIDEO),
        ).map {
            it.copy(
                implementationStatus = ImplementationStatus.NOT_IMPLEMENTED,
                freeCostStatus = FreeCostStatus.UNKNOWN,
                deliveryMode = null,
                evidence = emptyList(),
            )
        }
        assertEquals(6, entries.size)
        entries.forEach { entry ->
            val media = if (entry.deliveryType == DeliveryType.SPOTIFY_AUDIO_RELEASE)
                setOf("audio", "cover_art") else setOf("video")
            val result = evaluateDestinationPreflight(
                registry(*entries.toTypedArray()),
                destination(entry.platform, entry.deliveryType, media),
                context(),
                now,
            )
            assertEquals(PreflightStatus.UNVERIFIED, result.status)
            assertEquals(PreflightDecision.DENY, result.decision)
        }
    }

    @Test fun unknownAndPaidCostAndUnverifiedImplementationAreDenied() {
        assertEquals(PreflightDecision.DENY,
            evaluate(capability(implementation = ImplementationStatus.NOT_IMPLEMENTED)).decision)
        assertEquals(PreflightDecision.DENY,
            evaluate(capability(cost = FreeCostStatus.UNKNOWN)).decision)
        assertEquals(PreflightDecision.DENY,
            evaluate(capability(cost = FreeCostStatus.PAID_REQUIRED)).decision)
    }

    @Test fun staleFutureNonHttpsAndNonOfficialEvidenceAreDenied() {
        val invalid = listOf(
            evidence(checkedAt = now.minus(Duration.ofDays(2))),
            evidence(checkedAt = now.plusSeconds(1)),
            evidence(url = "http://developers.example.test/upload"),
            evidence(sourceType = "community_blog"),
        )
        invalid.forEach { item ->
            assertEquals(PreflightDecision.DENY,
                evaluate(capability(evidence = listOf(item))).decision)
        }
    }

    @Test fun userSuppliedSecretRequirementIsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            evaluate(capability(secret = true))
        }
    }

    @Test fun eachDeliveryTypeEnforcesItsMediaRequirements() {
        val audio = capability(
            PublishingPlatform.SPOTIFY, DeliveryType.SPOTIFY_AUDIO_RELEASE,
            mode = DeliveryMode.LOCAL_EXPORT,
        )
        val missingCover = evaluate(
            audio,
            destination(PublishingPlatform.SPOTIFY, DeliveryType.SPOTIFY_AUDIO_RELEASE, setOf("audio")),
        )
        assertEquals(PreflightStatus.BLOCKED, missingCover.status)
        assertTrue(missingCover.reasons.contains("media_incompatible"))

        val musicVideo = capability(
            PublishingPlatform.SPOTIFY, DeliveryType.SPOTIFY_MUSIC_VIDEO,
            mode = DeliveryMode.LOCAL_EXPORT,
        )
        val missingVideo = evaluate(
            musicVideo,
            destination(PublishingPlatform.SPOTIFY, DeliveryType.SPOTIFY_MUSIC_VIDEO, setOf("audio")),
        )
        assertEquals(PreflightStatus.BLOCKED, missingVideo.status)
    }

    @Test fun rightsMetadataAndDirectDeliveryPrerequisitesAreHardGates() {
        assertEquals(PreflightStatus.BLOCKED, evaluate(ctx = context(rights = false)).status)
        assertEquals(PreflightStatus.BLOCKED, evaluate(ctx = context(metadata = false)).status)
        assertEquals(PreflightStatus.BLOCKED, evaluate(ctx = context(account = false)).status)
        assertEquals(PreflightStatus.BLOCKED, evaluate(ctx = context(eligibility = false)).status)
        assertEquals(PreflightStatus.BLOCKED, evaluate(ctx = context(network = false)).status)
    }

    @Test fun officialHandoffAndLocalExportRequireUserAction() {
        val handoff = evaluate(capability(mode = DeliveryMode.OFFICIAL_HANDOFF))
        assertEquals(PreflightStatus.REQUIRES_USER_ACTION, handoff.status)
        assertEquals(PreflightDecision.HANDOFF, handoff.decision)

        val export = evaluate(capability(mode = DeliveryMode.LOCAL_EXPORT))
        assertEquals(PreflightStatus.REQUIRES_USER_ACTION, export.status)
        assertEquals(PreflightDecision.EXPORT, export.decision)
    }

    @Test fun destinationEvaluationIsIndependent() {
        val entries = listOf(
            capability(PublishingPlatform.YOUTUBE),
            capability(PublishingPlatform.TIKTOK, implementation = ImplementationStatus.NOT_IMPLEMENTED),
        )
        val results = evaluateDestinations(
            registry(*entries.toTypedArray()),
            listOf(destination(), destination(PublishingPlatform.TIKTOK, id = "tiktok-1")),
            context(),
            now,
        )
        assertEquals(listOf(PreflightStatus.READY, PreflightStatus.UNVERIFIED), results.map { it.status })
    }

    @Test fun dispatchRequiresExplicitPublishAllAndRightsConfirmation() {
        assertThrows(IllegalArgumentException::class.java) {
            assertPublishAllConfirmed(PublishingJobConfirmation(null, null))
        }
        assertThrows(IllegalArgumentException::class.java) {
            assertPublishAllConfirmed(PublishingJobConfirmation(
                PublishConfirmation("publish_all", now),
                RightsConfirmation(false, now),
            ))
        }
        assertTrue(runCatching {
            assertPublishAllConfirmed(PublishingJobConfirmation(
                PublishConfirmation("publish_all", now),
                RightsConfirmation(true, now),
            ))
        }.isSuccess)
    }

    @Test fun invalidRegistryAndDestinationInputsAreRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            evaluateDestinationPreflight(CapabilityRegistry(2, now, listOf(capability())), destination(), context(), now)
        }
        assertThrows(IllegalArgumentException::class.java) {
            evaluateDestinationPreflight(registry(capability()), destination().copy(jobId = " "), context(), now)
        }
        assertThrows(IllegalArgumentException::class.java) {
            evaluateDestinationPreflight(
                registry(capability()), destination(),
                context().copy(maxEvidenceAge = Duration.ZERO), now,
            )
        }
    }
}
