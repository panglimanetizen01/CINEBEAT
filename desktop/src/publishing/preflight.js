/**
 * Provider-neutral, deterministic publishing preflight evaluator.
 * This module makes eligibility decisions only; it never uploads or opens provider sessions.
 */

/**
 * @typedef {"youtube"|"tiktok"|"instagram"|"facebook"|"spotify"} Platform
 * @typedef {"social_video"|"spotify_audio_release"|"spotify_music_video"} DeliveryType
 * @typedef {"direct_free"|"official_handoff"|"local_export"} DeliveryMode
 */

const MEDIA_REQUIREMENTS = Object.freeze({
  social_video: ["video"],
  spotify_audio_release: ["audio", "cover_art"],
  spotify_music_video: ["video"],
});

const IMPLEMENTATION_STATUSES = new Set([
  "not_implemented",
  "experimental",
  "implemented_unverified",
  "verified",
]);

const FREE_COST_STATUSES = new Set([
  "no_mandatory_user_cost",
  "paid_required",
  "unknown",
]);

const DELIVERY_MODES = new Set([
  "direct_free",
  "official_handoff",
  "local_export",
]);

function isRecord(value) {
  return value !== null && typeof value === "object" && !Array.isArray(value);
}

function isValidDate(value) {
  return typeof value === "string" && /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(?:\.\d+)?(?:Z|[+-]\d{2}:\d{2})$/.test(value) && Number.isFinite(Date.parse(value));
}

function addCheck(checks, checkId, passed, message) {
  checks.push({
    checkId,
    status: passed ? "pass" : "fail",
    message,
  });
  return passed;
}

function makeReport(destination, checkedAt, capabilitySnapshot, status, decision, checks, reasons, resolvedDeliveryMode, nextAction) {
  const report = {
    contractVersion: 1,
    jobId: destination.jobId,
    destinationId: destination.destinationId,
    platform: destination.platform,
    deliveryType: destination.deliveryType,
    checkedAt,
    status,
    decision,
    capabilitySnapshot,
    checks,
    reasons,
  };

  if (resolvedDeliveryMode) report.resolvedDeliveryMode = resolvedDeliveryMode;
  if (nextAction) report.nextAction = nextAction;
  return report;
}

/**
 * @param {{
 *   registry: {registryVersion:number, generatedAt:string, entries:Array<object>},
 *   destination: {jobId:string, destinationId:string, platform:Platform, deliveryType:DeliveryType, mediaKinds:string[]},
 *   context: {networkAvailable:boolean, accountAuthorized:boolean, eligibilitySatisfied:boolean, metadataComplete:boolean, rightsConfirmed:boolean, maxEvidenceAgeMs:number},
 *   now?: string
 * }} input
 */
