# Third-party license and provenance policy

CINEBEAT is intended to be open source. The exact project license is intentionally not selected yet; maintainers must choose and add a root LICENSE file before a public release.

## Planned components

| Component | Intended use | License / release gate |
|---|---|---|
| Kotlin / Jetpack Compose / AndroidX (including Room 2.8.5 and AndroidX Test 1.7.0/1.3.0) | Android app and persistence tests | Review each artifact's published license and notices; retain upstream notices |
| Kotlin Symbol Processing (KSP) 2.3.15 | Room compile-time code generation | Review upstream license and retain notices |
| React / Vite / TypeScript | Desktop PWA | Review package licenses and lockfile |
| whisper.cpp | Optional local transcription | Upstream project is MIT; pin a reviewed commit and preserve notices |
| FFmpeg | Media decode/encode/render | LGPL by default; optional GPL/nonfree components change obligations |
| Native C++ DSP | Signal analysis | Project-owned code; follow selected project license |

## FFmpeg hard gate

Do not bundle an FFmpeg binary until the exact source revision, configure flags, linked libraries, ABI outputs, and redistribution plan have been reviewed. Do not enable GPL or nonfree components by default. Preserve corresponding source and notices where required. The exact compliance plan depends on the final linking and distribution model.

## Model and asset policy

Do not commit Whisper model weights, user media, generated renders, signing material, or assets without documented redistribution rights. Record source URL, version/commit, checksum, license, and modifications for every shipped third-party artifact.

## References

- FFmpeg legal considerations: https://www.ffmpeg.org/legal.html
- whisper.cpp: https://github.com/ggml-org/whisper.cpp


## Supply-chain verification

Image identity, SBOM scope, clean-room reproducibility, provenance attestations, and temporary advisory exception requirements are defined in [Supply-Chain Controls](SUPPLY_CHAIN.md). Do not treat license review or an SBOM alone as build provenance.
