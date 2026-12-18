# CINEBEAT

Free, offline-first cinematic music video creator for Android and Desktop.

CINEBEAT turns a user's music and media into an editable, beat-synchronized music video. The product is designed around local processing, explicit user control, and portable projects.

## Product goals

- Analyze local audio for BPM, beats, waveform, sections, and dynamics.
- Build editable storyboards and timelines synchronized to music.
- Support manual lyric entry and optional on-device speech recognition.
- Provide cinematic templates: Romantic, Sad, Fantasy, Dark, and Modern Pop.
- Offer transitions, visual effects, and color grading with non-destructive editing.
- Export MP4 at 720p and 1080p, with 4K only when the device and render pipeline support it.
- Persist projects locally and remain useful without an account or network connection.
- Provide an Android-first editor and a Desktop PWA companion.

## Repository layout

```text
.
├── apps/
│   ├── android/       # Native Android application (Kotlin + Jetpack Compose)
│   └── desktop/       # Desktop companion (React + TypeScript + PWA)
├── core/
│   ├── project-format/ # Portable project schema and compatibility rules
│   └── audio-spec/     # Audio-analysis contracts and test vectors
├── docs/              # Architecture, decisions, roadmap, and quality gates
└── README.md
```

Directories will be introduced with their first implementation files; this repository is being built incrementally.

## Current status

**Phase 0 — Foundation.** Product boundaries, architecture, and quality gates are being documented. No application feature is considered implemented until its source code and tests are committed.

See [Architecture](docs/ARCHITECTURE.md), [Roadmap](docs/ROADMAP.md), and [Quality Gates](docs/QUALITY_GATES.md).

## Principles

1. Offline-first: local files stay local unless the user explicitly exports or shares them.
2. No paid APIs or mandatory cloud services.
3. No watermark added by CINEBEAT.
4. Manual editing remains available when automation is inaccurate.
5. Importing media never executes imported content.
6. Rendering capabilities are detected, not assumed.
7. Dependencies, codecs, models, and bundled assets must have reviewed licenses.

## Planned technology

| Area | Direction |
|---|---|
| Android UI | Kotlin, Jetpack Compose |
| Playback | AndroidX Media3 |
| Persistence | Room / SQLite |
| Audio analysis | Local DSP with deterministic test vectors |
| Speech recognition | Optional local ASR adapter (whisper.cpp evaluation) |
| Video rendering | FFmpeg integration behind a replaceable adapter; codec/license review required |
| Desktop | React, TypeScript, Vite, PWA |
| Desktop persistence | IndexedDB / OPFS where supported |
| Shared data | Versioned, documented project format |

Exact dependency versions will be pinned when the corresponding build modules are introduced and validated against official compatibility documentation.

## Development

The repository currently contains project documentation only. Build and test commands will be added with the first runnable Android and Desktop modules. Until then, application build status is **NOT_RUN**.

## License

No project license has been selected yet. Do not assume this repository or its assets are licensed for reuse until a license is added.
