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

The current app is only a Compose shell. Media3 and Room dependencies are not yet integrated.

## 4. Desktop

The Desktop PWA is a React + TypeScript + Vite application. Browser-only APIs must sit behind adapters. IndexedDB is the initial candidate for project metadata; OPFS may be used only after support and failure behavior are verified. Browser rendering must be capability-gated and is not assumed to match Android.

The current shell supports project-name editing, local audio file selection, template selection state, and a basic service-worker cache. It does not persist projects or decode audio yet.

## 5. Portable project format

The version 1 JSON Schema is in core/project-format/schema. It describes project identity, optional audio metadata, timeline tracks/clips, and analysis metadata.

The schema is an initial contract, not a complete editor model. Before production use, add explicit migration rules, bounded document size/depth, strict timestamp semantics, asset-reference validation, and cross-platform golden tests.

Media binaries are not embedded in project JSON. Asset references must not assume absolute paths are portable. Imported documents require validation and safe path handling.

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
