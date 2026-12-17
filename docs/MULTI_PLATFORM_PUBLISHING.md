# CINEBEAT Multi-Platform Publishing

**Status:** PLANNED · **Implementation:** NOT_STARTED · **Last reviewed:** 2026-12-17

## Product requirement

**Decision:** APPROVED by the product owner on 2026-12-17. CINEBEAT will provide one central CINEBEAT account for connecting and managing multiple authorized destination accounts. The approved scope includes both Spotify delivery families: (1) audio distribution through an authorized distributor/label partner or a release-package handoff, and (2) official Spotify music-video delivery through an authorized distributor or an eligible Spotify for Artists workflow/handoff. Both Spotify paths are mandatory product capabilities, but they remain distinct workflows with separate eligibility, metadata, rights, scheduling, and completion semantics. The one-action experience is one explicit PUBLISH ALL confirmation after destination-specific preflight; it does not promise simultaneous or immediate publication.

After a user finishes editing a song and music video in CINEBEAT, they can select connected destination accounts and publish the appropriate deliverables to YouTube, TikTok, Instagram, Facebook, and Spotify through one explicit confirmation action.

The product should make a single publish action feel simple while keeping platform-specific rules visible. One failed destination must not cancel successful deliveries to other destinations.

## Important distinction: two delivery families

### Social video publishing

The finished video (or a platform-specific cut) can be sent to YouTube, TikTok, Instagram, and Facebook using each provider's approved publishing API and account permissions.

### Music distribution and Spotify video

Spotify is not equivalent to a social video endpoint:
- Audio releases are normally delivered to Spotify by a record label or music distributor. Delivery requires release metadata, artwork, rights/territory information, and distributor-specific validation.
- Spotify for Artists has a limited/beta direct music-video upload flow for eligible artist teams. This is not a general-purpose public API for arbitrary third-party apps. Label/distributor delivery remains the primary route.
- CINEBEAT should integrate with a distributor only through an authorized partner/API agreement. Otherwise it should prepare a complete release package and provide a clear handoff to the selected distributor / Spotify for Artists workflow.

Official references:
- Spotify delivery: https://artists.spotify.com/get-started
- Spotify provider directory: https://artists.spotify.com/providers
- Spotify video upload: https://support.spotify.com/us/artists/article/uploading-videos/
- Spotify music videos: https://support.spotify.com/nl-en/artists/article/music-videos/

## Provider capability matrix

| Destination | Deliverable | Integration route | Constraints / status |
|---|---|---|---|
| YouTube | Full video / music video | YouTube Data API `videos.insert` | OAuth; upload quota; API project and channel authorization |
| TikTok | Video / photo | Content Posting API Direct Post or draft upload | `video.publish` or `video.upload`; creator preflight; app audit needed for public Direct Post |
| Instagram | Reels / eligible media | Instagram Platform Content Publishing | Professional accounts and approved permissions; account/media requirements |
| Facebook | Page video / Reels | Meta Graph API Page video/Reels endpoints | Page access token and Page publishing permissions |
| Spotify audio | Single / EP / album | Authorized distributor / label delivery | No generic public consumer audio-upload API assumed |
| Spotify video | Official music video / eligible performance | Distributor/label delivery or Spotify for Artists eligible direct-upload workflow | Direct upload availability is limited/beta and artist-team eligibility applies |

Official references:
- YouTube upload method: https://developers.google.com/youtube/data/reference/rest/v3/videos/insert
- YouTube upload guide: https://developers.google.com/youtube/data/guides/uploading_a_video
- TikTok Content Posting API: https://developers.tiktok.com/docs/en/content-posting-api-overview
- TikTok Direct Post: https://developers.tiktok.com/docs/en/content-posting-api-reference-direct-post
- TikTok sharing guidelines: https://developers.tiktok.com/docs/en/content-sharing-guidelines
- Instagram content publishing: https://developers.facebook.com/docs/instagram-platform/content-publishing
- Meta Page video: https://developers.facebook.com/docs/graph-api/reference/page/videos/
- Meta Page Reels: https://developers.facebook.com/docs/graph-api/reference/page/video_reels/

## User flow

