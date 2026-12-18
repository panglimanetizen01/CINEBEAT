# CINEBEAT Architecture

**Status:** proposed baseline; implementation decisions remain subject to validation.

## 1. Product boundaries

CINEBEAT is an offline-first editor, not a cloud video-generation service. Android is the primary editing and rendering target. Desktop is a companion for project review and editing where browser capabilities permit. Both clients exchange a versioned project document and user-managed media assets.

No backend is required for core editing, analysis, persistence, or export.

## 2. Logical architecture

```text
Android app                         Desktop PWA
Compose UI                          React + TypeScript UI
    |                                   |
Presentation / ViewModels            Presentation / state
    |                                   |
Application use cases               Application use cases
    |                                   |
Domain contracts  <--- project ---> Domain contracts
    |              format             |
Data / Room                         IndexedDB / OPFS
    |
Media3 playback
    |
Audio analysis + render adapters
    |
Local files / Android codecs

Desktop browser media APIs and WebCodecs are capability-gated;
they are not assumed to match Android rendering behavior.
```

## 3. Android modules

The initial target is a small, maintainable Gradle build. Split modules only when a stable dependency boundary exists.

- `apps/android`: application shell, navigation, permissions, dependency composition.
- `core/project-format`: versioned project DTOs, validation, migrations, serialization rules.
- `core/audio-spec`: pure analysis contracts, units, confidence metadata, deterministic fixtures.
- Future Android packages/modules: domain use cases, Room persistence, Media3 playback, DSP implementation, rendering adapter, and optional ASR adapter.

Keep domain logic independent of Android framework classes wherever practical. UI must not own media processing or persistence logic.

## 4. Desktop modules

- `apps/desktop`: React + TypeScript PWA shell.
- Keep browser-only APIs behind adapters.
- Use IndexedDB for structured project state and OPFS only after browser support and failure behavior are verified.
- Do not promise desktop rendering parity until codecs, memory limits, and browser APIs are tested on supported browsers.

## 5. Portable project format

The project document must be versioned and deterministic. It should describe:

- project ID, schema version, dimensions, frame rate, and audio configuration;
- source media references (never assume absolute paths are portable);
- timeline tracks, clips, trims, offsets, and ordering;
- beat/section analysis with algorithm version and confidence;
- lyrics and timing, including manual corrections;
- template, transition, effect, and color-grade parameters;
- render settings and provenance.

Media binaries are not embedded in the project JSON by default. A project package/export format can be designed separately with explicit size and path-safety rules.

All imported project documents require schema validation, size limits, safe path handling, and migration tests. Unknown fields should be handled according to a documented forward-compatibility policy.

## 6. Audio analysis

Implement analysis as a pipeline with explicit input/output contracts:

1. Decode or access supported local audio.
2. Normalize analysis input without modifying the original file.
3. Produce waveform/envelope data.
4. Estimate tempo/BPM and beat candidates.
5. Estimate structural sections and dynamics.
6. Attach algorithm version, units, and confidence to outputs.
7. Allow user edits to override generated results.

DSP must have deterministic test vectors. Do not present estimated BPM, beats, or sections as ground truth.

## 7. Playback, rendering, and media

Media3 is the Android playback integration. Rendering is a separate subsystem with a replaceable adapter.

FFmpeg is a candidate rendering engine, not yet an approved bundled dependency. Before shipping it, review the exact build configuration, LGPL/GPL obligations, patent/codec implications, binary provenance, ABI coverage, and redistribution requirements. Do not use an abandoned wrapper or silently bundle incompatible binaries.

Render pipeline responsibilities:

- validate project and source references;
- build a render plan independent of UI;
- check device memory, storage, codecs, resolution, and encoder support;
- render to a temporary output;
- verify output metadata and playable structure;
- atomically publish the completed file;
- preserve diagnostics and clean up temporary artifacts on failure.

4K is a capability-gated option, never a universal promise. Provide clear failure messages and lower-resolution alternatives.

## 8. Lyrics and ASR

Manual lyric entry and correction are first-class workflows. Local speech recognition is optional and must not block editing. Evaluate whisper.cpp or another maintained open-source local engine only after checking model size, supported ABIs, CPU/RAM use, latency, and licenses. Models are not committed to Git.

## 9. Persistence and security

- Android: Room/SQLite for project metadata; media access through Android's document/media APIs.
- Desktop: IndexedDB for project metadata; browser-managed file handles only where supported.
- Never trust filenames, metadata, archive paths, or imported project values.
- Avoid loading full-resolution media into memory when streaming or chunked processing is possible.
- Use bounded queues and cancellation for long-running processing.
- Keep signing keys, local paths, personal media, model weights, and generated renders out of version control.

## 10. Cross-platform compatibility

Define the portable project format before attempting synchronization. Version every schema and analysis algorithm. Maintain golden fixtures so Android and Desktop can verify parsing and round-trip behavior. Platform-specific render features must be represented as capabilities or documented fallbacks rather than silently discarded.
