# CINEBEAT Architecture

**Status:** initial implementation baseline; all integration boundaries remain subject to build and runtime validation.

## 1. Product boundaries

CINEBEAT is an offline-first editor, not a cloud video-generation service. Android is the primary editing/rendering target. Desktop is a companion for project review and editing where browser capabilities permit. Both clients exchange a versioned project document and user-managed media assets.

No backend is required for core editing, analysis, persistence, or export.

## 2. Repository boundaries

- android/: Kotlin + Jetpack Compose application.
- desktop/: React + TypeScript + Vite PWA.
- core/project-format/: versioned project schema and compatibility rules.
- audio-engine/native/: platform-independent C++ DSP primitives.
- lyrics-engine/: local Whisper.cpp adapter and manual lyrics workflow.
- template-engine/: versioned visual presets and storyboard planning.
- transition-engine/: transition/effect timing and validation.
- rendering-engine/: FFmpeg integration boundary and render orchestration.
- labs/: twelve repeatable verification labs.

## 3. Android

The Android app is the native application shell. UI must not own media processing or persistence logic.

Planned boundaries:
- Presentation: Compose screens and lifecycle-aware state.
- Application: user-facing use cases and orchestration.
- Domain: project, timeline, audio, lyrics, and render contracts.
- Data: Room persistence and Android document/media access.
- Media: Media3 playback, native DSP JNI adapter, local ASR adapter, and render adapter.

The Android build pins the Compose Compiler Gradle plugin at 2.4.10; `android/settings.gradle.kts` resolves its plugin ID directly to JetBrains' published `org.jetbrains.kotlin:compose-compiler-gradle-plugin` implementation artifact through Gradle's plugin resolution strategy. This avoids relying on a separate plugin marker lookup while retaining the same compiler version. The current app is a Compose shell with an initial project lifecycle panel (create/list/open/select/rename through the `ProjectLifecycle` application boundary and Room) plus a read-only publishing readiness panel backed by the canonical registry and Kotlin preflight evaluator. The panel does not connect accounts, perform OAuth, make network requests, dispatch jobs, or upload media. Room 2.8.5 is integrated through KSP 2.3.15. `CinebeatDatabase` owns the version-2 SQLite database; `ProjectDao` stores project metadata and the canonical Project Format v1 JSON document, while `MediaAssetDao` stores internal media records and project-scoped asset links. `RoomProjectRepository` validates/normalizes documents through `ProjectFormatV1Json` and reconciles asset references in the same Room transaction. Reads fail closed with `CorruptProjectRecordException` and preserve the invalid row for recovery instead of silently deleting it. The exported Room schema is maintained under `android/app/schemas`. Room schema v2 adds media registry and project-scoped asset links through `MIGRATION_1_2`; the old v1 project rows are preserved. The migration instrumentation test and generated schema v2 must pass/appear in exact-commit CI before promotion. No destructive-migration fallback is configured. Media3 remains unintegrated.

### Android project lifecycle and active session

- `ProjectLifecycle` is the application-layer boundary for creating, listing, opening, and renaming Android projects; Compose screens call this boundary rather than owning Room operations.
- `RoomProjectRepository` remains the source of truth for canonical Project Format v1 documents and deterministic project listing.
- `ProjectLifecycle` stores only the active `projectId` in private `SharedPreferences`; the project document and all editor data remain in Room. A stale selection is cleared when its project record no longer exists.
- New projects start as valid empty Project Format v1 documents with a generated stable ID, UTC creation timestamp, zero timeline duration, and no tracks. Names are trimmed and limited to 1–80 characters, matching the canonical document contract.
- Rename preserves project identity and creation timestamp, updates `updatedAt`, and persists through the repository's canonical validation/upsert path.
- No delete control is exposed in this initial UI slice. Deletion remains deferred until a recoverable user-facing deletion/undo policy is defined; the existing repository delete primitive is not surfaced directly to users.

### Android persistence contract