1. Connect each account using the provider's official OAuth/login flow. Never ask for or store platform passwords.
2. Select one or more connected destination accounts.
3. Select delivery intent: social music video, short-form cut, audio release, or Spotify music video.
4. Generate or select platform-specific variants without altering the master project/render.
5. Review per-platform title, caption, hashtags, thumbnail, privacy, schedule, audio and metadata.
6. Run preflight for account permissions, provider eligibility, file dimensions/duration/codec/size, rights confirmation, quota, and required metadata.
7. Show all blockers before publishing.
8. User presses one explicit **PUBLISH ALL** confirmation.
9. Submit independent destination jobs and track provider processing until each destination confirms success/failure.
10. Present provider URLs, failure reasons, and safe retry actions.

Spotify audio distribution may require a separate distributor release submission and release scheduling; do not represent it as instantly live on Spotify after the one-click action.

## Proposed architecture

- `PublishingCoordinator`: validates the user intent and fans out a job per destination.
- `PublishingJob`: immutable request snapshot with project/render identity, account reference, delivery intent, metadata, schedule, and idempotency key.
- `PlatformAdapter`: provider-specific OAuth scopes, preflight, upload/init, status polling/webhook, and error mapping.
- `MediaVariantPlanner`: produces platform-specific exports from the immutable master.
- `AccountConnectionStore`: stores provider account IDs and encrypted token references, not raw credentials in project JSON.
- `PublishingJobStore`: durable job state and provider request IDs.
- Optional backend: handles secret-bearing provider operations, secure token refresh, media staging, webhooks, durable queues, and audit logs. Core editor must remain offline-first and usable without it.

### Per-destination state model

`draft → preflight → queued → uploading → processing → published`

Terminal/exception states:
- `preflight_failed`
- `failed_retryable`
- `failed_permanent`
- `requires_user_action`
- `cancelled`

Persist each destination independently. A published destination must not be re-submitted because a different destination failed. Use idempotency keys and provider-specific duplicate prevention.

## Security, rights, and reliability requirements

- Least-privilege OAuth scopes and explicit consent.
- Secure token storage, encryption at rest, refresh/revocation, and disconnect behavior.
- No client secrets in Android APK or Desktop JavaScript bundle.
- No publishing without an explicit final user confirmation.
- Validate account ownership and destination permissions.
- Confirm the user has distribution rights for master audio, samples, cover art, footage, performers, and likeness.
- Respect platform music licensing, regional restrictions, branded-content policies, privacy options, rate limits, app audits, and upload quotas.
- Never bypass TikTok's watermark/content rules or any platform's review process.
- Retry transient network/server errors with bounded exponential backoff; do not retry policy/permission/rights errors automatically.
- Never show success before provider status confirms publication.

## Delivery milestones

1. Provider capability and legal/partner feasibility review.
2. Versioned publishing job/result contract and mocked adapters.
3. Secure account linking and credential lifecycle.
4. Media variant planner and preflight validation.
5. YouTube adapter.
6. TikTok adapter and required audit.
7. Instagram professional-account adapter.
8. Facebook Page video/Reels adapter.
9. Spotify distributor partnership or release-package handoff; separately investigate Spotify for Artists video eligibility.
10. End-to-end, retry, partial-success, token-security, and account-disconnect tests.

## Acceptance criteria

- One explicit action can submit to all selected and authorized social destinations.
- Each destination receives a compatible media variant and metadata envelope.
- Each destination's status and provider URL are tracked independently.
- Partial success is preserved; retrying a failed target never duplicates successful targets.
- Expired/revoked permissions produce an actionable reconnect state.
- Unsupported accounts, missing rights, provider audits, and format mismatches are blocked before submission.
- Spotify audio and Spotify video use distinct, truthful workflows; neither is falsely represented as a generic direct upload.
- Android and Desktop share the same provider-neutral job/result contract.
- All credentials and media staging follow documented security and retention policies.

## Publishing Contract v1 — normative initial contract

**Contract status:** schemas, deterministic fixtures, and semantic tests are introduced; runtime orchestration and provider adapters remain NOT_IMPLEMENTED. This contract is separate from and does not modify CINEBEAT Project Format v1.

