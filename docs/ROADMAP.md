# CINEBEAT Roadmap

This roadmap is a sequence of verifiable deliverables, not a claim that the features already exist.

## Phase 0 — Foundation

- [x] Create repository and establish product scope.
- [x] Document architecture, quality gates, and third-party license policy.
- [x] Add Android and Desktop source/build configuration scaffolds.
- [x] Pin initial Android, Kotlin, Compose, React, TypeScript, and Vite versions using official release documentation.
- [x] Add CI workflow configuration for Android, Desktop, and native DSP.
- [x] Validate Android, Desktop, Native DSP, Publishing Contract, and Test Lab Catalog in CircleCI and GitHub Actions on commit `e7e69e966955101e8a747527c1ec7c37de04bc5e` (5/5 jobs passed in each system; subsequent commits require fresh verification).
- [x] Generate and commit the official Gradle 9.6.0 Wrapper scripts/JAR and npm lockfile (`9431fb156038ec7e657d2ead93929062f6dfb1e4`).
- [ ] Verify `./gradlew` and `npm ci` on the exact final commit in both GitHub Actions and CircleCI; complete clean-room reproducibility and dependency provenance checks.

## Phase 1 — Android application foundation

- [x] Minimal Kotlin / Jetpack Compose application entry screen.
- [ ] Navigation, app theme, adaptive layouts, and accessibility baseline.
- [x] Initial Room v1 database, canonical Project Format v1 repository, exported schema configuration, and fail-closed corrupt-record handling; future schema migrations remain gated on the first database version change.
- [ ] SAF document picker UI wired to a selected project-scoped asset reference; the Android content-URI importer boundary exists, but user-facing selection and import progress/error states are not connected.
- [ ] Complete Android media import: bounded app-private copy, metadata policy, Room v2 media registry/project-scoped links, importer state machine, initial platform-decoder probe, and startup cleanup recovery exist in source. Remaining gates: SAF picker UI, full-stream decoder validation, malformed/hostile media fixtures, low-storage/process-death recovery tests, generated Room schema v2, and exact-commit instrumentation evidence. Strategy B intentionally does not retain persisted SAF URI grants.
- [ ] Media3 playback with lifecycle-safe resource handling.
- [ ] Project create/open/rename/delete and recovery behavior.

## Phase 2 — Audio analysis

- [x] Initial native C++ peak, RMS, and zero-crossing primitives with CTest cases.
- [ ] Audio decoding abstraction and supported-format matrix.
- [ ] Waveform/envelope generation.
- [ ] BPM and beat candidate detection.
- [ ] Section and dynamics estimation.
- [ ] Confidence scores, algorithm versioning, and manual correction.
- [ ] Deterministic DSP fixtures and performance benchmarks.

## Phase 3 — Editing workflow

- [ ] Timeline model and editing commands.
- [ ] Storyboard generation from beat/section analysis.
- [ ] Manual clip placement, trim, reorder, and duration controls.
- [ ] Lyrics editor with manual timing adjustment.
- [ ] Template presets: Romantic, Sad, Fantasy, Dark, Modern Pop.
- [ ] Transitions, effects, and color grading.
- [ ] Undo/redo and autosave/recovery.

## Phase 4 — Rendering

- [ ] Render-plan model independent of UI.
- [ ] Evaluate and approve FFmpeg distribution strategy and licensing.
- [ ] Render adapter with cancellation and progress reporting.
- [ ] MP4 export at 720p and 1080p on validated devices.
- [ ] Capability-gated 4K export.
- [ ] Output verification, temporary-file cleanup, and failure recovery.

## Phase 5 — Optional local ASR

- [ ] Pin and review a maintained Whisper.cpp source revision.
- [ ] Validate model licensing, binary provenance, ABI support, RAM, CPU, and latency.
- [ ] Add optional local transcription adapter.
- [ ] Keep manual lyrics fully functional without ASR.

## Phase 6 — Desktop companion