- Table `projects` is keyed by the stable `projectId` from Project Format v1.
- Persisted metadata includes `name`, `schemaVersion`, `createdAtEpochMs`, and `updatedAtEpochMs`; the complete validated JSON document remains the canonical project payload.
- Project document JSON is not a second database schema. The existing `core/project-format/schema/cinebeat-project-v1.schema.json` and Android/Desktop serializers remain authoritative.
- A save validates and canonicalizes the document before the atomic Room upsert. List ordering is deterministic: latest update first, then project ID.
- Invalid imported documents are rejected before database writes. Invalid stored documents surface a typed error and are not automatically discarded.
- Media binaries are not stored in `projects`; app-private files are tracked separately by `media_assets`, with project-scoped references in `project_asset_links`.
- Room schema v2 adds `media_assets` and `project_asset_links` through the explicit non-destructive `MIGRATION_1_2`; v1 project rows and canonical JSON are preserved. The exported v2 schema and migration instrumentation tests must be verified by CI before promotion. Destructive fallback is prohibited.

## 4. Desktop

The Desktop PWA is a React + TypeScript + Vite application. Browser-only APIs must sit behind adapters. IndexedDB is the initial candidate for project metadata; OPFS may be used only after support and failure behavior are verified. Browser rendering must be capability-gated and is not assumed to match Android.

The current shell supports local Project Format v1 persistence, audio import and browser decoder validation, local audio preview, template selection state, a read-only publishing readiness panel, and a basic service-worker cache. The Desktop PWA now has a local project/media lifecycle in `desktop/src/media/desktop-media-store.js`. Project Format v1 documents and project-scoped media Blobs are persisted in IndexedDB. Audio import checks an explicit MIME allowlist, verifies actual file byte count, decodes the complete file with the browser Web Audio decoder, applies a Desktop-specific resource policy (50 MiB encoded input, 10-minute duration, and 40 million decoded channel-samples), and commits the Blob plus updated project document in one IndexedDB read-write transaction. Replaced unreferenced project-scoped assets are removed in that transaction. The UI restores the most recently updated local project after reload, allows switching among saved projects, retrieves the selected project's persisted Blob, creates a temporary object URL for audio preview, and revokes that URL on effect cleanup. Storage quota and decoder failures are surfaced without claiming a successful import. Browser codec support is implementation-dependent; this path does not promise Android codec parity. IndexedDB quota/eviction behavior, cross-browser/device matrix, and physical Android SAF/provider validation remain outside current verification. The encoded and decoded budgets are explicit Desktop safety policy, not a product-wide Android file-size limit. The publishing panel consumes the canonical registry and preflight evaluator; it performs no account connection, OAuth, network request, dispatch, or upload.

## 5. Portable project format

The version 1 JSON Schema is in core/project-format/schema. It describes project identity, optional audio metadata, timeline tracks/clips, and analysis metadata.

The schema is an initial contract, not a complete editor model. Before production use, add explicit migration rules, bounded document size/depth, strict timestamp semantics, asset-reference validation, and cross-platform golden tests.

Media binaries are not embedded in project JSON. Asset references must not assume absolute paths are portable. Imported documents require validation and safe path handling.

## Media import boundary

The accepted Android media lifecycle and Room v2 requirements are recorded in [ADR-0001](ADR-0001-android-media-asset-lifecycle.md). Strategy B is selected: SAF provides user-authorized input, and imported bytes are copied into app-private internal storage. Provider URIs and platform paths never enter Project Format v1 JSON.

The first implementation slice adds `AndroidMediaAssetImporter`, `AppPrivateMediaStore`, and `BoundedMediaCopier`. It accepts an unknown provider-reported size, but requires an explicit positive caller-supplied maximum and enforces that limit against actual bytes read. The store uses random internal filenames, a sibling temporary file, file sync, and an atomic move; failed copies discard their temporary destination.

