export type Platform = "youtube" | "tiktok" | "instagram" | "facebook" | "spotify";
export type DeliveryType = "social_video" | "spotify_audio_release" | "spotify_music_video";
export type DeliveryMode = "direct_free" | "official_handoff" | "local_export";

export interface PreflightDestination {
  jobId: string;
  destinationId: string;
  platform: Platform;
  deliveryType: DeliveryType;
  mediaKinds: string[];
}

export interface PreflightContext {
  networkAvailable: boolean;
  accountAuthorized: boolean;
  eligibilitySatisfied: boolean;
  metadataComplete: boolean;
  rightsConfirmed: boolean;
  maxEvidenceAgeMs: number;
}

export interface PreflightCheck {
  checkId: string;
  status: "pass" | "warning" | "fail" | "not_run";
  message: string;
}

export interface PreflightReport {
  contractVersion: 1;
  jobId: string;
  destinationId: string;
  platform: Platform;
  deliveryType: DeliveryType;
  checkedAt: string;
  status: "ready" | "requires_user_action" | "blocked" | "unverified";
  decision: "allow_direct" | "handoff" | "export" | "deny";
  resolvedDeliveryMode?: DeliveryMode;
  capabilitySnapshot: {
    implementationStatus: "not_implemented" | "experimental" | "implemented_unverified" | "verified";
    freeCostStatus: "no_mandatory_user_cost" | "paid_required" | "unknown";
    requiresUserSecret: boolean;
  };
  checks: PreflightCheck[];
  reasons: string[];
  nextAction?: string;
}

export function evaluateDestinationPreflight(input: {
  registry: { registryVersion: number; generatedAt: string; entries: Array<Record<string, unknown>> };
  destination: PreflightDestination;
  context: PreflightContext;
  now?: string;
}): PreflightReport;

export function evaluateDestinations(input: {
  registry: { registryVersion: number; generatedAt: string; entries: Array<Record<string, unknown>> };
  destinations: PreflightDestination[];
  context: PreflightContext;
  now?: string;
}): PreflightReport[];

export function assertPublishAllConfirmed(job: unknown): true;
