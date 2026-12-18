# LAB-06 — Native DSP correctness and numerical stability

**Status:** `partial`

## Purpose

This laboratory covers native dsp correctness and numerical stability for CINEBEAT.

## Executable entrypoints

- `audio-engine/native/CMakeLists.txt`
- `audio-engine/native/tests/audio_dsp_test.cpp`

## CI coverage

- GitHub Actions: inspect `.github/workflows/ci.yml` for the exact job.
- CircleCI: inspect `.circleci/config.yml` for the exact job.


## Known gaps

- Native DSP CTest exists. BPM/beat/section golden corpus, fuzzing and ARM performance/tolerance coverage remain incomplete.

## Promotion criteria

Add deterministic fixtures, explicit expected outcomes, reproducible commands, supported-environment notes, pass/fail criteria and inspected CI evidence before marking this lab complete. Keep mock/simulator results separate from real device/provider integration.

## Phase 1 gate status — VERIFIED

Verified on commit `95437b49cd523ee8a825b568a9ce534916e7149d`: GitHub Actions Native DSP tests and CircleCI Native Audio both passed on the same SHA. C++ tests include null pointer/count handling, signed-zero crossing behavior, all-non-finite inputs, extreme finite float values, and a deterministic 512 × 256 numerical property sweep. BPM/beat/section algorithms and golden corpora belong to Phase 2; ARM performance/tolerance and fuzzing remain Phase 5. The broader LAB-06 status remains `partial` for those later-phase scopes.

## Exact-HEAD Phase 1 acceptance evidence — 2026-12-18

Exact-HEAD verification — 55d0634547aebb2e4bcf4f1b317f8a1b884a85c8 (GitHub Actions run #50318538543, 2026-12-18):
- GitHub Actions completed SUCCESS 5/5 jobs: Test Lab Catalog, Android debug build/unit tests plus API 36 instrumentation, Desktop typecheck/production build, Publishing Contract, and Native DSP.
- CircleCI commit statuses: 6/6 SUCCESS on the same SHA (test-lab-catalog, publishing-contract, desktop, native-audio, android, project-interchange-verify). CircleCI job logs were not independently inspected; its Android scope is assembleDebug + testDebugUnitTest and does not replace emulator instrumentation.
- Inspected Android JUnit artifact 17236013610: JVM 42/42; API 36 connected instrumentation 51/51; zero failures, errors, or skipped tests. Instrumentation suites: RoomProjectRepositoryTest 27, AndroidAudioDecoderValidatorTest 6, AppPrivateMediaStoreTest 7, MediaProcessKillRecoveryTest 1, ProjectAudioImportCoordinatorTest 5, ProjectLifecycleTest 5.
- Explicit passing media-import cases: realFilesystemEnospcRemovesTemporaryAndFinalFiles and recoveryRemovesImportInterruptedByActualWorkerProcessKill. The former exercises actual filesystem exhaustion on the bounded 2 GiB emulator data partition. The latter starts a debug-only worker in a separate Android process, persists an IMPORTING row and partial .part file, terminates that worker process, then verifies recovery from the surviving instrumentation process.
- Inspected Android SBOM artifact 17236236963: CycloneDX 1.6, 272 components, root CINEBEAT-Android 0.1.0, zero missing/unspecified component versions. Inspected Desktop SBOM artifact 17237115611: CycloneDX 1.5, 27 components, root desktop 0.1.0, zero missing/unspecified component versions. This verifies Android/Desktop SBOMs only, not repository-wide SBOM coverage.
- Exact evidence is bound to this SHA only. Local Gradle remains NOT_RUN. No PR, merge, release, force-push, or default-branch modification.

LAB-06 Phase 1 acceptance is VERIFIED on this exact SHA: GitHub Actions Native DSP and CircleCI Native Audio jobs passed. Broader LAB-06 remains PARTIAL for BPM/beat/section algorithm golden corpus, fuzzing, and ARM performance/tolerance coverage; these are not Phase 1 native foundation blockers.
