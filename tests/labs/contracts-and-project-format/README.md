# LAB-02 — Contracts, schemas and project-format compatibility

**Status:** `partial`

## Purpose

This laboratory covers contracts, schemas and project-format compatibility for CINEBEAT.

## Executable entrypoints

- `tests/publishing_contract_v1_test.py`
- `tests/publishing_preflight_engine_test.mjs`
- `android/app/src/main/java/com/cinebeat/android/publishing/PublishingPreflight.kt`
- `android/app/src/test/java/com/cinebeat/android/publishing/PublishingPreflightTest.kt`
- `android/app/src/main/java/com/cinebeat/android/publishing/CapabilityRegistryJson.kt`
- `android/app/src/test/java/com/cinebeat/android/publishing/PublishingPreflightGoldenTest.kt`
- `tests/fixtures/preflight-golden-v1.json`
- `tests/publishing_preflight_golden_test.mjs`
- `desktop/src/project/project-format-v1.js` and `.d.ts`
- `android/app/src/main/java/com/cinebeat/android/project/ProjectFormatV1Json.kt`
- `android/app/src/test/java/com/cinebeat/android/project/ProjectFormatV1GoldenTest.kt`
- `tests/fixtures/project-format-v1-golden.json`
- `tests/project_format_v1_test.mjs`

## CI coverage

- GitHub Actions: inspect `.github/workflows/ci.yml` for the exact job.
- CircleCI: inspect `.circleci/config.yml` for the exact job.


## Known gaps

- Project Format v1 strict parsing and per-platform encode/decode round trips are implemented and exercised against shared golden fixtures on Desktop and Android. Android serialization output is compared structurally with each shared valid JSON fixture; both serializers reject invalid in-memory models.
- CI diagnosis on 2026-12-17 found Android test compilation failed because the test called `migrateToV1(String)` while only a `Reader` overload existed. The overload was added; the Android test now also compares serialized JSON with the shared fixture. Re-run both providers before promotion.
- No legacy project schema is currently defined; migration is an explicit v1 identity migration. Unknown/future versions fail closed.
- Android stores `sampleRateHz` as a 64-bit safe integer to match the canonical JSON Schema's integer range; shared fixtures include a value above 32-bit range to prevent platform drift.
- Device-level Android-to-Desktop file handoff is not yet tested. Persistence, timeline editing, and media asset resolution remain outside this lab.
- The Android and Desktop publishing-readiness panels are implemented as read-only views over the canonical provider registry and their platform preflight evaluators. They do not connect accounts, perform OAuth, dispatch jobs, or upload media.
- Live account/eligibility context, dispatch, OAuth, and provider adapters remain NOT_IMPLEMENTED.

## Promotion criteria

Run `cd desktop && npm test` for Desktop golden tests and `cd android && ./gradlew --no-daemon :app:testDebugUnitTest` for Android golden tests. Both suites consume `tests/fixtures/project-format-v1-golden.json`. Promote only after both CI providers pass these suites on the same commit and the Android/Desktop interchange boundary is validated. Keep mock/simulator results separate from real device/provider integration.

## Phase 1 gate status — VERIFIED

Verified on commit `95437b49cd523ee8a825b568a9ce534916e7149d`: Project Format v1 golden fixtures, serialization/deserialization, and Android/Desktop interchange passed in GitHub Actions and CircleCI on the same SHA. The broader LAB-02 status remains `partial` for future legacy-format policy and physical-device file-handoff coverage; those are outside the Phase 1 v1 contract/interchange acceptance.

## Exact-HEAD Phase 1 acceptance evidence — 2026-12-18

Exact-HEAD verification — 55d0634547aebb2e4bcf4f1b317f8a1b884a85c8 (GitHub Actions run #50318538543, 2026-12-18):
- GitHub Actions completed SUCCESS 5/5 jobs: Test Lab Catalog, Android debug build/unit tests plus API 36 instrumentation, Desktop typecheck/production build, Publishing Contract, and Native DSP.
- CircleCI commit statuses: 6/6 SUCCESS on the same SHA (test-lab-catalog, publishing-contract, desktop, native-audio, android, project-interchange-verify). CircleCI job logs were not independently inspected; its Android scope is assembleDebug + testDebugUnitTest and does not replace emulator instrumentation.
- Inspected Android JUnit artifact 17236013610: JVM 42/42; API 36 connected instrumentation 51/51; zero failures, errors, or skipped tests. Instrumentation suites: RoomProjectRepositoryTest 27, AndroidAudioDecoderValidatorTest 6, AppPrivateMediaStoreTest 7, MediaProcessKillRecoveryTest 1, ProjectAudioImportCoordinatorTest 5, ProjectLifecycleTest 5.
- Explicit passing media-import cases: realFilesystemEnospcRemovesTemporaryAndFinalFiles and recoveryRemovesImportInterruptedByActualWorkerProcessKill. The former exercises actual filesystem exhaustion on the bounded 2 GiB emulator data partition. The latter starts a debug-only worker in a separate Android process, persists an IMPORTING row and partial .part file, terminates that worker process, then verifies recovery from the surviving instrumentation process.
- Inspected Android SBOM artifact 17236236963: CycloneDX 1.6, 272 components, root CINEBEAT-Android 0.1.0, zero missing/unspecified component versions. Inspected Desktop SBOM artifact 17237115611: CycloneDX 1.5, 27 components, root desktop 0.1.0, zero missing/unspecified component versions. This verifies Android/Desktop SBOMs only, not repository-wide SBOM coverage.
- Exact evidence is bound to this SHA only. Local Gradle remains NOT_RUN. No PR, merge, release, force-push, or default-branch modification.

LAB-02 Phase 1 acceptance is VERIFIED on this exact SHA: Project Format v1 golden tests, serialization/deserialization, publishing contract, and Android/Desktop interchange passed. Broader LAB-02 remains PARTIAL for future legacy-format policy and physical-device file handoff; those are not the current Phase 1 v1 interchange blocker. Local Gradle remains NOT_RUN.
