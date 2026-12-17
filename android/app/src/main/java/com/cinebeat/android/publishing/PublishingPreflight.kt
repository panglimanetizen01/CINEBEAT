package com.cinebeat.android.publishing

import java.net.URI
import java.time.Duration
import java.time.Instant

enum class PublishingPlatform { YOUTUBE, TIKTOK, INSTAGRAM, FACEBOOK, SPOTIFY }
enum class DeliveryType { SOCIAL_VIDEO, SPOTIFY_AUDIO_RELEASE, SPOTIFY_MUSIC_VIDEO }
enum class DeliveryMode { DIRECT_FREE, OFFICIAL_HANDOFF, LOCAL_EXPORT }
enum class ImplementationStatus { NOT_IMPLEMENTED, EXPERIMENTAL, IMPLEMENTED_UNVERIFIED, VERIFIED }
enum class FreeCostStatus { NO_MANDATORY_USER_COST, PAID_REQUIRED, UNKNOWN }
enum class PreflightStatus { READY, REQUIRES_USER_ACTION, BLOCKED, UNVERIFIED }
enum class PreflightDecision { ALLOW_DIRECT, HANDOFF, EXPORT, DENY }
enum class CheckStatus { PASS, FAIL }

data class ProviderEvidence(val sourceType: String, val url: String, val checkedAt: Instant, val claim: String = "")
data class ProviderCapability(
    val platform: PublishingPlatform,
    val deliveryType: DeliveryType,
    val implementationStatus: ImplementationStatus,
    val freeCostStatus: FreeCostStatus,
    val deliveryMode: DeliveryMode?,
    val requiresUserSecret: Boolean,
    val evidence: List<ProviderEvidence>,
)
data class CapabilityRegistry(val registryVersion: Int, val generatedAt: Instant, val entries: List<ProviderCapability>)
data class PreflightDestination(
    val jobId: String,
    val destinationId: String,
    val platform: PublishingPlatform,
    val deliveryType: DeliveryType,
    val mediaKinds: Set<String>,
)
data class PreflightContext(
    val networkAvailable: Boolean,
    val accountAuthorized: Boolean,
    val eligibilitySatisfied: Boolean,
    val metadataComplete: Boolean,
    val rightsConfirmed: Boolean,
    val maxEvidenceAge: Duration,
)
data class PreflightCheck(val checkId: String, val status: CheckStatus, val message: String)
data class CapabilitySnapshot(
    val implementationStatus: ImplementationStatus,
    val freeCostStatus: FreeCostStatus,
    val requiresUserSecret: Boolean,
)
data class PreflightReport(
    val contractVersion: Int,
    val jobId: String,
    val destinationId: String,
    val platform: PublishingPlatform,
    val deliveryType: DeliveryType,
    val checkedAt: Instant,
    val status: PreflightStatus,
    val decision: PreflightDecision,
    val capabilitySnapshot: CapabilitySnapshot,
    val checks: List<PreflightCheck>,
    val reasons: List<String>,
    val resolvedDeliveryMode: DeliveryMode? = null,
    val nextAction: String? = null,
)
data class PublishConfirmation(val action: String, val confirmedAt: Instant?)
data class RightsConfirmation(val confirmed: Boolean, val confirmedAt: Instant?)
data class PublishingJobConfirmation(
    val confirmation: PublishConfirmation?,
    val rights: RightsConfirmation?,
)

private val requiredMedia = mapOf(
    DeliveryType.SOCIAL_VIDEO to setOf("video"),
    DeliveryType.SPOTIFY_AUDIO_RELEASE to setOf("audio", "cover_art"),
    DeliveryType.SPOTIFY_MUSIC_VIDEO to setOf("video"),
)

private fun isOfficialHttpsEvidence(item: ProviderEvidence, now: Instant, maxAge: Duration): Boolean {
    if (item.sourceType != "official_provider_documentation") return false
    val uri = runCatching { URI(item.url) }.getOrNull() ?: return false
    if (uri.scheme?.equals("https", ignoreCase = true) != true || uri.host.isNullOrBlank()) return false
    val age = runCatching { Duration.between(item.checkedAt, now) }.getOrNull() ?: return false
    return !age.isNegative && age <= maxAge
}

