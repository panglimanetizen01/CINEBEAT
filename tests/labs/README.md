# CINEBEAT Testing Labs

This directory is the canonical test-lab inventory. Each lab has a dedicated README, explicit implementation status, executable entrypoints where they exist, and known gaps. Required Phase 1 labs also carry a machine-validated phase1AcceptanceStatus separate from broader lab maturity.

Validate the inventory from repository root:

```sh
python3 tests/labs/validate_manifest.py
```

- **partial**: executable test entrypoints exist, but documented product scope remains uncovered.
- **scaffolded**: scope and laboratory directory exist; executable product tests do not yet exist.

| ID | Laboratory | Broader status | Phase 1 acceptance |
|---|---|---|
| LAB-01 | [Repository build and dependency integrity](repository-build/README.md) | partial | VERIFIED |
| LAB-02 | [Contracts, schemas and project-format compatibility](contracts-and-project-format/README.md) | partial | VERIFIED |
| LAB-03 | [Database persistence and recovery](database-persistence/README.md) | partial | VERIFIED |
| LAB-04 | [Media import and file-boundary validation](media-import/README.md) | partial | PARTIAL |
| LAB-05 | [Playback lifecycle and resource management](playback-lifecycle/README.md) | scaffolded | LOCKED — Phase 2 |
| LAB-06 | [Native DSP correctness and numerical stability](native-dsp/README.md) | partial | VERIFIED |
| LAB-07 | [Timeline editing and edit-history invariants](timeline-editing/README.md) | scaffolded | LOCKED — Phase 3 |
| LAB-08 | [Lyrics timing and synchronization](lyrics-timing/README.md) | scaffolded | LOCKED — Phase 3 |
| LAB-09 | [Templates, transitions and visual-effect parameters](visual-effects/README.md) | scaffolded | LOCKED — Phase 4 |
| LAB-10 | [Render output integrity and cancellation](render-output/README.md) | scaffolded | LOCKED — Phase 4 |
| LAB-11 | [Offline operation, resource pressure and crash recovery](offline-resource-recovery/README.md) | scaffolded | LOCKED — Phase 5 |
| LAB-12 | [Security, accessibility, performance and platform compatibility](security-accessibility-performance/README.md) | scaffolded | LOCKED — Phase 5 |

A scaffolded lab is an engineering gap, not a passing test. Promote it only after adding deterministic fixtures, executable tests, CI execution, and inspected evidence. Mocks/simulators must never be represented as real provider/device integration.


The validator rejects a TUNTAS gate unless every Phase 1 required lab is VERIFIED, and rejects unlocking later phases before Phase 1 passes.


## Exact-HEAD verification — 37ef81a45e1e289913b8081f72f7977b47c4b9ce — 2026-12-19

- Exact-HEAD verification — 37ef81a45e1e289913b8081f72f7977b47c4b9ce (2026-12-19): GitHub Actions run #50450487794 completed SUCCESS (5/5 jobs). Android debug build and JVM tests passed; inspected artifact 17294651393 confirms JVM 42/42 across six suites and API 36 connected instrumentation 58/58 across seven suites, zero failures/errors/skips, instrumentation exit code 0, and strict JUnit verifier SUCCESS. AndroidMediaAssetImporterTest passed all 3 DocumentsProvider ContentResolver cases; AppPrivateMediaStoreTest passed actual bounded-filesystem ENOSPC cleanup; MediaProcessKillRecoveryTest passed actual worker-process-kill recovery; AndroidAudioDecoderValidatorTest passed 10 cases. Emulator logcat contains zero CINEBEAT FATAL EXCEPTION or CINEBEAT ANR markers. Desktop job passed 65/65 Node tests, TypeScript and Vite production build, Chromium 159.0.8154.58 IndexedDB/Blob import, replacement cleanup and reload restoration (8,864 bytes, 100 ms); real 64 MiB profile quota test returned STORAGE_QUOTA for a 42,000,044-byte WAV and preserved null project audio, zero timeline tracks, and zero project-scoped assets. Native DSP CTest 1/1 passed; Publishing Contract Python tests 44/44 passed; Test Lab Catalog passed; Android/Desktop interchange passed. Android SBOM CycloneDX 1.6 has 272 components/273 dependency records; Desktop SBOM CycloneDX 1.5 has 27 components/28 dependency records; no missing component versions. CircleCI exact-SHA contexts are 6/6 SUCCESS. This evidence does NOT close physical Android system ACTION_OPEN_DOCUMENT and OEM/cloud/removable-storage provider/device matrix, browser eviction policy, or Firefox/Safari codec/runtime parity. LAB-04 remains PARTIAL; Phase 1 ACTIVE/BLOCKED; Phases 2–5 LOCKED. Local Gradle NOT_RUN.
- The latest desktop persistence activation correction is verified on this exact SHA: `navigator.storage.persist()` is invoked synchronously from the initiating project-create/audio-import action. Chromium returned `denied` in headless CI, and the app correctly kept local import/reload functional while displaying the eviction warning. This is a denied-path verification, not proof of a persistent grant.
- Do not promote LAB-04 based solely on CI: real physical Android system-picker/provider coverage and the browser runtime/eviction matrix remain mandatory.
