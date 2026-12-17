# CINEBEAT Roadmap

This roadmap is a sequence of verifiable deliverables, not a claim that the features already exist.

## Phase 0 — Foundation

- [x] Create repository and establish product scope.
- [x] Document initial architecture and engineering quality gates.
- [ ] Add runnable Android and Desktop build skeletons.
- [ ] Pin dependency versions after compatibility review.
- [ ] Add CI for formatting, static checks, and build verification.

## Phase 1 — Android application foundation

- [ ] Kotlin / Jetpack Compose application shell and navigation.
- [ ] App theme, adaptive layouts, accessibility baseline.
- [ ] Room database, project repository, migrations.
- [ ] Media import using Android-supported document/media APIs.
- [ ] Media3 playback with lifecycle-safe resource handling.
- [ ] Project create/open/rename/delete and recovery behavior.

## Phase 2 — Audio analysis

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

- [ ] Compare maintained open-source on-device ASR options.
- [ ] Validate model licensing, binary provenance, ABI support, RAM and latency.
- [ ] Add optional local transcription adapter.
- [ ] Keep manual lyrics fully functional without ASR.

## Phase 6 — Desktop companion

- [ ] React + TypeScript + Vite PWA shell.
- [ ] Project format parser/validator and golden fixtures.
- [ ] IndexedDB persistence and media access adapter.
- [ ] Project review and supported editing workflows.
- [ ] Browser capability detection and offline behavior.
- [ ] Document feature parity and rendering limitations.

## Phase 7 — Verification and release

- [ ] Execute the 12 planned testing labs and publish evidence.
- [ ] Device/OS compatibility matrix.
- [ ] Media import fuzzing and malformed project tests.
- [ ] Long-duration, low-storage, cancellation, and recovery tests.
- [ ] Accessibility and usability review.
- [ ] Dependency, license, and security audit.
- [ ] Release artifacts, checksums, changelog, and reproducible build notes.

## Definition of done

A feature is done only when implementation, automated tests, relevant manual validation, error states, and documentation are present. A checkbox is not complete based on a plan or code draft alone.
