import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import {
  evaluateDestinationPreflight,
  evaluateDestinations,
  assertPublishAllConfirmed,
} from "../desktop/src/publishing/preflight.js";

const NOW = "2026-12-17T12:00:00.000Z";
const registryEntry = (overrides = {}) => ({
  platform: "youtube",
  deliveryType: "social_video",
  implementationStatus: "verified",
  freeCostStatus: "no_mandatory_user_cost",
  deliveryMode: "direct_free",
  requiresUserSecret: false,
  prerequisites: ["internet_connection", "authorized_platform_account", "user_confirmation"],
  evidence: [{
    sourceType: "official_provider_documentation",
    url: "https://developers.example.test/upload",
    checkedAt: "2026-12-17T11:00:00.000Z",
    claim: "Official upload route.",
  }],
  ...overrides,
});
const registry = (entry = registryEntry()) => ({
  registryVersion: 1,
  generatedAt: NOW,
  entries: [entry],
});
const destination = (overrides = {}) => ({
  jobId: "job-1",
  destinationId: "youtube-1",
  platform: "youtube",
  deliveryType: "social_video",
  mediaKinds: ["video"],
  ...overrides,
});
const context = (overrides = {}) => ({
  networkAvailable: true,
  accountAuthorized: true,
  eligibilitySatisfied: true,
  metadataComplete: true,
  rightsConfirmed: true,
  maxEvidenceAgeMs: 24 * 60 * 60 * 1000,
  ...overrides,
});
const evaluate = (entry, target = destination(), ctx = context()) =>
  evaluateDestinationPreflight({ registry: registry(entry), destination: target, context: ctx, now: NOW });

test("verified no-cost direct route returns ready", () => {
  const report = evaluate(registryEntry());
  assert.equal(report.status, "ready");
  assert.equal(report.decision, "allow_direct");
  assert.equal(report.resolvedDeliveryMode, "direct_free");
  assert.deepEqual(report.reasons, []);
});

test("missing registry capability fails closed", () => {
  const report = evaluateDestinationPreflight({
    registry: { registryVersion: 1, generatedAt: NOW, entries: [] },
    destination: destination(),
    context: context(),
    now: NOW,
  });
  assert.equal(report.status, "unverified");
  assert.equal(report.decision, "deny");
  assert.ok(report.reasons.includes("capability_missing"));
});

test("ambiguous duplicate capability fails closed", () => {
  const entry = registryEntry();
  const report = evaluateDestinationPreflight({
    registry: { registryVersion: 1, generatedAt: NOW, entries: [entry, entry] },
    destination: destination(),
    context: context(),
    now: NOW,
  });
  assert.equal(report.status, "unverified");
  assert.ok(report.reasons.includes("capability_ambiguous"));
});

test("unimplemented, unknown-cost, and paid routes are denied", () => {
  for (const entry of [
    registryEntry({ implementationStatus: "not_implemented" }),
    registryEntry({ freeCostStatus: "unknown" }),
    registryEntry({ freeCostStatus: "paid_required" }),
  ]) {
    assert.equal(evaluate(entry).decision, "deny");
  }
});

test("stale, future-dated, non-HTTPS, or non-official evidence is denied", () => {
  const invalidEvidence = [
    { checkedAt: "2026-12-16T00:00:00.000Z" },
    { checkedAt: "2026-12-18T00:00:00.000Z" },
    { url: "http://developers.example.test/upload" },
    { sourceType: "community_blog" },
  ];
  for (const patch of invalidEvidence) {
    const entry = registryEntry({
      evidence: [{ ...registryEntry().evidence[0], ...patch }],
    });
    assert.equal(evaluate(entry).decision, "deny");
  }
});

test("registry entries requiring user secrets are rejected as contract-invalid", () => {
  assert.throws(() => evaluate(registryEntry({ requiresUserSecret: true })), /no-user-secret contract/);
});