The Android media path includes decoder validation, Room media registry/project-asset links, startup cleanup recovery, a SAF picker, structured import progress/cancellation, and transactional project/media linking. The validator feeds the selected audio track to the platform decoder through output end-of-stream, requires actual decoded payload, and enforces a five-minute wall-clock deadline. Startup recovery removes abandoned final `.media` files and sibling `.part` files for stale imports while respecting the process-start boundary. Exact-HEAD evidence on `1f12470d6501296fbbeb61c6bb968e5015207d56` (GitHub Actions #50336987972) includes 42/42 JVM and 54/54 API 36 instrumentation tests with zero failures/errors/skips; earlier exact-HEAD tests verified bounded-filesystem ENOSPC and abrupt worker-process-kill recovery. Metadata/MIME declarations remain untrusted. Physical SAF/provider/device validation and broader adversarial cross-format fuzzing plus cleanup/resource-boundary coverage remain open; emulator tests do not substitute for physical-device/provider validation.

## 6. Audio analysis

The first native C++ target contains peak amplitude, RMS amplitude, and zero-crossing rate functions with finite-value handling. It is not an audio decoder or a complete audio-analysis engine.

Next steps:
1. Define PCM format and channel-layout contracts.
2. Add deterministic fixtures with known sample rates and expected outputs.
3. Implement waveform/envelope and channel downmix policies.
4. Implement tempo/BPM and beat candidates with confidence metadata.
5. Add section/dynamics estimators and manual correction.
6. Integrate native DSP into Android only through a tested JNI boundary.

Analysis outputs must include algorithm version, units, and confidence. Estimates must not be presented as ground truth.

## 7. Lyrics and Whisper.cpp

Manual lyric entry and correction are first-class workflows. Local Whisper.cpp inference is optional and must not block editing. Pin an upstream commit before integrating; review model licenses, sizes, checksums, supported ABIs, CPU/RAM use, latency, and thermal behavior. Do not commit model weights. No audio may be uploaded.

## 8. Rendering and FFmpeg

Rendering is separate from the UI and timeline. Convert validated editor state into an immutable render plan. Detect memory, storage, codec, encoder, and resolution support at runtime.

FFmpeg is the intended rendering engine, but no binary is bundled yet. Before shipping it, review exact source revision, configure flags, LGPL/GPL obligations, codec/patent implications, ABI coverage, and redistribution. See docs/THIRD_PARTY_LICENSES.md.

Render pipeline:
- validate project and source references;
- build a deterministic render plan;
- check capabilities and available storage;
- render to a temporary output;
- verify metadata and playable structure;
- atomically publish output;
- report progress/cancellation and clean up on failure.

4K is capability-gated, never a universal promise.

## 9. Persistence and security

- Android: Room/SQLite for project metadata; media access through platform document/media APIs.
- Desktop: IndexedDB for metadata; browser-managed file handles only where supported.
- Treat filenames, metadata, imported JSON, and archives as untrusted.
- Bound file size, decoded dimensions, duration, sample counts, and work queues.
- Avoid full-resolution media loads into memory where streaming is possible.
- Keep secrets, personal media, model weights, and generated renders out of version control.

## 10. Compatibility

Version the project schema and analysis algorithms. Maintain shared fixtures so Android and Desktop can verify parsing and round-trip behavior. Platform-specific render features must be represented as capabilities or documented fallbacks, never silently discarded.

## 11. Multi-platform publishing

Multi-platform publishing is a planned, optional online capability. It must not make offline editing, project persistence, or local rendering depend on a cloud service.

The product goal is a single user action to submit one completed production to several explicitly selected, previously authorized destination accounts. "One click" means one confirmation action after account, destination, metadata, privacy, schedule, rights, and platform-specific preflight have been presented. It does not mean bypassing provider consent, review, eligibility, or approval requirements.

### Boundaries

- Keep the master project and master render immutable. Create platform-specific delivery variants or metadata envelopes from the approved master.
- Introduce a provider-neutral publishing domain contract, with isolated adapters for YouTube, TikTok, Instagram, Facebook, and Spotify delivery paths.
- Use an optional publishing service for durable job orchestration, media staging, webhook reception, and provider credential handling where required. Local editing remains usable without it.
- Store only encrypted, revocable OAuth credentials; never collect platform passwords or place client secrets in Android/Desktop bundles. Apply least-privilege scopes, token rotation, account ownership checks, and audit logging.
- Track each destination independently: queued, preflight_failed, uploading, processing, published, failed, cancelled, or requires_user_action. Persist provider IDs and canonical URLs when available.
- Use idempotency keys per publishing job and destination. Retry only transient failures; do not blindly retry permanent policy, permission, validation, or rights failures.
- A failure at one destination must not roll back successful publications at other destinations.
- Enforce explicit user confirmation before publishing. Respect provider privacy settings, quotas, media requirements, scheduling limits, and app review/audit restrictions.
- Maintain a rights/consent gate for music, samples, artwork, likeness, and video footage. A successful upload is not proof that the user owns distribution rights.

### Provider capability constraints (verified against official documentation 2026-12-17)

- YouTube: the YouTube Data API exposes `videos.insert` for video uploads with OAuth scopes and upload quota constraints.
- TikTok: Content Posting API supports Direct Post and draft upload. Direct Post requires the approved `video.publish` scope, creator-info preflight, explicit consent, and a passed API audit for public visibility; unaudited direct posts are private-only.
- Instagram: publishing is available through Meta's Instagram Platform for eligible professional accounts, with the required login flow, permissions, and media-hosting/upload workflow. Do not promise publishing to arbitrary personal accounts.
- Facebook: video and Reels publishing use Page-scoped Graph API operations and Page access tokens/permissions; this is not a universal personal-profile upload API.
- Spotify audio: Spotify's documented standard delivery path is through a label or music distributor. Do not design against an assumed public API that uploads arbitrary audio directly to Spotify.
- Spotify music video: Spotify for Artists supports direct video upload for eligible artist teams in a limited rollout/beta, while label/distributor delivery remains the primary path. This is a separate workflow from short-form social video publishing and may require a manual handoff unless an authorized partner integration is available.

### Product behavior

The publishing screen must let the user select destination accounts, preview each platform-specific variant, edit per-platform title/caption/hashtags/thumbnail/metadata, choose privacy and schedule where supported, and confirm once. Show a live per-destination status board and actionable error reasons. Never report "published" until the provider confirms completion.

### Validation status

This section defines intended architecture and requirements only. No publishing adapters, OAuth integration, backend, or platform credentials are implemented or verified yet. Status: PLANNED / NOT_IMPLEMENTED.

## 12. Approved product decision — central account and Spotify delivery

**Decision date:** 2026-12-17 · **Status:** APPROVED

CINEBEAT will use one central CINEBEAT account to connect, authorize, select, and manage multiple destination accounts. The approved product scope requires both Spotify delivery paths as first-class but distinct capabilities:

- Spotify audio distribution through an authorized distributor/label partner integration where contractually and technically available; otherwise CINEBEAT prepares a complete release package and hands the user off to the chosen distributor.
- Spotify official music-video delivery through an authorized distributor/label route or an eligible Spotify for Artists direct-upload workflow/handoff. This is not assumed to be a general public third-party upload API.

The one-click promise means one explicit PUBLISH ALL confirmation after account authorization, destination selection, metadata review, rights checks, and platform-specific preflight. It does not guarantee simultaneous processing, immediate Spotify availability, or bypass of provider eligibility and review. The central CINEBEAT identity does not replace OAuth authorization for each destination account.

Implementation remains PLANNED / NOT_IMPLEMENTED until the shared contract, security model, adapters, tests, and CI evidence are delivered.


## 13. Non-negotiable free-only architecture constraint — APPROVED

CINEBEAT must not require paid subscriptions, paid API plans/keys, cloud compute, hosted storage, paid transcoding, paid distributor accounts, or recurring third-party services. Core editing, project persistence, audio processing, rendering, and export are device-local and must use dependencies with compatible free/open-source licenses. The user's own Wi-Fi/mobile-data charges are external connectivity costs and cannot be controlled by the application.

No platform password or user-supplied API key may be required. Official provider APIs can still require CINEBEAT-owned developer registration/app credentials, OAuth, audits, eligible account types, or partner approval. These are provider constraints, not features CINEBEAT can remove. If an official route cannot be operated at zero mandatory user cost and without asking the user for secrets, implement only a documented free share/export/handoff path where available; otherwise label that destination unavailable for direct automation. No unofficial API, scraping, credential sharing, or ToS bypass is permitted.

Spotify audio distribution is not guaranteed free: distributors may charge fees or take revenue share. Under this constraint, CINEBEAT must not mandate a paid distributor. It may create a local release package and provide a verified no-cost route if available; otherwise it must disclose that direct Spotify delivery is unavailable under the free-only baseline. Spotify video follows the same official eligibility/partner boundary. This requirement supersedes any earlier assumption that a distributor integration is an acceptable default.


### Publishing contract boundary

Publishing requests and per-destination outcomes are versioned independently under `core/publishing-contract/v1`. Project Format v1 remains unchanged. Jobs reference projects and media assets by opaque IDs and checksums, require explicit PUBLISH ALL and rights confirmations, and contain no credentials or filesystem paths. Results are destination-scoped so partial success is preserved. See [Multi-Platform Publishing](MULTI_PLATFORM_PUBLISHING.md#publishing-contract-v1--normative-initial-contract).


### Provider capability and preflight boundary

Platform support is data-driven and fails closed. The versioned capability registry and per-destination preflight contracts live beside Publishing Contract v1 under `core/publishing-contract/v1`. A capability is actionable only after implementation, official documentation evidence, no-mandatory-user-cost verification, and prerequisite disclosure. Missing or stale evidence is not treated as support. These files define contracts and fixtures; they do not imply runtime provider adapters exist.


## 14. Canonical capability registry loading and cross-platform preflight parity

The canonical source of provider capability data is `core/publishing-contract/v1/provider-capability-registry-v1.json`. Desktop reads this file as JSON. Android packages the same file as an application asset through the Gradle `main.assets` source set and decodes it with `CapabilityRegistryJson`, a strict Gson-backed parser that has no Android framework dependency.

Android dependency: Gson `com.google.code.gson:gson:2.15.0` (Apache-2.0). It is a normal open-source library, not a hosted API or paid service. The asset and test-resource source sets point at the canonical contract directory; the registry is not copied into a second hand-maintained JSON file.

Both language implementations use the same golden vectors at `tests/fixtures/preflight-golden-v1.json`. Desktop Node tests and Android JUnit tests assert matching status, decision, reasons, capability snapshot, resolved delivery mode, and check IDs/statuses. The vectors include all six checked-in registry routes (which must remain `unverified/deny`) and synthetic test-only cases for direct-ready, blocked rights, official handoff, local export, and missing Spotify cover art. Synthetic evidence URLs are explicitly non-provider test data and must never be used as real capability evidence.

Evidence URLs are required to be absolute HTTPS URLs without embedded credentials at evaluation time. Evidence timestamps must be current within the caller-supplied maximum age. A missing, ambiguous, unknown-cost, paid-required, unimplemented, or stale route remains denied.

**Boundary:** the shared registry is packaged and decoded, and the two evaluators are golden-tested for parity. Android Compose and Desktop both have read-only publishing readiness panels that evaluate the six canonical routes; all six currently remain `unverified/deny`. Live account/eligibility context providers, dispatch queue, OAuth, and provider adapters remain NOT_IMPLEMENTED. Neither evaluator performs provider network calls or uploads. Project Format v1 remains unchanged.


### Android SAF audio import application flow

The Android project panel launches the Storage Access Framework document picker for `audio/*`. The selected URI is passed only to the Android data layer and is never written into Project Format v1 or Room. `RoomMediaAssetImporter` creates an `IMPORTING` registry row, performs bounded app-private copying and full-track decoder validation, then marks the media asset `READY` without attaching a project reference. `ProjectAudioImportCoordinator` calls `RoomProjectRepository.replaceAudioIfUnchanged`, which reads the latest project inside a single Room transaction, compares the original audio snapshot, preserves unrelated concurrent edits, writes the canonical project document, and attaches the new media link atomically. A concurrent audio replacement aborts the import and triggers cleanup of the unreferenced asset. Startup recovery removes READY-but-unlinked assets left by a previous process while protecting rows created after the current process-start boundary. Import and decoder work run on `Dispatchers.IO`; the picker does not persist a URI grant because Strategy B copies the bytes before the URI is discarded. The initial UI uses no product-wide byte ceiling (`Long.MAX_VALUE`); fixed-buffer streaming remains in place and device storage is the practical limit. The decoder drains output through end-of-stream with a five-minute wall-clock deadline. Real filesystem ENOSPC instrumentation passed on exact commit `e0f73d2` (API 36 emulator, 2 GiB data partition, zero skipped tests); abrupt OS process-kill recovery and physical SAF/provider/device validation remain open.


## Desktop media lifecycle — current implementation status

The previous file-picker-only Desktop gap is resolved in source: IndexedDB project documents, Blob-backed project-scoped media, full-file Web Audio decode validation, atomic project/asset persistence, replaced-asset cleanup, saved-project selection, reload restoration, and local audio preview are implemented. Desktop CI on source SHA `33bb98f967313cdf49c61945c58be95e90456903` passed 58/58 Node tests, TypeScript build, and Vite production build. The Node persistence suite uses an in-memory IndexedDB test double; it does not replace real-browser IndexedDB quota/eviction and codec-matrix testing. Desktop-specific policy remains 50 MiB encoded, 10 minutes decoded duration, and 40 million decoded channel-samples.


## Desktop multi-project lifecycle tests

The Desktop project store now has explicit tests for multiple independently addressable projects and rejection of blank or overlong project names. The UI clears prior-project media state when creating a new project, supports selecting saved projects, and restores the latest updated project on reload. The source commit containing these two additional tests is `f6ff4584c9aa9dbc1aaa709d0c85f99f5e75f26d`; exact-HEAD CI remains pending.


## Chromium browser integration — IMPLEMENTED, exact-HEAD CI pending

The Desktop CI job now runs `tests/desktop_browser_smoke_test.mjs` after the Node unit suite. It launches headless Chromium against the Vite development server, constructs a valid PCM WAV in the browser, and exercises the actual Web Audio decoder plus native IndexedDB implementation. The smoke test creates a project, imports and persists a Blob, replaces the audio and verifies old-asset cleanup, reloads the browser page, then verifies the project and replacement Blob remain readable. No IndexedDB test double is used in this browser smoke test.

This establishes a Chromium runtime smoke only. It does not yet establish Firefox/Safari codec parity, browser storage quota/eviction behavior, or physical Android SAF compatibility. Exact-HEAD CI is pending.


## Exact-HEAD verification — 37ef81a45e1e289913b8081f72f7977b47c4b9ce — 2026-12-19

- Exact-HEAD verification — 37ef81a45e1e289913b8081f72f7977b47c4b9ce (2026-12-19): GitHub Actions run #50450487794 completed SUCCESS (5/5 jobs). Android debug build and JVM tests passed; inspected artifact 17294651393 confirms JVM 42/42 across six suites and API 36 connected instrumentation 58/58 across seven suites, zero failures/errors/skips, instrumentation exit code 0, and strict JUnit verifier SUCCESS. AndroidMediaAssetImporterTest passed all 3 DocumentsProvider ContentResolver cases; AppPrivateMediaStoreTest passed actual bounded-filesystem ENOSPC cleanup; MediaProcessKillRecoveryTest passed actual worker-process-kill recovery; AndroidAudioDecoderValidatorTest passed 10 cases. Emulator logcat contains zero CINEBEAT FATAL EXCEPTION or CINEBEAT ANR markers. Desktop job passed 65/65 Node tests, TypeScript and Vite production build, Chromium 159.0.8154.58 IndexedDB/Blob import, replacement cleanup and reload restoration (8,864 bytes, 100 ms); real 64 MiB profile quota test returned STORAGE_QUOTA for a 42,000,044-byte WAV and preserved null project audio, zero timeline tracks, and zero project-scoped assets. Native DSP CTest 1/1 passed; Publishing Contract Python tests 44/44 passed; Test Lab Catalog passed; Android/Desktop interchange passed. Android SBOM CycloneDX 1.6 has 272 components/273 dependency records; Desktop SBOM CycloneDX 1.5 has 27 components/28 dependency records; no missing component versions. CircleCI exact-SHA contexts are 6/6 SUCCESS. This evidence does NOT close physical Android system ACTION_OPEN_DOCUMENT and OEM/cloud/removable-storage provider/device matrix, browser eviction policy, or Firefox/Safari codec/runtime parity. LAB-04 remains PARTIAL; Phase 1 ACTIVE/BLOCKED; Phases 2–5 LOCKED. Local Gradle NOT_RUN.
- The latest desktop persistence activation correction is verified on this exact SHA: `navigator.storage.persist()` is invoked synchronously from the initiating project-create/audio-import action. Chromium returned `denied` in headless CI, and the app correctly kept local import/reload functional while displaying the eviction warning. This is a denied-path verification, not proof of a persistent grant.
- Do not promote LAB-04 based solely on CI: real physical Android system-picker/provider coverage and the browser runtime/eviction matrix remain mandatory.