- [x] React + TypeScript + Vite PWA shell and basic service-worker cache.
- [x] Strict Project Format v1 parser/validator, deterministic serializers, and shared golden fixtures on Android and Desktop.
- [x] CI-level actual file interchange: Desktop serializer → Android JVM decoder/serializer → Desktop parser; verified by GitHub Actions and CircleCI on `48ac1e60b5beb1de9a80b1fe6b86a07e5794d408`.
- [ ] Physical device-level Android/Desktop project file handoff validation.
- [ ] IndexedDB persistence and media access adapter.
- [ ] Project review and supported editing workflows.
- [ ] Browser capability detection and offline behavior.
- [ ] Document feature parity and rendering limitations.

## Phase 7 — Verification and release

- [ ] Execute the 12 testing labs and publish evidence.
- [ ] Device/OS compatibility matrix.
- [ ] Media import fuzzing and malformed project tests.
- [ ] Long-duration, low-storage, cancellation, and recovery tests.
- [ ] Accessibility and usability review.
- [ ] Dependency, license, and security audit.
- [ ] Select and add the root open-source project license.
- [ ] Release artifacts, checksums, changelog, and reproducible build notes.

## Phase 8 — Multi-platform publishing (approved; free-only constraint applies)

- [ ] Define a versioned publishing job and per-platform result contract (v1 schemas, fixtures, and semantic tests committed; awaiting CI verification).
- [ ] Define secure account linking, OAuth consent, token refresh/revocation, and account ownership boundaries.
- [ ] Complete runtime capability registry and per-target media/metadata preflight across Android/Desktop and wire dispatch (canonical JSON loading, shared golden parity tests, and read-only Android Compose/Desktop readiness panels are implemented; live account/eligibility context, dispatch, OAuth, and provider adapters remain NOT_IMPLEMENTED).
- [ ] Implement durable publish queue, idempotency, retries, cancellation, and per-platform status tracking.
- [ ] Add YouTube Data API upload adapter.
- [ ] Add TikTok Content Posting API adapter; complete required developer audit before public Direct Post.
- [ ] Add Instagram professional-account publishing adapter using the approved Meta API and permissions.
- [ ] Add Facebook Page video/Reels publishing adapter using approved Page permissions.
- [ ] Define Spotify audio delivery without mandating a paid distributor; prepare a local release package and verify any genuinely free official route. If none exists, clearly mark direct Spotify delivery unavailable under the free-only rule.
- [ ] Support Spotify music-video delivery only through a verified no-cost official eligible/partner route or handoff; never require a paid distributor.
- [ ] Generate platform-specific exports, captions, thumbnails, and metadata without destructive edits to the master render.
- [ ] Add mocked contract tests, provider sandbox tests, failure/retry tests, token-security tests, and end-to-end publishing evidence.
- [ ] Document platform approvals, quotas, account eligibility, media restrictions, rights/consent checks, and disclose any external cost before the user chooses a route.
- [ ] Enforce the free-only architecture gate: no mandatory paid API, cloud backend, storage, transcoding, subscription, or distributor; use free official handoff/export or mark unsupported.

## Definition of done

A feature is done only when implementation, automated tests, relevant manual validation, error states, and documentation are present. A checkbox is not complete based on a plan or code draft alone.


### Project Format v1 compatibility (LAB-02)

- [x] Implement strict Desktop and Android Project Format v1 decoders.
- [x] Implement deterministic Desktop and Android serialization round trips.
- [x] Add shared valid/invalid golden vectors and run them from both platform test suites.
- [x] Validate Desktop-generated JSON on Android and Android-generated JSON on Desktop through actual platform serializer/parser implementations in CI; GitHub Actions run [#161](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50063662352) and CircleCI `project-interchange-verify` both passed on commit `48ac1e60b5beb1de9a80b1fe6b86a07e5794d408`.
- [ ] Add physical Android-device/Desktop runtime file handoff coverage.

- [ ] Define and implement legacy migration only when a prior persisted schema is identified; unknown versions currently fail closed.