Canonical artifacts:
- `core/publishing-contract/v1/publishing-job-v1.schema.json`
- `core/publishing-contract/v1/publishing-result-v1.schema.json`
- `core/publishing-contract/v1/examples/valid-publish-job-v1.json`
- `core/publishing-contract/v1/examples/result-youtube-published-v1.json`
- `core/publishing-contract/v1/examples/result-spotify-audio-exported-v1.json`

### Job invariants

- `contractVersion: 1` versions publishing independently of `projectSchemaVersion: 1`.
- A job is an immutable request snapshot referencing a project by ID and schema version; it does not embed or mutate the project document.
- A job requires explicit `publish_all` confirmation and affirmative rights confirmation timestamps.
- Each destination has a unique `destinationId` and a distinct idempotency key. Retries target only the failed destination; successful destinations are not resubmitted.
- Social platforms use `social_video`; Spotify uses `spotify_audio_release` or `spotify_music_video`.
- Media references contain opaque local `assetId`, MIME type, byte size, and SHA-256 digest. They do not expose filesystem paths or embed media bytes.
- Every destination carries a verified free-only cost-policy snapshot: no mandatory user cost and disclosure of provider prerequisites. Direct delivery also requires an authorized opaque account reference.
- Account references are opaque CINEBEAT references. Tokens, passwords, API keys, client secrets, and authorization headers are forbidden from contract documents.
- Job delivery modes are `direct_free`, `official_handoff`, or `local_export`. A destination without a verified compliant route is not submitted as an executable job; it is represented as `unsupported` in capability/result state.

### Destination result semantics

A result is per destination, never a single all-or-nothing job status. It carries the contract version, job/destination IDs, platform and delivery family, delivery mode, attempt count, timestamp, and optional provider/handoff/export references or structured error.

- `published` is reserved for provider-confirmed direct delivery.
- `handed_off` means the user was transferred to an official provider workflow; it does not mean publication.
- `exported` means CINEBEAT produced a local deliverable; it does not mean distribution.
- `unsupported` means no verified compliant route is available under the free-only constraint.
- Retryable and permanent failures are distinct. Only explicitly retryable transient failures may be retried automatically.

### Compatibility and validation

This is an additive contract family. Do not add publishing fields to Project Format v1. Any incompatible publishing change requires a new contract version and compatibility/migration notes; unknown fields are rejected by the v1 schemas. Social video requires a video asset; Spotify audio release requires audio plus cover artwork; Spotify music video requires video. The JSON Schemas use Draft 2020-12. Run semantic fixture tests with `python3 -m unittest discover -s tests -p '*_test.py' -v`; consumers must also use a Draft 2020-12 JSON Schema validator.

**Validation status at introduction:** Publishing Contract v1 semantic tests are integrated into GitHub Actions and CircleCI; the latest verified GitHub Actions run is documented in the engineering session record. These artifacts do not imply a working queue, OAuth flow, backend, or provider adapter.

## Current implementation state

No publishing backend, OAuth connection, provider adapter, distributor integration, or media variant pipeline has been implemented. Desktop has a read-only publishing readiness panel only; it is not a publishing action and does not connect accounts or upload media. Android publishing UI remains unimplemented. The remaining workflows in this document are planned requirements, not delivered features.


## Non-negotiable cost and connectivity policy — approved 2026-12-17

**Product constraint: FREE-ONLY, NO MANDATORY PAID SERVICES.** CINEBEAT must not require a paid subscription, paid API plan/key, paid cloud runtime, paid storage, paid transcoding, paid distributor account, or recurring third-party service in order to use its core features. Users must not be asked to supply API keys or platform passwords. Ordinary Wi-Fi or mobile-data connectivity is the only required network access for online workflows; the user's own ISP/mobile-data charges remain outside CINEBEAT's control.

Core project editing, audio analysis where supported, timeline operations, rendering, local storage, and export must run on the user's device using free/open-source dependencies with reviewed licenses. Cloud compute, cloud rendering, cloud media storage, and paid hosted backends are not mandatory architecture dependencies. Any optional external integration must disclose costs before the user leaves CINEBEAT; a paid path must never be the only route to a core deliverable.