export function evaluateDestinationPreflight(input) {
  if (!isRecord(input) || !isRecord(input.registry) || !isRecord(input.destination) || !isRecord(input.context)) {
    throw new TypeError("registry, destination, and context objects are required");
  }

  const { registry, destination, context } = input;
  const checkedAt = input.now ?? new Date().toISOString();
  if (!isValidDate(checkedAt)) throw new TypeError("now must be a valid ISO-8601 date-time");
  if (registry.registryVersion !== 1 || !isValidDate(registry.generatedAt) || !Array.isArray(registry.entries)) {
    throw new TypeError("unsupported or malformed capability registry");
  }
  if (!Number.isFinite(context.maxEvidenceAgeMs) || context.maxEvidenceAgeMs <= 0) {
    throw new TypeError("maxEvidenceAgeMs must be a positive finite number");
  }
  if (typeof destination.jobId !== "string" || !destination.jobId || typeof destination.destinationId !== "string" || !destination.destinationId) {
    throw new TypeError("jobId and destinationId are required");
  }
  if (!Array.isArray(destination.mediaKinds)) {
    throw new TypeError("destination.mediaKinds must be an array");
  }

  const checks = [];
  const reasons = [];
  const matching = registry.entries.filter((entry) =>
    entry && entry.platform === destination.platform && entry.deliveryType === destination.deliveryType
  );

  const fallbackSnapshot = {
    implementationStatus: "not_implemented",
    freeCostStatus: "unknown",
    requiresUserSecret: false,
  };

  if (matching.length !== 1) {
    addCheck(checks, "capability_entry", false, "Exactly one matching provider capability must exist.");
    reasons.push(matching.length === 0 ? "capability_missing" : "capability_ambiguous");
    return makeReport(destination, checkedAt, fallbackSnapshot, "unverified", "deny", checks, reasons, undefined, "Add one unambiguous capability registry entry.");
  }

  const capability = matching[0];
  if (capability.requiresUserSecret !== false) {
    throw new TypeError("registry capability violates the no-user-secret contract");
  }
  const implementationStatus = IMPLEMENTATION_STATUSES.has(capability.implementationStatus)
    ? capability.implementationStatus
    : "not_implemented";
  const freeCostStatus = FREE_COST_STATUSES.has(capability.freeCostStatus)
    ? capability.freeCostStatus
    : "unknown";
  const requiresUserSecret = false;

  const snapshot = { implementationStatus, freeCostStatus, requiresUserSecret };
  const verified = implementationStatus === "verified";
  const free = freeCostStatus === "no_mandatory_user_cost";
  const mode = capability.deliveryMode;
  const validMode = DELIVERY_MODES.has(mode);
  const evidence = Array.isArray(capability.evidence) ? capability.evidence : [];
  const nowMs = Date.parse(checkedAt);
  const evidenceFresh = evidence.length > 0 && evidence.every((item) => {
    if (!item || item.sourceType !== "official_provider_documentation" ||
        typeof item.url !== "string" || !isValidDate(item.checkedAt)) return false;
    let evidenceUrl;
    try {
      evidenceUrl = new URL(item.url);
    } catch {
      return false;
    }
    if (evidenceUrl.protocol !== "https:" || !evidenceUrl.hostname ||
        evidenceUrl.username || evidenceUrl.password) return false;
    const age = nowMs - Date.parse(item.checkedAt);
    return age >= 0 && age <= context.maxEvidenceAgeMs;
  });

  addCheck(checks, "capability_verified", verified, verified
    ? "Provider capability implementation is verified."
    : "Provider capability is not verified.");
  addCheck(checks, "free_cost_policy", free, free
    ? "No mandatory user cost is recorded."
    : "Free-only cost status is not verified.");
  addCheck(checks, "official_evidence", evidenceFresh, evidenceFresh
    ? "Current official HTTPS provider evidence is present."
    : "Official provider evidence is missing, invalid, future-dated, or stale.");
  addCheck(checks, "user_secret_policy", !requiresUserSecret, requiresUserSecret
    ? "This route requires a prohibited user-supplied secret."
    : "No user-supplied secret is required.");
  addCheck(checks, "delivery_mode", validMode, validMode
    ? "A supported delivery mode is declared."
    : "A supported delivery mode is not declared.");

  if (!verified) reasons.push("capability_not_verified");
  if (!free) reasons.push("free_cost_not_verified");
  if (!evidenceFresh) reasons.push("official_evidence_not_current");
  if (requiresUserSecret) reasons.push("user_secret_forbidden");
  if (!validMode) reasons.push("delivery_mode_missing");

  const requiredMedia = MEDIA_REQUIREMENTS[destination.deliveryType];
  const mediaValid = Array.isArray(requiredMedia) &&
    requiredMedia.every((kind) => destination.mediaKinds.includes(kind));
  addCheck(checks, "media_compatibility", mediaValid, mediaValid
    ? "Required media types are present."
    : "Required media types are missing or the delivery type is unsupported.");
  if (!mediaValid) reasons.push("media_incompatible");

  const rightsConfirmed = context.rightsConfirmed === true;
  addCheck(checks, "rights_confirmation", rightsConfirmed, rightsConfirmed
    ? "Distribution rights are confirmed."
    : "Rights confirmation is required.");
  if (!rightsConfirmed) reasons.push("rights_not_confirmed");

  const metadataComplete = context.metadataComplete === true;
  addCheck(checks, "metadata_complete", metadataComplete, metadataComplete
    ? "Required destination metadata is complete."
    : "Destination metadata is incomplete.");
  if (!metadataComplete) reasons.push("metadata_incomplete");

  if (mode === "direct_free") {
    const accountAuthorized = context.accountAuthorized === true;
    const eligibilitySatisfied = context.eligibilitySatisfied === true;
    const networkAvailable = context.networkAvailable === true;

    addCheck(checks, "account_authorized", accountAuthorized, accountAuthorized
      ? "Destination account is authorized."
      : "An authorized destination account is required.");
    addCheck(checks, "provider_eligibility", eligibilitySatisfied, eligibilitySatisfied
      ? "Provider eligibility requirements are satisfied."
      : "Provider eligibility requirements are not satisfied.");
    addCheck(checks, "network_available", networkAvailable, networkAvailable
      ? "Network connectivity is available."
      : "Network connectivity is required for direct delivery.");

    if (!accountAuthorized) reasons.push("account_not_authorized");
    if (!eligibilitySatisfied) reasons.push("provider_eligibility_not_satisfied");
    if (!networkAvailable) reasons.push("network_unavailable");
  } else if (mode === "official_handoff") {
    const networkAvailable = context.networkAvailable === true;
    addCheck(checks, "network_available", networkAvailable, networkAvailable
      ? "Network connectivity is available for the official handoff."
      : "Network connectivity is required for the official handoff.");
    if (!networkAvailable) reasons.push("network_unavailable");
  }

  const capabilityReady = verified && free && evidenceFresh && !requiresUserSecret && validMode;
  const baseChecksPassed = mediaValid && rightsConfirmed && metadataComplete;
  const allChecksPassed = checks.every((check) => check.status === "pass");

  if (!capabilityReady) {
    return makeReport(destination, checkedAt, snapshot, "unverified", "deny", checks, reasons, undefined,
      "Verify the provider route, official evidence, and no-cost requirements before enabling it.");
  }

  if (!baseChecksPassed || !allChecksPassed) {
    return makeReport(destination, checkedAt, snapshot, "blocked", "deny", checks, reasons, undefined,
      "Resolve every failed preflight check and run preflight again.");
  }

  if (mode === "official_handoff" || mode === "local_export") {
    return makeReport(destination, checkedAt, snapshot, "requires_user_action",
      mode === "official_handoff" ? "handoff" : "export",
      checks,
      ["user_action_required"],
      mode,
      mode === "official_handoff"
        ? "Ask the user to continue through the official provider workflow."
        : "Ask the user to confirm creation of the local export.");
  }

  if (mode !== "direct_free") {
    return makeReport(destination, checkedAt, snapshot, "unverified", "deny", checks,
      ["delivery_mode_unsupported"], undefined, "Use a verified supported delivery mode.");
  }

  return makeReport(destination, checkedAt, snapshot, "ready", "allow_direct", checks, [], "direct_free",
    "Eligible for dispatch after the job-level PUBLISH ALL confirmation.");
}

/**
 * Evaluate each destination independently; one failure never changes another result.
 */
export function evaluateDestinations(input) {
  if (!isRecord(input) || !Array.isArray(input.destinations)) {
    throw new TypeError("destinations must be an array");
  }
  return input.destinations.map((destination) =>
    evaluateDestinationPreflight({ ...input, destination })
  );
}

/**
 * Dispatch boundary: preflight readiness is not user consent to publish.
 */
export function assertPublishAllConfirmed(job) {
  if (!isRecord(job) || !isRecord(job.confirmation) ||
      job.confirmation.action !== "publish_all" ||
      !isValidDate(job.confirmation.confirmedAt) ||
      !isRecord(job.rights) || job.rights.confirmed !== true ||
      !isValidDate(job.rights.confirmedAt)) {
    throw new Error("Explicit PUBLISH ALL and rights confirmations are required before dispatch.");
  }
  return true;
}
