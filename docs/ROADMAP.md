# CINEBEAT Roadmap

This roadmap is a sequence of verifiable deliverables, not a claim that the features already exist.

## Phase 0 — Foundation

- [x] Create repository and establish product scope.
- [x] Document architecture, quality gates, and third-party license policy.
- [x] Add Android and Desktop source/build configuration scaffolds.
- [x] Pin initial Android, Kotlin, Compose, React, TypeScript, and Vite versions using official release documentation.
- [x] Add CI workflow configuration for Android, Desktop, and native DSP.
- [x] Validate Android, Desktop, and Native DSP in CircleCI and GitHub Actions on baseline commit `1060bce8d713489bb8c3b7dc0c428b429da60d14` (3/3 jobs passed in each system; subsequent commits require fresh verification).
- [ ] Add Gradle wrapper launcher scripts/JAR and commit a reproducible npm lockfile.

## Phase 1 — Android application foundation

- [x] Minimal Kotlin / Jetpack Compose application entry screen.
- [ ] Navigation, app theme, adaptive layouts, and accessibility baseline.
- [ ] Room database, project repository, and migrations.
- [ ] Media import using Android-supported document/media APIs.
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
- [ ] Project format parser/validator and golden fixtures.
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

## Phase 8 — Multi-platform publishing (approved; implementation planned)

- [ ] Define a versioned publishing job and per-platform result contract.
- [ ] Define secure account linking, OAuth consent, token refresh/revocation, and account ownership boundaries.
- [ ] Implement a platform capability registry and per-target media/metadata preflight.
- [ ] Implement durable publish queue, idempotency, retries, cancellation, and per-platform status tracking.
- [ ] Add YouTube Data API upload adapter.
- [ ] Add TikTok Content Posting API adapter; complete required developer audit before public Direct Post.
- [ ] Add Instagram professional-account publishing adapter using the approved Meta API and permissions.
- [ ] Add Facebook Page video/Reels publishing adapter using approved Page permissions.
- [ ] Define Spotify audio delivery via an authorized music distributor/partner; do not assume a public Spotify consumer upload API exists.
- [ ] Support Spotify music-video delivery through an authorized distributor, or a documented Spotify for Artists handoff where direct upload is available to the artist.
- [ ] Generate platform-specific exports, captions, thumbnails, and metadata without destructive edits to the master render.
- [ ] Add mocked contract tests, provider sandbox tests, failure/retry tests, token-security tests, and end-to-end publishing evidence.
- [ ] Document platform approvals, quotas, account eligibility, media restrictions, rights/consent checks, and operational costs.

## Definition of done

A feature is done only when implementation, automated tests, relevant manual validation, error states, and documentation are present. A checkbox is not complete based on a plan or code draft alone.