**Provider API limitation:** official automated publishing may require a registered developer application, app credentials, OAuth authorization, provider review/audit, eligible account types, or partner approval. These requirements are not equivalent to a paid subscription, but they are still external prerequisites. CINEBEAT must not bypass them. If a provider requires a credential, paid plan, contract, or partner arrangement that CINEBEAT cannot provide without charging the user, that destination must use an officially supported free handoff/share/export flow where available, or be clearly marked unavailable for automation. Never claim universal automatic publishing until each provider's free and official path has been verified.

**Spotify boundary:** Spotify audio delivery through a distributor can carry fees or revenue-share terms. CINEBEAT must not require a paid distributor. The no-cost baseline is to prepare a standards-compliant release package locally and let the user choose a genuinely free, eligible distribution route if one exists; otherwise clearly state that direct Spotify audio delivery is unavailable under the free-only rule. Spotify music-video upload is available only through official eligibility/partner paths; use a no-cost official handoff where available, otherwise mark direct upload unavailable. Do not silently substitute a paid distributor.

**No deceptive workarounds:** no unofficial/private APIs, scraping, browser automation that violates provider terms, credential harvesting, shared platform passwords, or hidden fees. Preserve local master files and provide downloadable/exportable deliverables even when a provider cannot accept direct publishing.

### Free-only acceptance gates

- No mandatory user-paid subscription, API key, cloud service, storage, transcoding, or distributor.
- No user-provided platform password or API secret.
- Core editing and rendering work offline after installation; internet is needed only for optional online/provider actions and downloads explicitly chosen by the user.
- Provider integrations use documented, authorized mechanisms only.
- Every destination reports whether it supports official free direct publishing, free handoff, or is unavailable under current constraints.
- Any cost, account eligibility, developer approval, and regional restriction is disclosed before the user starts that destination workflow.
- If a destination cannot meet the free-only constraint, CINEBEAT must not imply that PUBLISH ALL can automatically publish there.


## Provider Capability Registry and Preflight Contract v1

**Status:** versioned schemas, baseline registry fixture, unverified-route preflight fixture, and semantic tests are committed as contract definitions only. No runtime registry service, account connector, or provider adapter is implemented.

Canonical artifacts:
- `core/publishing-contract/v1/provider-capability-registry-v1.schema.json`
- `core/publishing-contract/v1/provider-capability-registry-v1.json`
- `core/publishing-contract/v1/publishing-preflight-v1.schema.json`
- `core/publishing-contract/v1/examples/preflight-spotify-audio-unverified-v1.json`

### Registry rules

- Registry entries are keyed by platform and delivery type. Social video is a separate capability for YouTube, TikTok, Instagram, and Facebook; Spotify audio release and Spotify music video are separate entries.
- Capability implementation states are `not_implemented`, `experimental`, `implemented_unverified`, and `verified`. Only `verified` can be used to enable a delivery action.
- A verified entry requires an explicitly no-mandatory-user-cost route, a delivery mode, and dated official-provider-documentation evidence. Paid-required and unknown-cost routes cannot be marked verified.
- Registry entries must never require user-provided platform passwords, API keys, or other user secrets. Provider-owned OAuth consent and app-registration prerequisites must be disclosed separately.
- A missing, stale, unverified, or not-implemented entry fails closed; it is never inferred to be free or supported.

### Preflight decision rules

- `ready` + `allow_direct` is valid only for a verified, no-mandatory-user-cost `direct_free` capability with all checks passing and no unresolved reasons.
- `requires_user_action` is used for a verified free official handoff or local export; it never means published.
- `blocked` and `unverified` must use decision `deny`. Paid-required, unknown-cost, missing evidence, unsupported account eligibility, or unimplemented adapters cannot pass preflight.
- Every report is scoped to one destination. A failed destination does not erase another destination's successful result.

The initial registry intentionally marks all six delivery families `not_implemented` with unknown provider cost and no evidence. This is an honest baseline, not a provider capability assessment. The Spotify fixture is denied because neither a Spotify adapter nor a free official audio route has been implemented and verified. The schemas use JSON Schema Draft 2020-12; semantic tests run through the existing Python standard-library test command.