test("missing account authorization blocks direct delivery", () => {
  const report = evaluate(registryEntry(), destination(), context({ accountAuthorized: false }));
  assert.equal(report.status, "blocked");
  assert.equal(report.decision, "deny");
});

test("provider eligibility, network, rights, and metadata are hard gates", () => {
  for (const patch of [
    { eligibilitySatisfied: false },
    { networkAvailable: false },
    { rightsConfirmed: false },
    { metadataComplete: false },
  ]) {
    assert.equal(evaluate(registryEntry(), destination(), context(patch)).decision, "deny");
  }
});

test("Spotify audio requires audio and cover art", () => {
  const entry = registryEntry({
    platform: "spotify",
    deliveryType: "spotify_audio_release",
    deliveryMode: "local_export",
  });
  const target = destination({
    platform: "spotify",
    deliveryType: "spotify_audio_release",
    mediaKinds: ["audio"],
  });
  const report = evaluate(entry, target);
  assert.equal(report.status, "blocked");
  assert.ok(report.reasons.includes("media_incompatible"));
});

test("official handoff and local export never claim direct publication", () => {
  const handoff = evaluate(registryEntry({ deliveryMode: "official_handoff" }));
  assert.equal(handoff.status, "requires_user_action");
  assert.equal(handoff.decision, "handoff");
  const exportReport = evaluate(registryEntry({ deliveryMode: "local_export" }));
  assert.equal(exportReport.status, "requires_user_action");
  assert.equal(exportReport.decision, "export");
});

test("destination results remain independent", () => {
  const results = evaluateDestinations({
    registry: {
      registryVersion: 1,
      generatedAt: NOW,
      entries: [
        registryEntry(),
        registryEntry({
          platform: "tiktok",
          deliveryType: "social_video",
          implementationStatus: "not_implemented",
        }),
      ],
    },
    destinations: [
      destination(),
      destination({ destinationId: "tiktok-1", platform: "tiktok" }),
    ],
    context: context(),
    now: NOW,
  });
  assert.deepEqual(results.map((item) => item.status), ["ready", "unverified"]);
});

test("preflight readiness alone does not authorize dispatch", () => {
  assert.throws(() => assertPublishAllConfirmed({}), /PUBLISH ALL/);
  assert.throws(() => assertPublishAllConfirmed({
    confirmation: { action: "publish_all", confirmedAt: NOW },
    rights: { confirmed: false, confirmedAt: NOW },
  }), /PUBLISH ALL/);
  assert.equal(assertPublishAllConfirmed({
    confirmation: { action: "publish_all", confirmedAt: NOW },
    rights: { confirmed: true, confirmedAt: NOW },
  }), true);
});

test("invalid evaluation policy inputs are rejected", () => {
  assert.throws(() => evaluateDestinationPreflight({
    registry: registry(),
    destination: destination(),
    context: context({ maxEvidenceAgeMs: 0 }),
    now: NOW,
  }), /maxEvidenceAgeMs/);
});

const checkedInRegistry = JSON.parse(readFileSync(
  new URL("../core/publishing-contract/v1/provider-capability-registry-v1.json", import.meta.url),
  "utf8",
));

test("checked-in provider registry keeps all six delivery routes fail-closed", () => {
  assert.equal(checkedInRegistry.entries.length, 6);
  for (const entry of checkedInRegistry.entries) {
    const mediaKinds = entry.deliveryType === "spotify_audio_release"
      ? ["audio", "cover_art"]
      : ["video"];
    const report = evaluateDestinationPreflight({
      registry: checkedInRegistry,
      destination: destination({
        destinationId: `${entry.platform}-${entry.deliveryType}`,
        platform: entry.platform,
        deliveryType: entry.deliveryType,
        mediaKinds,
      }),
      context: context(),
      now: NOW,
    });
    assert.equal(report.status, "unverified", `${entry.platform}/${entry.deliveryType}`);
    assert.equal(report.decision, "deny", `${entry.platform}/${entry.deliveryType}`);
  }
});