private fun addCheck(
    checks: MutableList<PreflightCheck>,
    id: String,
    passed: Boolean,
    success: String,
    failure: String,
) {
    checks += PreflightCheck(id, if (passed) CheckStatus.PASS else CheckStatus.FAIL, if (passed) success else failure)
}

private fun makeReport(
    destination: PreflightDestination,
    now: Instant,
    snapshot: CapabilitySnapshot,
    status: PreflightStatus,
    decision: PreflightDecision,
    checks: List<PreflightCheck>,
    reasons: List<String>,
    mode: DeliveryMode? = null,
    nextAction: String? = null,
) = PreflightReport(
    contractVersion = 1,
    jobId = destination.jobId,
    destinationId = destination.destinationId,
    platform = destination.platform,
    deliveryType = destination.deliveryType,
    checkedAt = now,
    status = status,
    decision = decision,
    capabilitySnapshot = snapshot,
    checks = checks.toList(),
    reasons = reasons.toList(),
    resolvedDeliveryMode = mode,
    nextAction = nextAction,
)

/**
 * Provider-neutral fail-closed evaluator. It makes eligibility decisions only;
 * it never performs OAuth, network calls, uploads, persistence, or credential handling.
 */
fun evaluateDestinationPreflight(
    registry: CapabilityRegistry,
    destination: PreflightDestination,
    context: PreflightContext,
    now: Instant,
): PreflightReport {
    require(registry.registryVersion == 1) { "unsupported capability registry version" }
    require(destination.jobId.isNotBlank() && destination.destinationId.isNotBlank()) {
        "jobId and destinationId are required"
    }
    require(!context.maxEvidenceAge.isZero && !context.maxEvidenceAge.isNegative) {
        "maxEvidenceAge must be positive"
    }

    val checks = mutableListOf<PreflightCheck>()
    val reasons = mutableListOf<String>()
    val matching = registry.entries.filter {
        it.platform == destination.platform && it.deliveryType == destination.deliveryType
    }
    val fallback = CapabilitySnapshot(ImplementationStatus.NOT_IMPLEMENTED, FreeCostStatus.UNKNOWN, false)

    if (matching.size != 1) {
        addCheck(
            checks, "capability_entry", false,
            "Exactly one matching provider capability exists.",
            "Exactly one matching provider capability must exist.",
        )
        reasons += if (matching.isEmpty()) "capability_missing" else "capability_ambiguous"
        return makeReport(
            destination, now, fallback, PreflightStatus.UNVERIFIED, PreflightDecision.DENY,
            checks, reasons, nextAction = "Add one unambiguous capability registry entry.",
        )
    }

    val capability = matching.single()
    require(!capability.requiresUserSecret) { "registry capability violates the no-user-secret contract" }

    val verified = capability.implementationStatus == ImplementationStatus.VERIFIED
    val free = capability.freeCostStatus == FreeCostStatus.NO_MANDATORY_USER_COST
    val mode = capability.deliveryMode
    val evidenceFresh = capability.evidence.isNotEmpty() &&
        capability.evidence.all { isOfficialHttpsEvidence(it, now, context.maxEvidenceAge) }
    val snapshot = CapabilitySnapshot(capability.implementationStatus, capability.freeCostStatus, false)

    addCheck(checks, "capability_verified", verified,
        "Provider capability implementation is verified.", "Provider capability is not verified.")
    addCheck(checks, "free_cost_policy", free,
        "No mandatory user cost is recorded.", "Free-only cost status is not verified.")
    addCheck(checks, "official_evidence", evidenceFresh,
        "Current official HTTPS provider evidence is present.",
        "Official provider evidence is missing, invalid, future-dated, or stale.")
    addCheck(checks, "user_secret_policy", true,
        "No user-supplied secret is required.", "A prohibited user-supplied secret is required.")
    addCheck(checks, "delivery_mode", mode != null,
        "A supported delivery mode is declared.", "A supported delivery mode is not declared.")

    if (!verified) reasons += "capability_not_verified"
    if (!free) reasons += "free_cost_not_verified"
    if (!evidenceFresh) reasons += "official_evidence_not_current"
    if (mode == null) reasons += "delivery_mode_missing"

    val needed = requiredMedia[destination.deliveryType].orEmpty()
    val mediaValid = needed.isNotEmpty() && destination.mediaKinds.containsAll(needed)
    addCheck(checks, "media_compatibility", mediaValid,
        "Required media types are present.",
        "Required media types are missing or the delivery type is unsupported.")
    if (!mediaValid) reasons += "media_incompatible"

    addCheck(checks, "rights_confirmation", context.rightsConfirmed,
        "Distribution rights are confirmed.", "Rights confirmation is required.")
    if (!context.rightsConfirmed) reasons += "rights_not_confirmed"

    addCheck(checks, "metadata_complete", context.metadataComplete,
        "Required destination metadata is complete.", "Destination metadata is incomplete.")
    if (!context.metadataComplete) reasons += "metadata_incomplete"

    when (mode) {
        DeliveryMode.DIRECT_FREE -> {
            addCheck(checks, "account_authorized", context.accountAuthorized,
                "Destination account is authorized.", "An authorized destination account is required.")
            addCheck(checks, "provider_eligibility", context.eligibilitySatisfied,
                "Provider eligibility requirements are satisfied.",
                "Provider eligibility requirements are not satisfied.")
            addCheck(checks, "network_available", context.networkAvailable,
                "Network connectivity is available.", "Network connectivity is required for direct delivery.")
            if (!context.accountAuthorized) reasons += "account_not_authorized"
            if (!context.eligibilitySatisfied) reasons += "provider_eligibility_not_satisfied"
            if (!context.networkAvailable) reasons += "network_unavailable"
        }
        DeliveryMode.OFFICIAL_HANDOFF -> {
            addCheck(checks, "network_available", context.networkAvailable,
                "Network connectivity is available for the official handoff.",
                "Network connectivity is required for the official handoff.")
            if (!context.networkAvailable) reasons += "network_unavailable"
        }
        DeliveryMode.LOCAL_EXPORT, null -> Unit
    }

    val capabilityReady = verified && free && evidenceFresh && mode != null
    val baseChecksPassed = mediaValid && context.rightsConfirmed && context.metadataComplete
    val allChecksPassed = checks.all { it.status == CheckStatus.PASS }

    if (!capabilityReady) return makeReport(
        destination, now, snapshot, PreflightStatus.UNVERIFIED, PreflightDecision.DENY,
        checks, reasons,
        nextAction = "Verify the provider route, official evidence, and no-cost requirements before enabling it.",
    )
    if (!baseChecksPassed || !allChecksPassed) return makeReport(
        destination, now, snapshot, PreflightStatus.BLOCKED, PreflightDecision.DENY,
        checks, reasons,
        nextAction = "Resolve every failed preflight check and run preflight again.",
    )

    if (mode == DeliveryMode.OFFICIAL_HANDOFF || mode == DeliveryMode.LOCAL_EXPORT) {
        val handoff = mode == DeliveryMode.OFFICIAL_HANDOFF
        return makeReport(
            destination, now, snapshot, PreflightStatus.REQUIRES_USER_ACTION,
            if (handoff) PreflightDecision.HANDOFF else PreflightDecision.EXPORT,
            checks, listOf("user_action_required"), mode,
            if (handoff) "Ask the user to continue through the official provider workflow."
            else "Ask the user to confirm creation of the local export.",
        )
    }

    return makeReport(
        destination, now, snapshot, PreflightStatus.READY, PreflightDecision.ALLOW_DIRECT,
        checks, emptyList(), DeliveryMode.DIRECT_FREE,
        "Eligible for dispatch after the job-level PUBLISH ALL confirmation.",
    )
}

fun evaluateDestinations(
    registry: CapabilityRegistry,
    destinations: List<PreflightDestination>,
    context: PreflightContext,
    now: Instant,
): List<PreflightReport> = destinations.map {
    evaluateDestinationPreflight(registry, it, context, now)
}

/** Preflight readiness is not user consent; dispatch requires both explicit confirmations. */
fun assertPublishAllConfirmed(job: PublishingJobConfirmation) {
    require(
        job.confirmation?.action == "publish_all" && job.confirmation.confirmedAt != null &&
            job.rights?.confirmed == true && job.rights.confirmedAt != null,
    ) { "Explicit PUBLISH ALL and rights confirmations are required before dispatch." }
}