## Desktop runtime preflight evaluator — implementation increment

**Status:** source and deterministic Node.js tests added; CI verification pending. This is a Desktop-only evaluator, not a publishing adapter or a complete Android/Desktop runtime.

Canonical implementation:
- `desktop/src/publishing/preflight.js`
- `desktop/src/publishing/preflight.d.ts`
- `tests/publishing_preflight_engine_test.mjs`

The evaluator matches exactly one registry entry per platform/delivery type and fails closed for missing or duplicate entries, unverified implementation, unknown/paid cost, missing or stale official HTTPS evidence, unsupported delivery mode, invalid media, missing rights confirmation, or incomplete metadata. The maximum evidence age is supplied by the caller; there is no hidden freshness default.

Direct delivery additionally requires an authorized destination account, satisfied provider eligibility, and network connectivity. A verified official handoff or local export returns `requires_user_action`, never `published`. Each destination is evaluated independently. A separate `assertPublishAllConfirmed` dispatch guard requires explicit job-level `publish_all` and rights confirmation; preflight readiness alone is not consent.

The module performs no provider API call, OAuth flow, upload, background work, or credential handling. It adds no runtime dependency. Run deterministic tests with `cd desktop && npm test`; Desktop typecheck/build remains `cd desktop && npm run build`. Android parity, live account/eligibility context, queue, OAuth, and provider adapters remain NOT_IMPLEMENTED. A read-only Desktop panel now consumes this evaluator and the canonical registry; it does not dispatch jobs.


## Android preflight evaluator — parity increment

Android now has a typed, provider-neutral evaluator at `android/app/src/main/java/com/cinebeat/android/publishing/PublishingPreflight.kt` and JUnit coverage at `android/app/src/test/java/com/cinebeat/android/publishing/PublishingPreflightTest.kt`.

The tests cover all six currently registered delivery families as fail-closed, missing/duplicate capabilities, unknown/paid cost, stale/future/non-HTTPS/non-official evidence, forbidden user secrets, all delivery media requirements, rights and metadata, direct-delivery prerequisites, independent destination outcomes, official handoff/local export semantics, and explicit PUBLISH ALL confirmation.

The Android evaluator is typed and dependency-free. The strict `CapabilityRegistryJson` loader packages and decodes the canonical registry asset; shared golden fixtures verify Kotlin/TypeScript evaluator parity. Android Compose UI, live account authorization, and a dispatch queue remain unimplemented. No provider adapter or upload is implemented.


## Canonical registry runtime loading and golden parity

The canonical provider capability source remains `core/publishing-contract/v1/provider-capability-registry-v1.json`:
- Desktop loads the checked-in JSON directly.
- Android packages the same contract directory as app assets and uses `CapabilityRegistryJson` to strictly decode the registry without Android framework dependencies.
- Android's parser uses Gson 2.15.0 (Apache-2.0), a free/open-source local dependency. No hosted or paid service is involved.

Shared cross-platform vectors live in `tests/fixtures/preflight-golden-v1.json`. Desktop Node tests and Android JUnit tests evaluate the same vectors and compare report status, decision, reasons, capability snapshot, resolved mode, and ordered check IDs/statuses. The suite covers all six current registry entries as `unverified/deny`, plus synthetic-only verified direct, blocked-rights, handoff, local-export, and missing-cover-art cases. Synthetic test URLs are not evidence of real provider support.

Commands:
- Desktop: `cd desktop && npm test`
- Android: `gradle -p android :app:testDebugUnitTest`
- Lab inventory: `python3 tests/labs/validate_manifest.py`

GitHub Actions run [#59](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50046899589) completed SUCCESS on commit `e8ad01afe5e95a9dec2341bdc28d6e177edad494` before this parity increment. All five GitHub jobs and all five CircleCI status checks passed for that commit. The new parity changes require a new CI run.

This increment includes a read-only Desktop publishing readiness panel driven by the canonical registry and preflight evaluator. It does not implement Android Compose UI integration, live account/eligibility context, OAuth, a publish queue, or provider adapters. All six current registry routes remain `unverified/deny`; no actual upload is performed or claimed.
