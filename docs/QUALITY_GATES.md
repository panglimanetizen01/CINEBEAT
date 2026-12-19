# Engineering Quality Gates

## Desktop browser storage durability policy — implementation candidate

- Desktop IndexedDB project/media storage now reads the browser's current persistence state and requests `navigator.storage.persist()` only from explicit project-create or audio-import user actions. The request is cached once per store instance; denied, unsupported, or throwing APIs do not block normal local project operations.
- The UI reports whether persistent storage is granted, denied, or unavailable. Denied/unavailable states warn that browser-managed eviction may occur and advise maintaining an independent backup. A grant does not protect against users clearing site data or private-browsing session cleanup.
- QuotaExceededError remains a separate storage-capacity failure and must continue to roll back the IndexedDB transaction without changing project references or leaving partial assets.
- API reference: https://developer.mozilla.org/en-US/docs/Web/API/StorageManager/persist and https://developer.mozilla.org/en-US/docs/Web/API/Storage_API/Storage_quotas_and_eviction_criteria.
- Unit and Chromium smoke coverage is implemented in this candidate. Firefox/Safari codec/runtime and eviction behavior, physical Android system picker/provider matrix, and final exact-HEAD CI remain unverified. LAB-04 stays PARTIAL until all external acceptance criteria pass.

## Exact-HEAD verification — 2026-12-19 — 75da41430a8729a7352fc119a306aad808c0c3e0

- GitHub Actions run [#50446618402](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50446618402) completed SUCCESS; all five jobs and all Android steps completed SUCCESS, including assemble/JVM tests, Android/Desktop interchange, SBOM generation/upload, API 36 Room instrumentation, strict JUnit verification, and report upload.
- Inspected Android artifact [17293196601](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50446618402/artifacts/17293196601): JVM unit tests 42/42 across six suites; API 36 connected instrumentation 58/58 across seven suites; zero failures, errors, or skips. The three DocumentsProvider importer tests passed, as did real filesystem ENOSPC cleanup, actual worker-process-kill recovery, six-format full-track decode fixtures, bounded deterministic mutation corpus, and 12 truncated/zeroed fixture variants.
- Instrumentation exit code is 0. Captured emulator logcat has zero `FATAL EXCEPTION` entries and no CINEBEAT process fatal/ANR; the single `ANR in` match belongs to `com.google.android.gms.persistent`, not CINEBEAT.
- CircleCI commit statuses on this exact SHA report 6/6 SUCCESS: Test Lab Catalog, Publishing Contract, Native Audio, Desktop, Android, and Project Interchange Verify.
- Desktop CI passed typecheck, production build, its 61-test suite, Chromium IndexedDB persistence/reload, and bounded-profile quota rollback smoke. Android and Desktop dependency SBOM artifacts were generated/uploaded.
- This verifies emulator-backed DocumentsProvider ContentResolver integration and Chromium CI behavior, not physical Android system `ACTION_OPEN_DOCUMENT` interoperability or OEM/cloud/removable-storage providers, browser storage eviction policy, or Firefox/Safari parity. LAB-04 remains PARTIAL; Phase 1 ACTIVE/BLOCKED; Phases 2–5 LOCKED. No merge, release, force-push, or default-branch change.

## Latest exact-HEAD CI checkpoint — 2026-12-19

- Branch/source HEAD: `715dc9f86c59ad553be91faad2edd019bf03ea3d` on `work/cinebeat-foundation`.
- GitHub Actions [run #50445817785](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50445817785) completed SUCCESS 5/5 jobs; CircleCI reports 6/6 SUCCESS contexts on the same exact SHA.
- Inspected Android artifact [17292732171](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50445817785/artifacts/17292732171): JVM 42/42 across six suites and API 36 instrumentation 58/58 across seven suites, zero failures/errors/skips. Strict JUnit verification and report upload passed; all three DocumentsProvider importer tests passed.
- Emulator logcat: zero CINEBEAT FATAL EXCEPTION or ANR markers; instrumentation exit code 0.
- Android CycloneDX 1.6 SBOM [17292970481](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50445817785/artifacts/17292970481) contains 272 components and 273 dependency records; Desktop SBOM [17292756099](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50445817785/artifacts/17292756099) uploaded.
- Desktop typecheck/build, 61-test suite, Chromium IndexedDB persistence/reload, and bounded-profile quota rollback passed. Native DSP, Publishing Contract, Test Lab Catalog, and project interchange passed.
- CI evidence does not close external LAB-04 acceptance: physical Android system picker/provider matrix, browser eviction policy, and Firefox/Safari parity remain unverified. LAB-04 PARTIAL; Phase 1 BLOCKED; Phases 2–5 LOCKED.

## Required workflow

Every change follows DIAGNOSIS → PATCH → TEST → VERIFY.

Never report a command as passed unless it was executed and its result inspected. Use NOT_RUN for checks that have not been executed.

## Mandatory testing-lab rule

Every required test category must have a real repository laboratory before the test is considered planned or executed. A lab consists of:
- a dedicated directory and README describing scope, prerequisites, inputs, expected outcomes, and pass/fail criteria;
- deterministic fixtures, or a documented reason why fixtures cannot yet exist;
- executable test entrypoints and a reproducible command;
- a GitHub Actions and/or CircleCI job when the environment supports automation;
- retained CI logs/artifacts or explicitly recorded NOT_RUN status;
- clear separation between unit tests, mocks/simulators, and real device/provider integration.

When the production subsystem does not exist, create the lab scaffold immediately and mark it scaffolded. Do not mark scaffolding as product test coverage or as passing. External services, paid accounts, proprietary hardware, or provider approvals must never become mandatory costs for CINEBEAT testing. Use deterministic fakes and simulators for baseline CI, and label real integration tests separately. For GitHub-hosted Linux Android emulator jobs without KVM, explicitly enable the emulator's QEMU TCG software CPU fallback (for example, `ANDROID_I_WANT_MY_TCG=yes`) and use a measured, bounded boot timeout; never assume `-accel off` alone is supported. A boot-complete signal alone is insufficient: verify ADB shell responsiveness and that Gradle detects the expected API level before treating instrumentation as started. Historical emulator provisioning failures (including run #194) remain recorded below as history; current exact-commit evidence is in the 2026-12-18 checkpoint. Inspect the exported Room schema from the same build and commit the generated schema file under `android/app/schemas`; do not hand-author generated schema output.

Canonical inventory: [tests/labs/README.md](../tests/labs/README.md) and [manifest.json](../tests/labs/manifest.json). Validate it from repository root:

```sh
python3 tests/labs/validate_manifest.py
```

## Current twelve testing labs

- Partial executable coverage: repository/build, contracts/schema, database persistence/recovery, and native DSP.
- Historical Room v1-to-v2 migration evidence from run #242 is not evidence for later commits. Exact source HEAD `312fe024728712dbe10ce72e078aa72f44cf483a` subsequently passed GitHub Actions 5/5 jobs, including Android JVM 40/40 and API 36 connected instrumentation 44/44; CircleCI passed 6/6 contexts. The current docs-only HEAD `741b3759031eb0890b0e6844e0402999c464395a` has a separate CI run still in progress at the latest observation. Wider LAB-03/LAB-04 recovery and physical-device/provider gates remain pending; see the exact-HEAD checkpoint below.
- Scaffolded product coverage: playback lifecycle, timeline editing, lyrics timing, visual effects, render output, offline/resource recovery, and security/accessibility/performance/platform compatibility.

A scaffolded lab is an explicit gap, not a successful test.

## CI provider coverage boundaries

The two CI providers do not execute identical Android scopes. Read the checked-in workflow files before interpreting a red or green status:

- CircleCI `.circleci/config.yml`: the Android job installs the configured Android compile SDK, then runs `:app:assembleDebug :app:testDebugUnitTest`. It does not start an emulator or run Room instrumentation tests. The separate `project-interchange-verify` job runs only after the Android job succeeds.
- GitHub Actions `.github/workflows/ci.yml`: the Android job runs the same assemble/unit-test commands, verifies project interchange, and then runs `:app:connectedDebugAndroidTest` on an API 36 Google APIs emulator.

Consequences:

- A CircleCI Android failure must be diagnosed from the first failing command in that CircleCI job; it is not evidence of an emulator or Room instrumentation failure.
- A successful CircleCI Android job does not prove Room instrumentation passed.
- Room instrumentation is verified only by inspecting the GitHub Actions emulator step and its JUnit/report artifacts for the exact commit.
- Report build/unit-test, interchange, and instrumentation results separately. Never collapse these different scopes into one generic "Android tests passed" claim.

## Android instrumentation timeout policy

The GitHub Actions Android job has a 60-minute job timeout, and the emulator-backed Room instrumentation step has a 40-minute step timeout. Before launching the emulator, the workflow applies the upstream-recommended udev rule to make `/dev/kvm` accessible to the runner. If KVM is absent or remains inaccessible, the step warns and the emulator may fall back to TCG through `ANDROID_I_WANT_MY_TCG=yes`. A timeout or missing compatible device is a failed/incomplete validation, never a passing test result. Preserve emulator boot diagnostics and JUnit artifacts whenever the workflow reaches its artifact-upload step. Reference: [android-emulator-runner Linux hardware acceleration guidance](https://github.com/ReactiveCircus/android-emulator-runner#running-hardware-accelerated-emulators-on-linux-runners).

Historical failure (2026-12-18): GitHub Actions run [#219](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50107541007) on `9336ccc7cac8f621392dbdd0d31460c198882182` completed FAILURE. Its assemble, JVM unit-test, and Android/Desktop interchange step passed. The emulator reported inaccessible KVM and `adb: device offline`; connected-test JUnit recorded `No compatible devices connected`, so Room assertions did not execute. The workflow subsequently gained the KVM permission rule and software-emulation fallback. This historical failure is superseded for current HEAD by the exact-commit success evidence below.

## LAB-04 media metadata validation

LAB-04 includes deterministic JVM tests for metadata policy and bounded copying, Android content-URI importer and app-private storage implementations, a Room-backed import state machine, startup cleanup recovery, and instrumentation tests for importer lifecycle. Historical GitHub Actions run #242 passed 23 connected instrumentation tests and verified Room migration/schema parity on its own commit; it does not validate later SAF picker or decoder changes. The decoder implementation now feeds the selected track until decoder output EOS, requires input EOS plus non-empty decoded payload, and fails closed after a five-minute wall-clock deadline. GitHub Actions run #249 attempt 2 booted the API 36 emulator and executed 29 instrumentation cases: 27 passed, while `ProjectAudioImportCoordinatorTest` failed at class initialization because one JUnit test method returned Boolean instead of void. The test method was changed to a block-bodied Unit-returning method in commit `f60e89fa4d9d64d3cb0f9725de64355f3c7067f1`; rerun on that exact commit is pending. Instrumentation coverage now includes an AAC fixture generated through the platform encoder, valid-file decode-through-EOS, truncated-container rejection, and an injected one-millisecond decoder deadline. These tests are committed but their execution on this exact SHA is pending. Malformed/hostile media fixtures, real-provider/device checks, and low-storage/process-death recovery remain open. Strategy B copies bytes into app-private storage and intentionally does not retain a persisted SAF URI grant.

## Security requirements

- Validate all external inputs at boundaries.
- Treat imported media and project files as untrusted.
- Prevent path traversal and archive extraction outside approved locations.
- Bound file sizes, decoded dimensions, durations, and processing queues.
- Never log private media paths, credentials, or user content unnecessarily.
- Keep secrets and signing material out of Git.
- Review third-party binaries, models, codecs, and licenses before distribution.

## Performance requirements

Establish baselines on representative low-, mid-, and high-tier devices before setting numeric performance targets. Avoid arbitrary targets without measurements. Profile CPU, memory, thermal throttling, storage I/O, and battery impact for long media operations.

## Release gate

A release candidate requires passing CI, documented manual test evidence, dependency/license review, known-issues disclosure, and verified export playback. Unsupported hardware or formats must fail safely with actionable feedback.


## Observed failure — GitHub Actions run #221

GitHub Actions run [#221](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50112196588) on commit `723ce23800adc06033bfb2377a9dd60e6f1f9c3c` completed with FAILURE. The Android assemble/unit/interchange step passed; the KVM permission step completed but emitted a warning that `/dev/kvm` remained inaccessible; the emulator used the TCG software fallback and booted; and `:app:connectedDebugAndroidTest` was invoked. The Room instrumentation runner then failed during JUnit test-class initialization, before any test assertion executed:

```text
InvalidTestClassError:
Method mismatchedDatabaseMetadataFailsClosed() should be void
```

The Kotlin test method used an expression body whose final expression was generic `assertThrows`, causing the generated JVM method to return the exception rather than `void`. The test was changed to a block-bodied method that invokes `runBlocking` internally, ensuring the JUnit 4 test method returns Unit/void. This is a test declaration defect, not a Room repository assertion failure or emulator provisioning failure.

The run #221 artifact (`android-unit-test-reports`, artifact ID `17144615433`, SHA-256 `8ca1e8bed67b93c0ec4bd64cd51ab4377ec2781a5076a53586ecb4ec0a49f3c9`) contains one instrumentation initialization error and no executed Room assertions. Its five JVM suites passed 31 tests with zero failures. CircleCI statuses on this commit reported all six contexts SUCCESS, but CircleCI does not run emulator-backed Room instrumentation; that green status does not override the GitHub Actions instrumentation failure.

The test declaration fix was validated by GitHub Actions run #241 on its exact commit; run #242 then validated the schema-v2 branch HEAD. LAB-03 remains `partial` for backup/restore and real-device recovery gaps, not for the Room migration or current-HEAD instrumentation gate.

## Observed Android plugin-resolution failure — GitHub Actions run #237

GitHub Actions run [#237](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50123539588) on commit `9df6535255ae584e5328a8f278e329d4250283dc` completed FAILURE before Android compilation. The Gradle error at `android/build.gradle.kts:1` could not resolve the plugin marker `org.jetbrains.kotlin.plugin.compose:org.jetbrains.kotlin.plugin.compose.gradle.plugin:2.4.10` from the configured plugin repositories. This is a plugin-resolution failure, not a Kotlin source/test or Room migration failure; emulator setup and Room instrumentation were skipped. The Compose plugin version `2.4.10` is published, and the official implementation artifact is `org.jetbrains.kotlin:compose-compiler-gradle-plugin:2.4.10` (verified against Gradle Plugin Portal and Maven Central metadata). The settings plugin resolution strategy now maps this plugin ID directly to that official implementation module while retaining the existing repository order. Revalidate on the exact patched commit; only then continue to instrumentation/schema-v2 gates. CircleCI's Android check on the prior SHA also reported FAILURE; its job scope is assemble + JVM unit tests only, not emulator instrumentation.


## Exact-commit CI evidence — 2026-12-18

Current working branch: `work/cinebeat-foundation`  
Exact HEAD: `698fdcc5fdf535e8da5811099bee325265afc61a`  
GitHub Actions: [run #242](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50126084359) — SUCCESS, 5/5 jobs.  
CircleCI: [workflow](https://app.circleci.com/workflow/2fece1b9-fed3-4531-8895-d8b38ff25f88) — six commit status contexts SUCCESS (test-lab-catalog, publishing-contract, desktop, android, native-audio, project-interchange-verify).

GitHub Actions Android job #242 completed assemble, JVM unit tests, Android/Desktop interchange, and API 36 emulator instrumentation. Its JUnit artifact (ID `17150253765`, SHA-256 `b9d6e340a5559b922c50cc838f9fb08e1f259e7d593a1e0a71e384f40a116605`) contains 38 JVM tests and 23 connected instrumentation tests, all with zero failures, errors, or skips. Instrumentation breakdown: RoomProjectRepositoryTest 19/19, AppPrivateMediaStoreTest 3/3, AndroidAudioDecoderValidatorTest 1/1. The Room migration test `migrationFromV1PreservesProjectRowsAndCanonicalJson` passed.

The artifact's generated Room schema v2 is 5,104 bytes and has identity hash `5484521e9b8724993a489653aa47db5b`. Its Git blob SHA is `d2245a98a02ab125d02a7bd189ba4c1f1b6808a1`, identical to the committed `android/app/schemas/com.cinebeat.android.data.persistence.CinebeatDatabase/2.json` blob; this establishes byte-for-byte artifact/repository parity.

Coverage boundary remains important: CircleCI Android validates assemble and JVM unit tests; GitHub Actions is the provider that runs emulator-backed instrumentation. CircleCI's six green contexts and GitHub Actions' 5/5 green jobs are independent evidence. LAB-03 and LAB-04 remain `partial` because their broader recovery, picker, hostile-input, and full-stream requirements are not complete. No source-code change, merge, or release was made in this CI verification unit.


## Android project lifecycle compile regression — GitHub Actions run #246

GitHub Actions run [#246](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50129161679) on commit `dbf8f6b0ad98f62671447ede1d8ee1dd37b856bc` completed FAILURE. Publishing Contract v1 tests, Test Lab Catalog validation, Desktop typecheck/production build, and Native DSP tests passed. Android failed at `:app:compileDebugKotlin` before unit or instrumentation tests executed. The compiler diagnostic was `MainActivity.kt:12:43 Cannot access 'val RowColumnParentData?.weight: Float': it is internal in file.` Root cause: an explicit import of the Compose `weight` scope extension, which is exposed through RowScope/ColumnScope and must not be imported as a top-level symbol. The invalid import was removed in follow-up commit `39134ead018e4476639b7f489fd6a0550e75d08e`; that exact commit's Android build and tests must be observed before promotion. CircleCI's Android status was still pending when inspected; its other four contexts were success.


## Exact-HEAD Android instrumentation compile failure — 2026-12-18

GitHub Actions run [#257](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50135205112) on `00de03ca5021edce7939c0d341a82f1abea594a9` completed FAILURE. Android assemble, JVM unit tests, and Android/Desktop interchange completed successfully; the emulator booted and the connected instrumentation step started. Compilation then failed at `AndroidAudioDecoderValidatorTest.kt:55:18` with `Unresolved reference 'setLength'`. The test attempted to call `setLength` on `java.io.File`, which has no such method. This is an instrumentation test-source compilation defect; no connected instrumentation assertions ran on this SHA. Desktop, Native DSP, Publishing Contract v1, and Test Lab Catalog jobs passed.

CircleCI commit statuses for this exact SHA report all six contexts SUCCESS (publishing-contract, test-lab-catalog, desktop, android, native-audio, project-interchange-verify). CircleCI Android runs assemble plus JVM unit tests and does not compile/run Android instrumentation sources; its green status does not contradict the GitHub Actions failure.

The focused correction uses `java.io.RandomAccessFile(file, "rw").use { it.setLength(...) }` to truncate the fixture through the API that owns the file-length mutation. Re-run exact-commit GitHub Actions to validate instrumentation compilation and execute the valid AAC, truncated-container, and timeout cases. LAB-04 remains partial; malformed/hostile media corpus, manual SAF provider/device validation, and low-storage/process-death recovery remain open.


## Exact-HEAD Android instrumentation failure and corrective patch — 2026-12-18

GitHub Actions run [#258](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50187360485) on `723b299c9495e0a353dafe0ecafadab677de106b` completed FAILURE. The Android build, JVM tests, and Android/Desktop interchange step passed; connected instrumentation executed 33 tests and reported 2 failures (31 passed, 0 skipped):

- `RoomProjectRepositoryTest.recoveryDeletesUnreferencedCleanupPendingFileAndRegistryRow` failed during `AppPrivateMediaStore` construction at `AppPrivateMediaStore.kt:20`. Source inspection found a startup/test initialization race: `exists() || mkdirs()` can fail if another caller creates the directory after the existence check, because the losing `mkdirs()` call returns false even though the directory is now valid. The constructor now attempts creation when absent and then verifies `isDirectory`, making concurrent initialization idempotent. Patch commit: `b9b8dabd4f34832092dbd1ef71a8527586d585a6`.
- `AndroidAudioDecoderValidatorTest.rejectsTruncatedAudioContainer` failed because truncating the generated MP4/AAC fixture to half its length still left a decodable container on the API 36 emulator. The test now truncates to one byte, ensuring the fixture cannot retain a valid container/sample table. Patch commit: `129fa7fb87606f17c44e935a101e5d966ddf0e0d`.

CircleCI reported all six contexts SUCCESS for the pre-patch SHA; its Android job does not run emulator instrumentation, so it does not override the GitHub Actions result. The two corrective commits are implemented but their exact-commit validation is pending. Do not mark LAB-04 instrumentation as passing until the next GitHub Actions JUnit artifact is inspected. Manual SAF/provider validation, hostile-media corpus, and low-storage/process-death recovery remain open.

## Exact-HEAD media recovery validation — 2026-12-18

GitHub Actions run [#50189420420](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50189420420) on `a0ae35d9613464feb57f976e0da0b5d35d8b92cd` completed SUCCESS: all five jobs passed. The downloaded Android JUnit artifact confirms 38/38 JVM unit tests and 33/33 API 36 connected instrumentation tests passed (zero failures, errors, or skips). All six observed CircleCI contexts also reported SUCCESS on that SHA. This verifies the run #258 fixes (`b9b8dab` and `129fa7f`) on that exact commit.

Commit `d48aa5db0885fc2b08737f884ad3f0ee32e8adda` adds two further LAB-04 recovery regression tests: failed file deletion retains the cleanup-pending row for retry, and recovery is idempotent when the file is already absent. These tests are IMPLEMENTED_NOT_VERIFIED pending CI on the new commit. Local test execution remains NOT_RUN. Keep LAB-04 PARTIAL; hostile-media corpus, SAF provider/device validation, low-storage/process-death recovery, and Desktop media lifecycle remain open.


## Exact-HEAD CI verification checkpoint — 2026-12-18

GitHub Actions run [#50204601738](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50204601738) completed SUCCESS on exact HEAD `5c68b6e34b36a92ff7e7eed244f46137457f0a73` (five of five jobs passed). CircleCI reported all six contexts SUCCESS on the same commit, including Android and Project Interchange Verify.

The Android artifact `android-unit-test-reports` (artifact ID `17185903014`) was downloaded and inspected. JVM unit tests: 38/38 passed, zero failures/errors/skips. API 36 connected instrumentation: 35/35 passed, zero failures/errors/skips. The report explicitly contains and passes `recoveryRetainsCleanupPendingRowWhenFileDeletionFails` and `recoveryIsIdempotentWhenCleanupFileIsAlreadyMissing`. This exact HEAD is four commits ahead of LAB-04 test commit `d48aa5db0885fc2b08737f884ad3f0ee32e8adda`, with no intervening changes to the tested Android source/test files; the comparison shows only documentation and manifest files changed. Therefore both LAB-04 recovery regression tests are VERIFIED on this tested tree. Artifact SHA-256: `454604ca5d016844e53512fbdaba445b47cf078e53037418fad6eae5faa11fd8`.

This checkpoint verifies CI on the stated commit only. It does not close LAB-04: malformed/hostile media corpus, manual SAF/provider/device validation, low-storage/process-death recovery, and Desktop media lifecycle remain open.


## LAB-01 supply-chain controls — initial implementation

- Both GitHub Actions workflows pin their action references to full 40-character commit SHAs. Version comments remain for human review. This reduces mutable-tag risk but does not replace upstream release review when updating pins.
- `android/gradle/wrapper/gradle-wrapper.properties` pins the Gradle 9.6.0 binary distribution SHA-256 from Gradle's official release checksum listing. `gradle/actions/setup-gradle` v4+ includes Wrapper JAR validation; keep that action step enabled and inspect its result on the exact commit.
- Desktop CI runs `npm audit --audit-level=high` after `npm ci`. The explicit policy is to fail on high or critical known advisories; low/moderate findings remain visible in the audit output and require review, but do not fail this gate. Do not run `npm audit fix` automatically in CI. A remediation must update the manifest and lockfile in a reviewed change.
- Desktop CI generates a CycloneDX dependency SBOM using the npm CLI bundled with Node.js 22.12.0 and retains `desktop.cdx.json` as a CI artifact. The artifact is scoped to the Desktop npm dependency graph and is not a complete CINEBEAT SBOM.
- Current audit/SBOM commands are configured in both GitHub Actions and CircleCI. Their execution result is NOT_VERIFIED until the exact commit completes both providers and the artifacts are inspected.
- Remaining LAB-01 controls: CircleCI image pinning/exception register, Android/Gradle SBOM, clean-room reproducibility, explicit exception lifecycle for accepted advisories, and provenance/attestation.


### Immutable action-reference regression guard

The LAB-01 script scripts/ci/validate_action_pins.py scans every top-level .yml/.yaml workflow in .github/workflows/ and fails when an external uses reference is not a full 40-character lowercase commit SHA. Local ./... actions are intentionally exempt. It is wired into both GitHub Actions and CircleCI Test Lab Catalog jobs. Do not claim it passed until the exact commit's job completes.


## Exact-HEAD CI verification checkpoint — 2026-12-18

GitHub Actions run [#50206622937](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50206622937) completed SUCCESS on exact branch HEAD `5395459cd2c533313b9f8c49a7bb9845d729886b`: all five jobs passed. The Android artifact `android-unit-test-reports` (ID `17186407218`, SHA-256 `c4aa8fb38e71d2f060dfc599d4bf877d87bdca50059f5093e71cbb0b7dd8c6f6`) was inspected: 38/38 JVM unit tests and 35/35 API 36 connected instrumentation tests passed, with zero failures, errors, or skips. Both LAB-04 cleanup retry/idempotency tests passed.

CircleCI reported all six contexts SUCCESS on the same SHA: publishing-contract, test-lab-catalog, desktop, android, native-audio, and project-interchange-verify. CircleCI status evidence is available at [workflow c8276485](https://app.circleci.com/workflow/c8276485-2ac3-4ffe-bd66-462606f28fb1).

The GitHub Actions Desktop job completed dependency installation, CycloneDX SBOM generation, `npm audit --audit-level=high`, Desktop tests/build, and SBOM upload successfully. Artifact `desktop-dependency-sbom-5395459cd2c533313b9f8c49a7bb9845d729886b` (ID `17186626174`, retained until 2027-01-17) was downloaded and inspected: valid CycloneDX 1.5 JSON, 27 components, 28 dependency records; inner file SHA-256 `c30c58e29c08540e713c5b28073d09318fea9f8143fed18523fca9fdc8a63a20`. This is Desktop/npm scope only, not a repository-wide SBOM.

The action-pin regression guard step completed SUCCESS in both GitHub Actions and CircleCI Test Lab Catalog. The Gradle setup action step also completed SUCCESS. This checkpoint verifies the exact SHA above; subsequent documentation commits require their own CI result. LAB-01 remains PARTIAL: CircleCI Docker image immutability, machine-image exception documentation, Android/Gradle SBOM, clean-room reproducibility, advisory exception lifecycle, full dependency provenance, independent Wrapper JAR checksum comparison, and verifiable provenance/attestation remain open. CircleCI job logs/artifacts were not independently inspected because no CircleCI connector is exposed in this session.


## CircleCI executor image review and exception register — 2026-12-18

### Android machine executor exception

`.circleci/config.yml` uses the CircleCI-managed machine executor image `android:default` with resource class `medium`. This is not a Docker image reference: Docker digest pinning does not apply to this executor image. CircleCI documents `default` as the stable Gen1 Android machine-image tag and updates it quarterly; `current` is the Gen2 stable tag. Keep Gen1 `android:default` as a reviewed exception for now because changing generations/resource classes would change the CI environment and is not justified by a compatibility assessment. Mitigations: record this exception, retain explicit Java/SDK checks, install the compile SDK explicitly, and review the CircleCI Android image release notes quarterly and on security advisories. Do not switch to Gen2 as a supply-chain-only change.

### Docker executor image digest status

Docker executor references remain `cimg/python:3.12`, `cimg/node:22.12.0`, and `cimg/base:current`. CircleCI supports digest references for Docker executors. However, exact full digests for the exact currently configured image tags were not verified from the CircleCI job's `Spin up environment` logs in this session. Public Docker Hub listings show newer/different image versions and do not prove which image digest the existing jobs actually pulled. Do not substitute a digest for another tag/version or infer an index digest from a short manifest prefix. Pin each Docker image only after capturing and verifying its full digest from the corresponding CircleCI job log, then validate all affected jobs.

### CI evidence boundary

The pipeline on documentation commit `74393f4b6337f16fd10f506fbb1694af86f6e588` reports CircleCI SUCCESS for publishing-contract, test-lab-catalog, native-audio, and desktop; CircleCI Android reports FAILURE at [job dd51f75c](https://app.circleci.com/workflow/e1338ba6-8207-4834-ba07-cb277e54fb82/job/dd51f75c-1bdf-4d72-bcb9-cbc5450f5023). The CircleCI UI/log endpoint is not accessible through the connected tools in this session, so the failing command and root cause are NOT_VERIFIED. GitHub Actions run #50210790005 had four jobs SUCCESS and Android still IN_PROGRESS at the last observation. Do not attribute this CircleCI failure to Android source code without the first failing log command.

References: [CircleCI Android image update policy](https://circleci.com/docs/guides/execute/android-images-support-policy/); [CircleCI Docker executor image/digest guidance](https://circleci.com/docs/guides/server/execute/using-docker/); [CircleCI configuration reference](https://circleci.com/docs/reference/configuration-reference/).


## LAB-01 — Gradle distribution checksum verification — 2026-12-18

The committed Android Wrapper configuration selects Gradle 9.6.0 binary distribution and records SHA-256 `bbaeb2fef8710818cf0e261201dab964c572f92b942812df0c3620d62a529a01`. This value was independently compared with Gradle's official release checksum listing and matches the published 9.6.0 binary-only ZIP checksum. The distribution checksum is VERIFIED. This does not independently verify the committed `android/gradle/wrapper/gradle-wrapper.jar` bytes: manual JAR SHA-256 comparison remains NOT_RUN. The Gradle setup action's Wrapper validation passed on exact CI checkpoint `5395459cd2c533313b9f8c49a7bb9845d729886b`; the wrapper files were unchanged on subsequent documentation-only commits through the currently audited branch checkpoint. Do not mark the manual JAR checksum task complete until the actual JAR digest is compared with Gradle's official published Wrapper JAR checksum.

References: [Gradle release checksums](https://gradle.org/release-checksums/); [Gradle build-tool security guidance](https://docs.gradle.org/current/userguide/securing_build_tool.html).


## Latest exact-commit CI and artifact inspection — 2026-12-18

Branch checkpoint: `1a69a392f83c52a8649783c620089241d1457639` on `work/cinebeat-foundation`.

GitHub Actions run [#50212143995](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50212143995) completed SUCCESS, all five jobs passed:
- Android debug build, JVM unit tests, and connected Room instrumentation tests.
- Desktop typecheck/build, npm audit, and CycloneDX SBOM generation.
- Native DSP tests.
- Test Lab Catalog, including immutable action-reference validation.
- Publishing Contract.

The Android report artifact (ID `17189107240`) was downloaded and parsed. JVM unit tests: 38/38 passed; API 36 connected instrumentation: 35/35 passed; zero failures, errors, or skips in both suites. The Android job log records `gradle/actions/setup-gradle` with `validate-wrappers: true`, followed by `All Gradle Wrapper jars are valid`. It identifies `android/gradle/wrapper/gradle-wrapper.jar` with SHA-256 `497c8c2a7e5031f6aa847f88104aa80a93532ec32ee17bdb8d1d2f67a194a9c7`, matching the official Gradle 9.6.0 Wrapper JAR checksum. Therefore the committed Wrapper JAR is VERIFIED by both the exact-run setup-gradle validation and comparison to Gradle's official release checksum listing. The configured Gradle 9.6.0 binary ZIP checksum also matches the official value `bbaeb2fef8710818cf0e261201dab964c572f92b942812df0c3620d62a529a01`.

The Desktop SBOM artifact (ID `17190220308`) was downloaded and inspected. Inner file `desktop.cdx.json`: CycloneDX 1.5 JSON, 27 components, 28 dependency records, all dependency references resolve to declared components/metadata. Inner file SHA-256: `64767eba6e0b143548b66eab2729ad43114515a74a81535134999925add60c75`. This confirms the Desktop/npm SBOM only; Android/Gradle and repository-wide SBOM coverage remain open.

CircleCI on the same commit reports SUCCESS for publishing-contract, test-lab-catalog, desktop, and native-audio; Android reports FAILURE at [job 90dc1989](https://app.circleci.com/workflow/738f2690-c70e-4702-a9cb-d8bfc701963d/job/90dc1989-aec5-4c6f-af3b-7783470043fe). No Project Interchange status was returned. The CircleCI first failing command and root cause remain NOT_VERIFIED because its job log is not available through the connected tools. The GitHub Actions pass does not override or explain the CircleCI failure.

The GitHub Actions Android log also emits a Node.js 20 deprecation warning for several pinned actions, which the runner currently forces to Node.js 24. This is a maintenance risk to track: review upstream action releases and update pins in a separate tested change; do not weaken full-SHA pinning.

LAB-01 remains PARTIAL: Android/Gradle SBOM, clean-room reproducibility, explicit advisory exception lifecycle, full dependency provenance, verifiable provenance/attestation, and CircleCI Docker digest pinning remain open. CircleCI managed `android:default` remains a reviewed machine-image exception, not a Docker digest candidate. LAB-04 also remains PARTIAL despite the two recovery regression tests passing; hostile-media corpus and manual/device lifecycle validation remain open.

## Exact-commit CI follow-up — 2026-12-18

Target documentation checkpoint: `328f6e6f58c64a432ee4088cac415cb7f08c5123`.

- GitHub Actions run [#50215042317](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50215042317) remains IN_PROGRESS at the latest poll. Native DSP, Test Lab Catalog, Desktop, and Publishing Contract are SUCCESS (4/4). Android debug build/unit/interchange step is still RUNNING; KVM and Room instrumentation steps have not started. Do not infer Android success or failure until the run completes.
- CircleCI reports SUCCESS for publishing-contract, test-lab-catalog, desktop, and native-audio; Android reports FAILURE at [job 78f85dbf](https://app.circleci.com/workflow/c04f2d98-38f2-4a07-9607-398faf98dc9d/job/78f85dbf-7fc9-4f53-b6f4-2474e18b9d81). The separate Project Interchange job has no reported status.
- CircleCI's job page/log endpoint is inaccessible through the currently connected tools. First failing command and root cause are NOT_VERIFIED. This CircleCI Android job does not run emulator or Room instrumentation; do not attribute this failure to those tests and do not modify the executor or Android source without command-level evidence.
- GitHub Actions Android job steps confirm setup-android and setup-gradle completed; the assemble/unit/interchange step is still in progress. Attempting to fetch the live job log returned a temporary BlobNotFound response, so no command output was inferred from it.

### Android/Gradle SBOM investigation

- Repository baseline: Gradle Wrapper 9.6.0, Android Gradle Plugin 9.5.3, Java 17, and a single Android application subproject. `android/app/build.gradle.kts` currently declares application dependencies; plugin versions are in `android/build.gradle.kts`.
- The official CycloneDX Gradle plugin documentation states the 3.x line requires Gradle 8.4 or newer and produces direct per-project plus aggregate CycloneDX SBOMs. Plugin Portal currently lists 3.6.1. This satisfies the documented Gradle-version floor for the repository's Gradle 9.6.0, but compatibility with this exact AGP/Kotlin/KSP/Room combination has NOT_RUN and is NOT_VERIFIED.
- Candidate for a controlled experiment only: `org.cyclonedx.bom` 3.6.1, applied at the Android root and invoked in CI after dependency resolution. Do not merge/apply it until a separate branch proves Gradle configuration, Android variant resolution, output validity, and no regression to existing jobs.
- Gradle dependency locking is a separate reproducibility control; it should be enabled for the relevant resolvable configurations and lockfiles generated from actual resolution. Do not hand-author lockfiles or confuse locking with dependency checksum verification.

References: [CycloneDX Gradle plugin](https://github.com/CycloneDX/cyclonedx-gradle-plugin), [Gradle dependency locking](https://docs.gradle.org/current/userguide/dependency_locking.html), [Android Gradle Plugin compatibility table](https://developer.android.com/build/releases/about-agp).

## CI status snapshot — commit 53409ec047cb47a21ee57e809f079b49e40ff330 — 2026-12-18

- GitHub Actions run [#50215450055](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50215450055): Test Lab Catalog, Native DSP, Publishing Contract, and Desktop completed SUCCESS (4/4). Android remained IN_PROGRESS at `gradle/actions/setup-gradle`; no failed step was reported. KVM and Room instrumentation had not started. The live job-log endpoint returned `BlobNotFound`; detailed output is unavailable, so the delay cause is NOT_VERIFIED.
- CircleCI statuses at the same commit: publishing-contract, test-lab-catalog, desktop, and native-audio SUCCESS (4/4); Android PENDING. No CircleCI Android command output was available. The previous checkpoint's Android failure cannot be assumed to repeat.
- No source or CI configuration changes were made. Local build/test remains NOT_RUN.



## CircleCI Android failure follow-up — 2026-12-18

Exact commit: `53409ec047cb47a21ee57e809f079b49e40ff330`. CircleCI reports `ci/circleci: android` as FAILURE; the other four observed contexts (publishing-contract, test-lab-catalog, desktop, native-audio) are SUCCESS. The failing job is [Android](https://app.circleci.com/workflow/627cdb0e-d431-462c-bfb4-6521946b0c79/job/56cf1c36-d370-4643-9833-db399eb1b19c). Its checked-in scope is limited to Java/SDK verification, Android SDK installation, then `./android/gradlew -p android --no-daemon :app:assembleDebug :app:testDebugUnitTest`; CircleCI does not run emulator-backed Room instrumentation. The CircleCI job page and logs are inaccessible from the current execution environment, and no CircleCI API credentials/tool are connected. Therefore the first failing step/command and root cause are **NOT_VERIFIED**. Do not infer an Android source, SDK, dependency, or test defect and do not patch configuration without the first failing command. GitHub Actions run #50215450055 remains IN_PROGRESS at the Android assemble/unit/interchange step at this observation; KVM and Room instrumentation have not started. The four non-Android GitHub Actions jobs are SUCCESS. Local build/test: NOT_RUN.


## CircleCI Android SDK provisioning diagnostics — 2026-12-18

A diagnostic-only CircleCI change was committed as `7db877576dffe3f75d34286a798da88d62120952`. The Android job now prints the SDK Manager version and matching installed/available Android 37 platform package entries before installation, and invokes the existing package installation with `--verbose`. The requested package remains `platforms;android-37.2`; no SDK version, executor, application source, dependency, or build target was changed. This is an evidence-collection patch, not a root-cause fix. CircleCI failure cause remains NOT_VERIFIED until the new job's step output is inspected. GitHub Actions run #50215823443 has passed SDK setup and Gradle setup, but its assemble/unit/interchange step is still IN_PROGRESS; KVM and Room instrumentation remain pending at this observation. Local build/test NOT_RUN.


## CircleCI Android diagnostic follow-up — 2026-12-18

The diagnostic-only CircleCI SDK patch at commit `7db877576dffe3f75d34286a798da88d62120952` did not restore the Android check: CircleCI Android reports FAILURE at [job bff2f878](https://app.circleci.com/workflow/20809bd0-3b26-4a4f-9bcf-65edc943f9cf/job/bff2f878-83e5-4698-a64b-0f05d221f6d9). The subsequent documentation checkpoint `9b277150671522dbf06b165a77ea5eed52370b3c` also reports CircleCI Android FAILURE at [job 14ea28fb](https://app.circleci.com/workflow/e4185b8b-463d-4928-b600-6a824d862b0d/job/14ea28fb-9310-4048-82d3-5764177cda36). Four other CircleCI contexts are SUCCESS on both commits.

The added SDK Manager version/package-availability diagnostics and verbose install output are intended to expose provisioning details, but the job-level status alone does not identify the failed step. CircleCI job logs remain inaccessible through the connected tools; first failing command and root cause remain NOT_VERIFIED. Do not conclude that the SDK package install itself failed and do not change executor, SDK target, dependencies, or Android source without the first failing command.

GitHub Actions run [#50216175525](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50216175525): Publishing Contract, Native DSP, Desktop, and Test Lab Catalog SUCCESS (4/4); Android assemble/unit/interchange remains IN_PROGRESS at latest poll, with KVM and Room instrumentation pending. The live job-log fetch returned BlobNotFound, which is not a build result. Local build/test NOT_RUN. No Android source change or speculative CI fix was made.

## Exact-HEAD CI snapshot — 2026-12-18

Target branch: `work/cinebeat-foundation`  
Exact HEAD at observation: `1bb7b7ed339e4824fe31a40edc0ca8155c0b1e13`.

- CircleCI workflow [8e8c2137-5331-4eee-b860-54aa00bf9773](https://app.circleci.com/workflow/8e8c2137-5331-4eee-b860-54aa00bf9773): publishing-contract, test-lab-catalog, desktop, and native-audio report SUCCESS. Android reports FAILURE at [job 022382e0](https://app.circleci.com/workflow/8e8c2137-5331-4eee-b860-54aa00bf9773/job/022382e0-41f9-4a5e-8d9d-1dc35a258b9a). Project Interchange has no returned status; because it requires Android, do not count it as passed.
- CircleCI job logs are inaccessible through the connected tools in this session; no CircleCI connector/API tool is exposed. The first failing step/command and root cause remain NOT_VERIFIED. The job-level FAILURE alone does not establish an SDK package, executor, Gradle, source, or test defect. Do not patch Android source or CircleCI configuration until command-level evidence is available.
- GitHub Actions run [#50216463654](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50216463654) is IN_PROGRESS at the latest poll. Native DSP, Desktop typecheck/production build, Test Lab Catalog, and Publishing Contract are SUCCESS (4/4). Android setup and Desktop-generated interchange preparation completed; the assemble/unit/interchange step is IN_PROGRESS. KVM and Room instrumentation have not started. Fetching the live GitHub Android job log returned BlobNotFound; no command result was inferred.
- No application source, build configuration, or CI configuration was changed in this observation. Local build/test NOT_RUN.
- Required next evidence: CircleCI Android job's first failing step and complete relevant output; then classify deterministic versus transient failure before any corrective patch. Independently poll GitHub Actions run #50216463654 and inspect its final Android/JUnit artifacts for this exact SHA.


## Exact-HEAD CI status update — 2026-12-18

Observed branch: `work/cinebeat-foundation`. Exact HEAD: `3638c8ce001c69723fe113a641af6d8cdd9a84c3`.

- CircleCI workflow [e70f2793-e457-44f1-b3c9-035014bdb7aa](https://app.circleci.com/workflow/e70f2793-e457-44f1-b3c9-035014bdb7aa): publishing-contract, test-lab-catalog, desktop, and native-audio SUCCESS; Android FAILURE at [job 117e2a3f](https://app.circleci.com/workflow/e70f2793-e457-44f1-b3c9-035014bdb7aa/job/117e2a3f-e432-4f12-b1f8-b0928c2bd9a2). Project Interchange has no returned status. No CircleCI connector/API tool is exposed in this session, and the job page/logs remain inaccessible; first failing step/command and root cause are NOT_VERIFIED. CircleCI Android's checked-in job scope is assembleDebug plus testDebugUnitTest, not emulator-backed Room instrumentation.
- GitHub Actions run [#323](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50216790289) remains IN_PROGRESS at latest poll. Test Lab Catalog, Publishing Contract, Native DSP, and Desktop jobs SUCCESS (4/4). Android job #154874392273 is IN_PROGRESS at the assemble/unit/interchange step; KVM and Room instrumentation steps are pending. The live Android job-log fetch returned BlobNotFound, not a build result.
- Android Gradle configuration was inspected without modification: compile SDK 37.2, Java/JVM target 17, Gradle wrapper 9.6.0; Android app uses AGP 9.5.3, Kotlin Compose plugin 2.4.10, KSP 2.3.15, and Room plugin/dependencies 2.8.5. These versions are recorded as configuration facts, not as a diagnosed incompatibility.
- No application source or CI configuration patch was made. Local build/test NOT_RUN. No root cause is inferred from job-level CircleCI FAILURE.
- Next required evidence: CircleCI Android first failing command and relevant step output; independently poll GitHub Actions run #323 to completion and inspect Android test reports/artifacts. Do not make speculative SDK, executor, dependency, Gradle, or source changes.


## Android CI progress checkpoint — 2026-12-18

Observed while branch HEAD was `ff5212068375192a2fc87def970ee909c7294e5d` (branch `work/cinebeat-foundation`):

- GitHub Actions run [#323](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50216790289), SHA `3638c8ce001c69723fe113a641af6d8cdd9a84c3`: Android setup, desktop interchange fixture preparation, and the combined Android assemble + JVM unit tests + Android/Desktop interchange step all SUCCESS. KVM enablement SUCCESS. Room persistence instrumentation remains IN_PROGRESS; Android job/run not complete. Job logs still return BlobNotFound, so instrumentation result details are unavailable.
- GitHub Actions run [#325](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50217148042), exact current branch SHA `ff5212068375192a2fc87def970ee909c7294e5d`: Test Lab Catalog, Publishing Contract, Desktop, and Native DSP SUCCESS; Android job IN_PROGRESS at assemble/unit/interchange; Room instrumentation and report upload pending.
- CircleCI statuses on SHA `3638c8ce001c69723fe113af6d8cdd9a84c3` remain four SUCCESS and Android FAILURE. On current SHA `ff5212068375192a2fc87def970ee909c7294e5d`, CircleCI Android is PENDING while the new workflow starts; other four gates SUCCESS. The prior failure's first failing command/root cause remains NOT_VERIFIED.
- No application source or CI configuration patch. Local build/test NOT_RUN. Do not treat the still-running Room instrumentation or newer Android job as pass/fail until completion.


## Exact-HEAD CI follow-up — 2026-12-18

Observed branch: `work/cinebeat-foundation`. Exact HEAD: `533e79c6411fceef0ca196ad7b0c6fdd4a695061`.

- CircleCI workflow [47c47783-582d-4616-97ef-a76e15a31a80](https://app.circleci.com/workflow/47c47783-582d-4616-97ef-a76e15a31a80): test-lab-catalog, publishing-contract, desktop, and native-audio SUCCESS; Android FAILURE at [job bf87449d](https://app.circleci.com/workflow/47c47783-582d-4616-97ef-a76e15a31a80/job/bf87449d-9c3b-4952-89b4-c1db8c55ba01). The CircleCI job page is inaccessible through available tools and no CircleCI connector/API is exposed. First failing step/command and root cause remain NOT_VERIFIED. CircleCI Android's checked-in scope is assembleDebug plus testDebugUnitTest; it does not run emulator-backed Room instrumentation.
- GitHub Actions run [#327](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50217370751), exact same SHA: Test Lab Catalog, Publishing Contract, Desktop, and Native DSP SUCCESS (4/4). Android job #154876323269 remains IN_PROGRESS at combined assemble, JVM unit-test, and Android/Desktop interchange step; KVM and Room instrumentation have not started. Android job logs return BlobNotFound, not a test result.
- Earlier GitHub Actions runs #323 (SHA `3638c8ce001c69723fe113af6d8cdd9a84c3`) and #325 (SHA `ff5212068375192a2fc87def970ee909c7294e5`) remain IN_PROGRESS at the latest poll, with Room persistence instrumentation IN_PROGRESS. Their run/job timestamps have not advanced since the previous observation; no final JUnit artifacts are available.
- CircleCI failure is therefore confirmed at current HEAD, but its failing command and root cause are still NOT_VERIFIED. Do not attribute it to Room instrumentation, emulator provisioning, SDK package installation, or a source defect without CircleCI step output.
- No application source or CI configuration patch was made. Local build/test NOT_RUN. Branch remains `work/cinebeat-foundation`; no merge or release.
- Next required evidence: CircleCI Android first failing command/step output, plus final GitHub Actions Android job and JUnit artifacts. No speculative source, SDK, executor, dependency, or Gradle changes.


## Exact-HEAD CI verification — 2026-12-18

Observed branch: `work/cinebeat-foundation`. Exact HEAD at observation: `d1efaf55b7331e9114b88c893eca0ca2055ccba5`.

- GitHub Actions run [#329](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50217649848) completed SUCCESS on this exact SHA. All five jobs passed: Android debug build/unit tests, Test Lab inventory, Desktop typecheck/production build, Publishing Contract v1, and Native DSP.
- Android job #154877255011 completed every step successfully, including assemble + JVM unit tests + Android/Desktop interchange, KVM enablement, Room persistence instrumentation, and test-report upload.
- Downloaded and inspected artifact `android-unit-test-reports` (artifact ID `17191409965`; SHA-256 `33b1fe32434475782565af5a0a5cb6320e49fc1a1e6b2560a9665ff2ca99db70`). JUnit XML confirms 38/38 JVM unit tests and 35/35 API 36 connected instrumentation tests passed; zero failures, errors, or skips. Instrumentation exit code is 0. This validates the Android tests represented by the report artifact on exact HEAD.
- CircleCI workflow [74418a67-be74-4ca7-9fee-f9e9540e9b15](https://app.circleci.com/workflow/74418a67-be74-4ca7-9fee-f9e9540e9b15): test-lab-catalog, publishing-contract, desktop, and native-audio SUCCESS; Android FAILURE at [job d9fad179](https://app.circleci.com/workflow/74418a67-be74-4ca7-9fee-f9e9540e9b15/job/d9fad179-2205-4482-884a-67e1c2d7d379). CircleCI job page/logs remain inaccessible through available tools; no CircleCI connector/API tool is exposed. First failing step/command and root cause remain NOT_VERIFIED. Do not infer that CircleCI's failure is an Android source defect or the same issue as any prior checkpoint.
- The exact-SHA GitHub Actions success does not override or explain the independent CircleCI Android failure. Keep the CircleCI diagnosis BLOCKED until command-level logs are available.
- No application source, Android build configuration, or CI configuration was changed. Local build/test NOT_RUN. No merge or release; `main` remains untouched.
- Next action: obtain the CircleCI Android job's first failed step and full relevant output, then compare its executor/environment/command with the passing GitHub Actions Android path before proposing a minimal patch.


## CircleCI Android recurrence — exact HEAD a54856b (2026-12-18)

- Branch `work/cinebeat-foundation`, exact SHA `a54856b6f3ae36607988fa201bcd870db0186dd0`.
- CircleCI workflow `d6fdf0bd-8e3c-4399-b5d9-de1290d5dfd5`: test-lab-catalog, publishing-contract, desktop, and native-audio SUCCESS; Android FAILURE at job `8b85ee0a-54a1-40b3-a258-f4a248603d8e`. Project Interchange Verify did not report a status because it depends on Android.
- CircleCI job URL: https://app.circleci.com/workflow/d6fdf0bd-8e3c-4399-b5d9-de1290d5dfd5/job/8b85ee0a-54a1-40b3-a258-f4a248603d8e . The page is not accessible through available web/connector tools. First failing step, command output, and root cause remain NOT_VERIFIED.
- GitHub Actions run [#331](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50218548081) is IN_PROGRESS on the same exact SHA. Non-Android jobs (Native DSP, Desktop, Test Lab Catalog, Publishing Contract) SUCCESS. Android assemble + JVM unit tests + Android/Desktop interchange SUCCESS; KVM setup SUCCESS; Room persistence instrumentation IN_PROGRESS at latest poll; report upload pending. No final result or JUnit artifact is available yet.
- Workflow comparison: CircleCI installs SDK via `sdkmanager --verbose --install "platforms;android-37.2" "platform-tools"` after a machine-image SDK diagnostic; GitHub Actions uses `android-actions/setup-android` to provision the same platform/tools. This is a configuration difference worth checking against the first failed CircleCI step, not proof of cause.
- No source or CI patch is justified without CircleCI step-level evidence. No application source or workflow change made. Local build/test NOT_RUN. No merge/release; `main` untouched.
- Next: obtain the CircleCI Android job's first failed step and compare SDK installation/runtime diagnostics against the passing GitHub Actions path. Keep the CircleCI root cause BLOCKED / NOT_VERIFIED until logs are available.


## Gradle Wrapper JAR upstream identity verification — 2026-12-18

- Repository file: `android/gradle/wrapper/gradle-wrapper.jar`, branch `work/cinebeat-foundation`, observed at source HEAD `ef8847a9a8824d40ae4930662a920deff9fb7f76`.
- Retrieved the repository JAR and the upstream Gradle repository file `gradle/wrapper/gradle-wrapper.jar` at the exact `v9.6.0` tag using base64 content. The byte strings are identical.
- Both Git blob IDs are identical: `b1b8ef56b44f16b14dc800fa8103a6d89abb526f`. Upstream reference: https://github.com/gradle/gradle/blob/v9.6.0/gradle/wrapper/gradle-wrapper.jar
- This independently establishes byte-for-byte identity with the official Gradle v9.6.0 source tag. The manifest's previously recorded SHA-256 `497c8c2a7e5031f6aa847f88104aa80a93532ec32ee17bdb8d1d2f67a194a9c7` remains the checksum evidence; this comparison does not replace checksum enforcement at runtime.
- No wrapper binary or build configuration was changed. No local Gradle execution was performed; runtime validation remains based on prior CI evidence, not this source comparison.
- LAB-01 supply-chain status remains PARTIAL: exact CircleCI Docker image digests, Android/Gradle SBOM, reproducibility/provenance coverage, and accessible CircleCI Android failure logs remain open.


## Android/Gradle SBOM metadata checkpoint — 2026-12-18

- The Android root build applies CycloneDX Gradle plugin `org.cyclonedx.bom` version `3.6.1`; GitHub Actions invokes `./gradlew --no-daemon cyclonedxBom` and uploads `android/build/reports/cyclonedx/bom.json`.
- On exact commit `f5c5725f1fc4b23f591da3dcc7155ba4b81891d8`, GitHub Actions run [#340](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50221206251) completed Android assemble/JVM tests/interchange, SBOM generation, and SBOM upload successfully. Artifact ID `17194325690` was downloaded and inspected: CycloneDX 1.6 JSON, 272 components, 273 dependency records; inner JSON SHA-256 `1a3479003bf596f934b828f9c8d862461ac383653d02a580a5c46ffd8e6fb67d`.
- Inspection found the root and app project versions as `unspecified`. The Android root Gradle build now sets all project versions to `0.1.0`, matching the current app `versionName`. This correction is implemented but remains NOT_VERIFIED until a new exact-commit SBOM artifact is generated and inspected.
- Android SBOM generation currently runs in GitHub Actions only. CircleCI does not yet generate an Android SBOM. CircleCI Android status for the inspected commit remains PENDING and its first failing step is NOT_VERIFIED because the CircleCI job logs are inaccessible through the connected tools in this session.
- This does not close LAB-01. Clean-room reproducibility, complete dependency provenance/attestation, advisory exception lifecycle, verified Docker executor image digests, and CircleCI Android diagnosis remain open.


## Exact-HEAD verification — Android SBOM and full CI — 2026-12-18

- Branch `work/cinebeat-foundation`, source commit `6d142f54b5519042058a197827096adc41cf7650`; GitHub Actions run [#345](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50222027201) completed SUCCESS (5/5 jobs).
- Android job completed successfully, including debug assembly, JVM unit tests, Android/Desktop interchange verification, CycloneDX SBOM generation/upload, KVM setup, Room persistence instrumentation, and test-report upload. Desktop, Native DSP, Publishing Contract, and Test Lab Inventory jobs also SUCCESS.
- Downloaded Android SBOM artifact ID `17194516650`, name `android-dependency-sbom-6d142f54b5519042058a197827096adc41cf7650`. Archive size 108,404 bytes; archive SHA-256 `82d50daba300c8fdff1f4c1fa213f0d8bc60d8fdb301c20163c381c90b08f8e0`. It contains `bom.json` (602,102 bytes), CycloneDX 1.6, 272 components, and 273 dependency records. Inner JSON SHA-256 `9be2caaf49c2cffef729c09627323897708fbb7369d525361769f80772787fc3`.
- Parsed JSON successfully and checked structural invariants: root metadata component `CINEBEAT-Android` version `0.1.0`; app component `CINEBEAT-Android/app` version `0.1.0`; zero components with missing or `unspecified` versions; unique component `bom-ref` values; dependency records use array-valued `dependsOn`. Full external CycloneDX JSON Schema validation was not run; do not claim schema-validator PASS.
- Downloaded Android test-report artifact ID `17194071957`, archive SHA-256 `fc14faa544d7edf683b6e5fe4eec71a676ab3570aae0c0561124aa18efa1166a`. JUnit XML confirms 38/38 JVM unit tests and 35/35 API 36 connected instrumentation tests passed, with zero failures, errors, or skips. Instrumentation exit-code file is `0`. Room persistence tests are included in the 35 connected tests.
- CircleCI combined status on this same SHA: all six contexts SUCCESS — publishing-contract, test-lab-catalog, desktop, native-audio, android, and project-interchange-verify. This confirms current pipeline success, but does not retroactively reveal the first failing command from earlier CircleCI failures; historical root-cause analysis remains NOT_VERIFIED.
- Android SBOM metadata correction is now VERIFIED on this exact HEAD. LAB-01 remains PARTIAL: CircleCI Docker image digest verification, clean-room reproducibility, complete dependency provenance/attestation, advisory exception lifecycle, and historical CircleCI Android root-cause evidence remain open. Android SBOM generation remains configured in GitHub Actions only, not CircleCI.
- No source/configuration changes were made in this verification checkpoint. No merge, release, or default-branch change.


## Current LAB-01 status correction — 2026-12-18

The later exact-HEAD verification section above supersedes earlier checkpoint summaries that listed Android/Gradle SBOM generation or component-version metadata as unverified. Android SBOM generation and component-version metadata correction are VERIFIED on source SHA `6d142f54b5519042058a197827096adc41cf7650` (GitHub Actions run [#345](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50222027201)); the artifact inspection is recorded above. This coverage is GitHub Actions only; CircleCI does not generate the Android SBOM.

LAB-01 remains PARTIAL. Outstanding controls are: (1) capture exact full digests for `cimg/python:3.12`, `cimg/node:22.12.0`, and `cimg/base:current` from the corresponding CircleCI job environment logs, then pin and validate; (2) document and validate a clean-room reproducible build; (3) complete dependency provenance/attestation; (4) define and exercise the advisory exception lifecycle; and (5) obtain historical CircleCI Android first-failure command output to establish root cause. CircleCI Android machine image `android:default` remains a reviewed machine-image exception, not a Docker digest candidate.

Latest observed documentation HEAD `216370c3510cb08f65e939d838262e76db4c71a6`: GitHub Actions run #348 has four of five jobs SUCCESS with Android still IN_PROGRESS; CircleCI has four SUCCESS contexts and Android PENDING. Do not mark this HEAD fully green until both providers report final results.


## Exact-HEAD CI reconciliation — 2026-12-18 — e1af921

- Branch: `work/cinebeat-foundation`; observed HEAD before this documentation-only reconciliation: `e1af921b5f8966e24357bdfc1117d077ddefdcae`. GitHub compare against `main` reports 393 commits ahead and 0 behind. Default branch `main` remains at `336a1c282a2757674da3bb763ff2ef93b7276848`. No PR was found.
- GitHub Actions run [#349](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50223629761) completed SUCCESS on exact source SHA `e1af921b5f8966e24357bdfc1117d077ddefdcae`, all 5/5 jobs: Android debug build/unit tests (including Room persistence instrumentation and Android SBOM upload), Desktop typecheck/production build, Native DSP, Publishing Contract, and Test Lab Catalog.
- Android SBOM artifact ID `17194891247`, SHA-256 `b7c5cd8304dcbaa4ec3271ceed142fc41a122d5a97cb08b9e408a94d01010ed2`; Desktop SBOM artifact ID `17194044355`, SHA-256 `8d6c5c1bc0455e93853856d0151fef0aacfc9b5a96842c7294c0983234ce3185`; Android test report artifact ID `17193968784`, SHA-256 `874bcb483f388b6b449a3e5c98986693aa3f09519ec7cf77b877e872ee69a666`. Artifacts were present and unexpired at observation; their contents were not downloaded or independently inspected in this reconciliation.
- CircleCI workflow [8d4346e0-dd8e-4256-aecc-4b0d66edf167](https://app.circleci.com/workflow/8d4346e0-dd8e-4256-aecc-4b0d66edf167): Publishing Contract, Test Lab Catalog, Desktop, and Native Audio SUCCESS; Android FAILURE at [job bc2d7f12](https://app.circleci.com/workflow/8d4346e0-dd8e-4256-aecc-4b0d66edf167/job/bc2d7f12-5610-4d49-a5af-99c29b2804bd). Project Interchange Verify has no status because Android is a prerequisite. CircleCI job UI/logs are inaccessible through currently connected tools; plugin discovery did not find a CircleCI connector. First failed step/command and root cause remain BLOCKED / NOT_VERIFIED.
- The CircleCI Android scope in `.circleci/config.yml` remains SDK provisioning plus `:app:assembleDebug :app:testDebugUnitTest`; it does not run emulator-backed Room instrumentation. GitHub Actions success therefore does not explain or negate the CircleCI failure.
- No source, build, artifact-contract, or CI configuration change is justified without the CircleCI first-failure output. No local build/test was run in this session (NOT_RUN). No retry, merge, PR, release, or default-branch modification was performed.
- Next action: obtain CircleCI Android job step-level logs, identify the first failing command, then compare its machine image/SDK environment with the passing GitHub Actions path before any patch. LAB-01 remains PARTIAL for image digests, reproducibility, provenance/attestation, advisory exception lifecycle, and historical CircleCI Android diagnosis.


## Exact-HEAD CI failure — documentation checkpoint e2e1add — 2026-12-18

- Exact branch HEAD: `e2e1add556a4eec9b78bf49e141dd9b18b1592fc`. GitHub Actions run [#352](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50238410337) is still IN_PROGRESS: Test Lab Catalog, Native DSP, Publishing Contract, and Desktop SUCCESS; Android job `154944866167` remains IN_PROGRESS at latest poll. This is not a final GitHub Actions pass.
- CircleCI workflow [2c28a0f3-83a5-4693-a92a-8d5001516b3e](https://app.circleci.com/workflow/2c28a0f3-83a5-4693-a92a-8d5001516b3e): Publishing Contract, Test Lab Catalog, Desktop, and Native Audio SUCCESS; Android FAILURE at [job 37b2c0d6](https://app.circleci.com/workflow/2c28a0f3-83a5-4693-a92a-8d5001516b3e/job/37b2c0d6-1b12-4be3-af44-f2a7a5b9d9df). Project Interchange Verify has no status because Android is a prerequisite.
- The current CircleCI job page is inaccessible via the available web client. No CircleCI MCP connector is exposed; plugin search found no CircleCI-specific connector. TinyFish browser connection has been suggested but is not yet confirmed connected. First failed step/command, full output, and root cause remain BLOCKED / NOT_VERIFIED.
- Android SDK declaration is internally aligned: `compileSdk { version = release(37) { minorApiLevel = 2 } }` matches both CircleCI and GitHub Actions package name `platforms;android-37.2`. This does not prove SDK installation succeeds on CircleCI; do not change it speculatively.
- CircleCI Docker image digest capture remains BLOCKED on exact `Spin up environment` job logs. Existing references are `cimg/python:3.12`, `cimg/node:22.12.0`, and `cimg/base:current`; `android:default` is a machine executor image and not a Docker digest target.
- No source, SDK, build, or CI configuration patch was made. Local tests/build NOT_RUN. No retry, merge, PR, release, or default-branch change.
- Next: obtain CircleCI Android logs and Docker executor pull digests through authenticated CircleCI access; diagnose first failing command; then validate all six CircleCI jobs on one exact final commit. LAB-01 remains PARTIAL.


See [Supply-Chain Controls](SUPPLY_CHAIN.md) for the current digest-pinning, clean-room reproducibility, provenance/attestation, and advisory-exception acceptance criteria. These controls are policy requirements, not claims of completed validation.


## CI result correction and Android SDK baseline — 2026-12-18

- The earlier snapshot stating GitHub Actions #352 was IN_PROGRESS is superseded by its final result: run [#352](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50238410337) completed SUCCESS, 5/5 jobs, on exact SHA `e2e1add556a4eec9b78bf49e141dd9b18b1592fc`. Android assemble/JVM tests/interchange, Android SBOM generation/upload, KVM setup, Room instrumentation, and test-report upload all completed successfully.
- CircleCI on the same exact SHA remained Android FAILURE at job [37b2c0d6](https://app.circleci.com/workflow/2c28a0f3-83a5-4693-a92a-8d5001516b3e/job/37b2c0d6-1b12-4be3-af44-f2a7a5b9d9df); four other CircleCI contexts SUCCESS. The first failing CircleCI step and root cause remain NOT_VERIFIED because authenticated job logs are not accessible.
- GitHub Actions Android log for #352 shows `android-actions/setup-android` detected preinstalled `cmdline-tools;20.0` as the wrong version, downloaded build `15859902` (Command-line Tools 22.0), then installed `platform-tools` and `platforms;android-37.2`. Build, JVM tests, interchange, SBOM, and Room instrumentation succeeded afterward. This is a concrete comparison point for CircleCI's `android:default` machine environment, not proof of CircleCI root cause.
- Current documentation/policy commit `11e9495abd6344fd193ece6da903c208787eafe9`: GitHub Actions run #354 is IN_PROGRESS (four jobs SUCCESS; Android build/test job active). CircleCI workflow [5dabae00](https://app.circleci.com/workflow/5dabae00-bf00-4e90-9a6a-e234cf0595d3): Publishing Contract, Test Lab Catalog, Desktop, Native Audio SUCCESS; Android PENDING at latest poll. Do not report the current HEAD as fully green.
- No SDK or CircleCI config change is justified without the CircleCI first-failure output. Local build/test NOT_RUN (container checkout attempt failed because GitHub DNS resolution is unavailable in the execution container). The GitHub Actions job is the executed validation evidence.


## CircleCI Android toolchain alignment result — 2026-12-18

- The controlled command-line-tools parity experiment did not clear the CircleCI Android failure. Commit `420b15e5045b700e77d0e9e74fde789e8cf138bb` (first version) reports Android FAILURE at job `97070f1c-bc8a-4af4-a7e1-57d7341a3bdc`. Corrected commit `76f7d6fdb3c207e0cc0c6cd1e4e6c719025b612f` (including the `yes | sdkmanager --licenses` pipefail correction) also reports Android FAILURE at job `e6654148-2662-4933-8c54-79bb9e135ef2`. The later commit `8608dbfa4069c05f691e17e6905039c19df4ce58` also reports CircleCI Android FAILURE at job `5f9587a7-d20d-484d-93a0-57f2065b7755` while the four other contexts passed.
- Therefore aligning command-line tools to build `15859902` / version 22.0 is not sufficient to clear the blocker. It remains a diagnostic parity control, not a root-cause fix. Do not add further speculative Android changes; inspect the first failing CircleCI step before another patch.
- CircleCI job logs remain inaccessible through the current connectors; no CircleCI API token or dedicated connector is available. Android root cause remains BLOCKED / NOT_VERIFIED. Project Interchange Verify is withheld by the Android dependency.
- Current Android/Gradle build remains passing on GitHub Actions exact commits previously recorded; CircleCI uses a different managed machine executor and SDK provisioning path. The Android SDK 37.2 declaration itself is consistent with compileSdk release(37), minorApiLevel 2.


## Android interchange artifact cache contract — 2026-12-18

- Root-cause hypothesis: the Android JVM test writes `android-generated-v1.json` as a side effect. With `org.gradle.caching=true`, Gradle may restore `:app:testDebugUnitTest` from cache without replaying undeclared side effects. The subsequent CircleCI `persist_to_workspace` then reports that the requested path does not match any files. This is consistent with the reported CircleCI error; the inaccessible CircleCI job log has not yet independently confirmed a cache hit.
- Patch: the interchange output now lives under `android/app/build/interchange/android-generated-v1.json`, inside the app build directory, and is declared as an output of `:app:testDebugUnitTest`. Gradle can therefore restore the artifact together with the cached test task outputs.
- CircleCI now asserts that the generated file is non-empty and prints its SHA-256 before persisting it. The workspace path and Desktop verifier were updated to the same canonical location.
- GitHub Actions uses the same Gradle task and Desktop verifier, so the path contract is shared across both CI providers.
- Patch commits: `20f30fdda2a208a927f85fc8b9120a0089ceac4a` (Gradle output declaration), `7b1c385e3565a65ea4656baab6863fe5c3e7f722` (CircleCI path/assertion), `80e1175880bc35f36dc4eeb4044eadf057091f62` (Desktop verifier path).
- Validation status at documentation time: source edits committed; full Gradle/CircleCI/GitHub Actions validation NOT_YET_VERIFIED. Treat this as a targeted root-cause fix candidate until the new exact-HEAD CI runs complete. If Android still fails, inspect the first failing CircleCI command; do not revert to an unverified SDK hypothesis.


## Gradle lazy task registration correction — 2026-12-18

- GitHub Actions run [#367](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50241502104) failed during Gradle configuration before compilation: `Task with name 'testDebugUnitTest' not found in project ':app'` at `android/app/build.gradle.kts:90`. This was caused by eagerly resolving an Android Gradle Plugin variant task before it had been registered.
- Corrected the output declaration to use `tasks.withType<org.gradle.api.tasks.testing.Test>().configureEach { if (name == "testDebugUnitTest") { ... } }`, which configures the task when AGP lazily registers it while keeping the declared cacheable output.
- Corrective commit: `91880c40e121dff6970f602b6f348b788ec5aedf`.
- The original cache-output diagnosis remains a strong explanation for the missing workspace file, but the corrected task configuration and cache restore behavior require a fresh exact-HEAD CI run. Do not mark the fix verified until CircleCI Android, Project Interchange Verify, and GitHub Actions Android all complete successfully.


## Android/Desktop interchange path correction — 2026-12-18

- GitHub Actions run [#370](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50241733761) on exact HEAD `21b848135a510a559e4d197ff1f3814fd201d665` failed in `:app:testDebugUnitTest`: `ProjectFormatV1GoldenTest.desktopGeneratedProjectIsDecodedAndSerializedByAndroid`.
- The uploaded test report artifact [17202910000](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50241733761/artifacts/17202910000) establishes the exact assertion: the test looked for `desktop-generated-v1.json` under `android/app/build/interchange`, but the prepare step creates it under repository-root `build/interchange`. This is a path-contract regression introduced when the single `cinebeat.interchange.dir` property was changed to the Android app build directory. It is not evidence of a Gradle cache miss.
- Corrective patch separates the test input directory (`rootProject.file("../build/interchange")`) from the Android output directory (`android/app/build/interchange`). The Gradle test task now declares the Desktop JSON as an input and the Android JSON as an output, so cache keys include the consumed fixture and cache restoration recreates the artifact at the exact path persisted by CircleCI and consumed by the Desktop verifier.
- Source/test correction is committed in the same change as this documentation update. Exact-HEAD GitHub Actions, CircleCI Android, and downstream Project Interchange Verify must pass before declaring the interchange pipeline repaired. Local Gradle execution remains `NOT_RUN`.


## Exact-HEAD CI verification — Android/Desktop interchange resolved — 2026-12-18

- GitHub Actions run [#371](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50242376542) completed SUCCESS on exact commit `8d23d65b49f8c919444c05fa66de2d67a73a9172`; all five workflow jobs passed. Android debug build/unit tests, Desktop-generated interchange preparation, Android/Desktop interchange verification, dependency SBOM generation/upload, and Room persistence emulator instrumentation all passed.
- Android report artifact [17202368389](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50242376542/artifacts/17202368389) was downloaded and inspected: JVM unit tests 38/38 passed; emulator instrumentation tests 37/37 passed (Room persistence 21, hostile-media decoder 6, private media store 3, audio import coordinator 2, project lifecycle 5). The interchange regression test `desktopGeneratedProjectIsDecodedAndSerializedByAndroid` passed. Zero failures, errors, or skipped tests in the report.
- CircleCI statuses on the same commit are all SUCCESS: Test Lab Catalog, Publishing Contract, Desktop, Native Audio, Android, and downstream Project Interchange Verify (6/6). This closes the exact-HEAD missing workspace path regression across both CI providers.
- Android report artifact SHA-256: `f5f255abb491b91d4985d5152aa4d233c7b60963fc5ee97a1d46e673554696e2`. Android SBOM artifact [17202427584](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50242376542/artifacts/17202427584), digest `c93fc0e3fa6c5894112e137b230c5a282b646438313020eb476bd2b4626248c3`. Desktop SBOM artifact [17202027953](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50242376542/artifacts/17202027953), digest `0458ee707ae8e61085d10a2dcc2c2eb3bb94581adb77eef43c368f486a782584`.
- Compiler emitted a deprecation warning for `MediaCodec.INFO_OUTPUT_BUFFERS_CHANGED` in `AndroidAudioDecoderValidatorTest.kt:162`; tests still passed. GitHub Actions also emitted Node.js 20 deprecation notices for pinned actions being forced onto Node.js 24. These are follow-up maintenance items, not failures in this run.
- Local Gradle execution remains `NOT_RUN`; CI evidence is from GitHub Actions and CircleCI. LAB-04 remains PARTIAL and is not closed by this CI pass. No PR, merge, release, or default-branch change was performed.


## Exact-HEAD documentation CI verification — 2026-12-18

- GitHub Actions run [#50243437585](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50243437585) completed SUCCESS on exact HEAD `508d24fb3734a6311a3eab33ddd2c0c46fdaf7c5`; all five jobs passed: Android debug build/unit tests, Desktop typecheck/production build, Native DSP, Publishing Contract v1, and Test Lab Catalog.
- CircleCI reported all six contexts SUCCESS on the same SHA: Publishing Contract, Test Lab Catalog, Desktop, Native Audio, Android, and Project Interchange Verify. The documentation-only HEAD is therefore green on both CI providers (GitHub Actions 5/5; CircleCI 6/6).
- Android report artifact [17202902653](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50243437585/artifacts/17202902653) was downloaded and inspected. JVM unit tests: 38/38 passed. API 36 emulator instrumentation: 37/37 passed (Room persistence 21, decoder validator 6, app-private media store 3, project audio import coordinator 2, project lifecycle 5). Total: 75/75 tests passed, zero failures, errors, or skipped tests. The previously failing `desktopGeneratedProjectIsDecodedAndSerializedByAndroid` test passed.
- Android report ZIP SHA-256: `54c541c513d1abaa9fa1b99c508836ba5cae7993d930568ae529635a29b0c464`. Android SBOM artifact [17203470250](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50243437585/artifacts/17203470250), SHA-256 `1313c199893117ccf475dee4b7fd772ccfc05a4bc7274b59a3d82c7d1c5fa391`. Desktop SBOM artifact [17202537516](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50243437585/artifacts/17202537516), SHA-256 `bc3986e64c7aabd87d1558f398eae7d3ba93468669578c6366a7e1655fa458a0`.
- Non-blocking warnings remain: deprecated `MediaCodec.INFO_OUTPUT_BUFFERS_CHANGED` usage at `AndroidAudioDecoderValidatorTest.kt:162`; `actions/setup-java@v4` reports that v4 is deprecated and recommends v5; several pinned actions target Node.js 20 and were forced to run under Node.js 24. No test failed because of these warnings. Follow-up maintenance must verify upstream release/runtime compatibility before changing immutable action pins.
- Local Gradle remains `NOT_RUN`. LAB-04 remains PARTIAL; this CI pass does not close broader malformed-media corpus, real SAF/provider/device, low-storage/process-death, or Desktop media lifecycle coverage. No PR, merge, release, or default-branch modification was performed.


## Exact-HEAD media-import verification — 2026-12-18

- Verified branch HEAD: `f6429e0663163dc67935af313445124efc32a6f4` (`work/cinebeat-foundation`, 419 ahead/0 behind `main`).
- GitHub Actions run [#50244340965](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50244340965) completed SUCCESS (5/5 jobs) on the exact HEAD. Android build/unit/interchange, SBOM generation, and API 36 emulator instrumentation all completed successfully.
- Android report artifact [17203811682](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50244340965/artifacts/17203811682) inspected: JVM 38/38; API 36 instrumentation 37/37; zero failures/errors/skips. Decoder validator 6/6 (valid full-track EOS, truncated container, invalid bytes, oversized/undersized MP4 first-box lengths, decode deadline); Room persistence/recovery 21/21.
- CircleCI GitHub commit contexts on the same SHA: 6/6 SUCCESS (Publishing Contract, Test Lab Catalog, Desktop, Native Audio, Android, Project Interchange Verify). CircleCI raw logs were not independently inspected; CircleCI Android does not run emulator instrumentation.
- LAB-04 remains PARTIAL: broader hostile-media corpus, physical SAF/provider/device validation, user-visible import progress, low-storage/process-death recovery, and Desktop media lifecycle remain open. Local Gradle remains `NOT_RUN`.


## Abandoned media-import crash recovery — implementation checkpoint

- Confirmed failure mode: abrupt process termination can bypass `AppPrivateMediaStore.copy()`'s `finally` block and leave `.<asset-id>.part` beside the final file. The old startup recovery removed only the database-recorded `.media` path.
- Patch: recovery removes both `.part` and `.media` files for abandoned `IMPORTING` rows. The process-start timestamp is passed into asynchronous startup recovery; rows created at or after that boundary are skipped and retained, protecting imports started during the current process.
- Added API 36 instrumentation coverage for abandoned partial-copy cleanup, post-atomic-move/pre-commit cleanup, and the active-import startup boundary. Exact-HEAD CI validation is pending; local Gradle is `NOT_RUN`.
- Remaining LAB-04 gaps: broader hostile-media corpus, physical SAF provider/device validation, import progress/cancellation, low-storage pressure, real process-kill validation, and Desktop media lifecycle.


## Exact-HEAD abandoned media-import recovery verification — 2026-12-18

- GitHub Actions run [#378](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50246075443) completed SUCCESS on exact commit `5bad2a7fecfe275e5a93963d316f06ac6a18b4e6`.
- All five GitHub Actions jobs passed: Android debug build/unit tests, Desktop typecheck/production build, Native DSP, Publishing Contract v1, and Test Lab Catalog.
- Android report artifact [17203828569](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50246075443/artifacts/17203828569) was downloaded and inspected. JVM unit tests: 38/38 passed. API 36 connected instrumentation: 39/39 passed. Zero failures, errors, or skipped tests.
- The report explicitly contains and passes `RoomProjectRepositoryTest.recoveryRemovesAbandonedImportRowsAndTemporaryOrFinalFiles` and `RoomProjectRepositoryTest.recoverySkipsImportCreatedAfterCurrentStartupBoundary`.
- CircleCI commit statuses on the same SHA report all six contexts SUCCESS: Test Lab Catalog, Publishing Contract, Native Audio, Desktop, Android, and Project Interchange Verify.
- Android SBOM artifact [17203949254](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50246075443/artifacts/17203949254) and Desktop SBOM artifact [17204430919](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50246075443/artifacts/17204430919) were generated and uploaded.
- LAB-04 remains PARTIAL. Real process-kill/low-storage validation, physical SAF provider/device validation, import progress/cancellation, broader hostile-media corpus, and Desktop media lifecycle remain open. Local Gradle remains NOT_RUN.

## Exact-HEAD partial provider-read failure verification — 2026-12-18

- GitHub Actions run [#379](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50247570661) completed SUCCESS on exact commit `a2f72092d7d6315bb2897c0f62ad77234bbf25a9`; all five workflow jobs passed.
- Downloaded Android report artifact [17205455239](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50247570661/artifacts/17205455239) and inspected its JUnit XML: JVM unit tests 38/38 passed; API 36 connected instrumentation 40/40 passed; zero failures, errors, or skipped tests.
- The instrumentation report explicitly contains and passes `AppPrivateMediaStoreTest.partialProviderReadFailureRemovesTemporaryAndFinalFiles`.
- CircleCI commit statuses on the same SHA report all six contexts SUCCESS: Test Lab Catalog, Publishing Contract, Desktop, Native Audio, Android, and Project Interchange Verify.
- This verifies ordinary provider stream read-error cleanup after a non-empty prefix. It does not simulate disk exhaustion/full filesystem or abrupt process termination.
- LAB-04 remains PARTIAL: real low-storage/full-filesystem and process-kill validation, physical SAF provider/device validation, import progress/cancellation, broader hostile-media corpus, and Desktop media lifecycle remain open. Local Gradle remains `NOT_RUN`.



## Exact-HEAD documentation checkpoint #380 — 2026-12-18

- GitHub Actions run [#380](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50248741901) completed SUCCESS on exact commit `0ab770e8a0b9eed89555e322d3e921635ee96ea9`; all five workflow jobs passed.
- Android report artifact [17206040639](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50248741901/artifacts/17206040639) was downloaded and its JUnit XML inspected: JVM 38/38 and API 36 connected instrumentation 40/40 passed, zero failures/errors/skips. All six `AndroidAudioDecoderValidatorTest` cases passed, including oversized/undersized MP4 first-box lengths, invalid media bytes, truncation, full-track decode through EOS, and decode deadline.
- CircleCI reported all six contexts SUCCESS on the same SHA.
- The malformed-MP4 README statement is corrected to reflect this exact-HEAD evidence. A destination-write failure injection regression was added in the follow-up source/test change; its exact-HEAD CI remains pending. It verifies exception cleanup after a partial destination write, not real disk exhaustion.
- LAB-04 remains PARTIAL. Physical SAF provider/device, real low-storage/full-filesystem, abrupt process-kill, broader hostile-media, import progress/cancellation, and Desktop media lifecycle validation remain open. Local Gradle remains `NOT_RUN`.


## Exact-HEAD destination-write failure verification — 2026-12-18

GitHub Actions run [#381](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50250443567) completed SUCCESS on exact commit `68115d5600a4c2508b61ebff30598d0fee7c3f61` (5/5 jobs). The downloaded Android report artifact [17206900591](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50250443567/artifacts/17206900591) was inspected: JVM unit tests 38/38 passed; API 36 connected instrumentation tests 41/41 passed; zero failures, errors, or skipped tests. The JUnit XML explicitly contains and passes `AppPrivateMediaStoreTest.partialDestinationWriteFailureRemovesTemporaryAndFinalFiles`. All six CircleCI contexts passed on the same SHA, including Android and Project Interchange Verify.

This verifies exception cleanup after an injected partial destination write; it does not simulate actual disk exhaustion/full filesystem, abrupt process termination during write, or physical storage/provider behavior. LAB-04 remains PARTIAL. Real low-storage/full-filesystem and process-kill validation, physical SAF provider/device validation, broader hostile-media corpus, import progress/cancellation, and Desktop media lifecycle remain open. Local Gradle remains `NOT_RUN`.


## Exact-HEAD documentation/CI verification — 2026-12-18

- Verified working branch `work/cinebeat-foundation` at exact HEAD `5965efc0951d580b42f4179bc987b7410ccef1fb`; GitHub comparison reports 429 commits ahead of `main`, 0 behind. The merge base is the current `main` HEAD `336a1c282a2757674da3bb763ff2ef93b7276848`.
- GitHub Actions run [#50252771768](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50252771768) completed SUCCESS on this exact HEAD (5/5 jobs): Android build/unit/interchange plus API 36 instrumentation, Desktop typecheck/production build, Native DSP, Publishing Contract, and Test Lab Catalog.
- CircleCI commit statuses on the same exact SHA report SUCCESS for all 6/6 contexts: Test Lab Catalog, Publishing Contract, Native Audio, Desktop, Android, and Project Interchange Verify. These are commit-status results; CircleCI raw job logs were not independently inspected in this session.
- The latest commit range after implementation commit `68115d5600a4c2508b61ebff30598d0fee7c3f61` changes documentation/manifest files only; no Android source or test code changed. The previously inspected implementation report for #381 remains the direct test-count evidence: JVM 38/38 and API 36 instrumentation 41/41, zero failures/errors/skips.
- GitHub Actions produced Android and Desktop CycloneDX SBOM artifacts on this exact HEAD; artifact records are present and unexpired. Artifact contents were not independently inspected in this verification.
- LAB-04 remains PARTIAL. Open gaps: real low-storage/full-filesystem behavior, abrupt process-kill validation during import, physical SAF/provider/device validation, broader hostile-media corpus, user-visible import progress/cancellation, and Desktop media lifecycle. Local Gradle remains NOT_RUN.


## Android media import progress and cancellation — implementation checkpoint 2026-12-18

Implementation commit range: `bca391b504394419c38262e3ffd3ec3f363af261` through `ed97875de02d3fc37d332852eff0e74409e6c7c5` on `work/cinebeat-foundation`.

- Added `MediaImportControl`, `MediaImportProgress`, and stage values PREPARING/COPYING/VALIDATING/COMPLETED.
- Bounded copy reports actual bytes and checks cooperative cancellation at chunk boundaries. Unknown provider size remains unknown; no percentage is fabricated.
- Android SAF importer passes the control and provider size into private storage. Decoder validation checks cancellation while discovering tracks and during decode iterations.
- Room import cleanup and coordinator project-reference rollback execute under `NonCancellable`; IMPORTING row insertion and staged project save are inside their rollback scopes. READY/link persistence and the matching portable-project metadata update are protected as a commit boundary.
- Compose UI displays progress and offers Cancel import.
- Added JVM tests for byte progress/unknown size and chunk-boundary cancellation; instrumentation tests for cancellation during copy and decoder-validation entry, including project-reference rollback and file/registry cleanup.
- Important limitation: cooperative cancellation cannot interrupt a provider's individual blocking `InputStream.read()`; cancellation is observed when that call returns.
- Exact-HEAD CI for this implementation and documentation checkpoint: PENDING. No test/build result is claimed yet. Local Gradle: NOT_RUN.


## Cancellation signal and commit-boundary refinement — 2026-12-18

- User-triggered cancellation now uses a thread-safe `MediaImportCancellation` token rather than cancelling the owning Compose coroutine job. The token is checked alongside lifecycle coroutine cancellation and thread interruption.
- Added a `COMMITTING` progress stage. Cancellation is accepted before the READY/link transaction; once that atomic transaction begins, it and the corresponding project metadata save complete together. This prevents lifecycle cancellation racing with `NonCancellable` context return from restoring only the portable project reference while leaving a committed Room link.
- Updated the JVM cancellation test to exercise the same token used by the UI. Progress observer exceptions are isolated from import correctness without swallowing fatal JVM errors.
- Exact-HEAD CI for this refinement and synchronized documentation remains pending. Local Gradle remains NOT_RUN.


## Cancellation cleanup retry refinement — 2026-12-18

- Import failure cleanup now attempts removal of both the final media file and sibling `.part` file before deleting the registry row. If either removal fails, the row remains `CLEANUP_PENDING` for retry.
- `MediaAssetRecovery` now retries sibling temporary-file removal for both `IMPORTING` and `CLEANUP_PENDING` rows. This closes the orphan-temporary-file path where a first cleanup attempt fails and transitions the registry row to `CLEANUP_PENDING`.
- Extended API 36 Room recovery instrumentation to create a stale `.part` file next to an unreferenced `CLEANUP_PENDING` asset and assert both media files and the registry row are removed.
- Exact-HEAD CI pending. Local Gradle remains NOT_RUN.


## Post-media-commit project reference consistency — 2026-12-18

The coordinator now distinguishes pre-commit failure from post-media-commit failure. Before the Room READY/link transaction commits, failure/cancellation restores the previous project audio reference. After the Room link commits, a failure in the subsequent portable project metadata save leaves the staged asset ID in the project document rather than reverting JSON to the old asset ID and creating a dangling Room link. The failure remains surfaced to the caller; optional display/decoder metadata may need repair. This is a consistency guard, not a claim that cross-repository persistence is a single SQLite transaction. Exact-HEAD CI pending.


## CI compile failure remediation — 2026-12-18

The first cancellation implementation CI runs found two source compile errors:

1. Run [#50275704330](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50275704330), SHA `d2f38e633ab95a57dbbe400f6e989465a50b0c78`: `BoundedMediaCopierTest.kt:65` unresolved `assertTrue`; fixed by importing `org.junit.Assert.assertTrue` in `63a4926d79005cf6a448049c4dcc487ab7791d2a`.
2. Runs [#50276117326](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50276117326) and [#50276357488](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50276357488): `ProjectAudioImportCoordinator.kt:97` missing explicit return from a block-bodied suspend function; fixed with `return finalized` in `a5525cab29d5ee18000e22701173266eaa084aaf`.

Both failures were root-caused from GitHub Actions logs and corrected. They remain FAIL on their historical SHAs. Latest corrected HEAD CI is pending. Local Gradle remains NOT_RUN.


## Exact-HEAD verification — Android media import progress/cancellation — 2026-12-18

GitHub Actions run [#50276955695](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50276955695) completed all 5/5 jobs SUCCESS on exact HEAD `5f8e912886cf0b7457c424895e1c52ef0a93fce7`. The Android report artifact [17217774674](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50276955695/artifacts/17217774674) was downloaded and inspected: 40/40 JVM unit tests and 43/43 API 36 connected instrumentation tests passed, zero failures/errors/skips. Instrumentation includes ProjectAudioImportCoordinator cancellation during copy and decoder validation, Room persistence/recovery, decoder validation, and private media-store cleanup. CircleCI reported 6/6 contexts SUCCESS on the same SHA.

Progress/cancellation is therefore VERIFIED on this exact HEAD, not an open implementation gap. LAB-04 remains PARTIAL: real low-storage/full-filesystem behavior, abrupt process-kill recovery, physical SAF/provider/device validation, broader hostile-media corpus, and Desktop media lifecycle remain open. Local Gradle remains `NOT_RUN`.


## LAB-04 post-commit metadata failure regression — 2026-12-18

Added `ProjectAudioImportCoordinatorTest.postCommitMetadataFailureRetainsProjectReferenceAndCommittedRoomLink` in commit `d78ba0d1a8e6505f600a5c7aafc5bf07c48dc8b7`. The instrumentation test injects a SQLite trigger that rejects the final project JSON metadata update after the Room media/link transaction has committed. It verifies the exception remains visible, the staged project reference remains aligned with the committed READY Room asset link, and the app-private file remains available. This exercises the post-commit consistency guard at its failure boundary. This was the state at the time of the historical entry. The regression was later verified as passing on exact HEAD 312fe024728712dbe10ce72e078aa72f44cf483a; see the exact-HEAD reconciliation record below. Local Gradle remains `NOT_RUN`.

The injected failure fixture installs both SQLite BEFORE INSERT and BEFORE UPDATE triggers, covering either upsert execution path rather than depending on a single SQL strategy.


### Regression test signature failure and correction — 2026-12-18

Run #50278718681 failed because JUnit4 requires test methods to return void; the newly added expression-body Kotlin test inferred Boolean from its final `mediaStore.delete(...)` cleanup expression. Artifact 17219017629 confirms JVM 40/40 passed and the instrumentation suite had a single initialization error. Commit `4b9f1731dd15e1e67bead45c96d5ce67db1ef3ff` adds an explicit trailing `Unit` to make the method's JVM return type void. This pending statement is superseded by the exact-HEAD passing regression evidence recorded below.


## Exact-HEAD regression verification — 2026-12-18

- Branch: `work/cinebeat-foundation`; verified HEAD before this documentation-only sync: `48fd872678d68dd445e2e2f444b1d4e98726ac1e`.
- GitHub Actions run [#50285351381](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50285351381) completed SUCCESS (5/5 jobs): Desktop typecheck/production build, Publishing Contract v1, Test Lab Catalog, Native DSP, and Android build/unit/interchange/emulator instrumentation.
- Android report artifact [17221876360](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50285351381/artifacts/17221876360) was downloaded and its JUnit XML inspected: JVM unit tests 40/40 passed; API 36 connected instrumentation tests 44/44 passed; zero failures, errors, or skipped tests.
- Instrumentation breakdown: RoomProjectRepositoryTest 23/23; AndroidAudioDecoderValidatorTest 6/6; AppPrivateMediaStoreTest 5/5; ProjectAudioImportCoordinatorTest 5/5; ProjectLifecycleTest 5/5. The regression `postCommitMetadataFailureRetainsProjectReferenceAndCommittedRoomLink` is explicitly present in JUnit XML and passed.
- CircleCI latest commit statuses on this exact SHA: all six contexts SUCCESS (Publishing Contract, Test Lab Catalog, Desktop, Native Audio, Android, Project Interchange Verify). Older PENDING status records are superseded by later SUCCESS records for the same contexts.
- Android SBOM artifact [17222305868](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50285351381/artifacts/17222305868): CycloneDX 1.6, 272 components, root version 0.1.0, zero components with missing/unspecified versions. Desktop SBOM artifact [17222075747](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50285351381/artifacts/17222075747): CycloneDX 1.5, 27 components, root version 0.1.0, zero components with missing/unspecified versions.
- The prior JUnit signature failure is resolved and verified by the passing regression test above. Historical failed runs remain historical failures; they are not reclassified. Latest exact-HEAD pipeline is green.
- LAB-04 remains PARTIAL, not complete: real full-filesystem/ENOSPC and low-storage behavior, abrupt process-kill validation, physical SAF/provider/device validation, expanded hostile-media corpus, and Desktop media lifecycle remain unverified/out of scope for this CI run. Desktop media import/lifecycle remains NOT_IMPLEMENTED.
- Local Gradle remains `NOT_RUN`; evidence is remote GitHub Actions and CircleCI. No PR, merge, release, force-push, or default-branch modification was performed.
- Non-blocking toolchain warnings remain in logs: deprecated Android test API usage and upstream GitHub Actions Node runtime/deprecation notices. They did not fail this run and require a separate version-compatibility maintenance change before action pins are upgraded.



## Exact-HEAD validation and documentation status — 2026-12-18

- Source/documentation HEAD validated: `312fe024728712dbe10ce72e078aa72f44cf483a` on `work/cinebeat-foundation`.
- GitHub Actions run [#50287345269](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50287345269) completed SUCCESS, 5/5 jobs.
- Android JUnit artifact [17222741322](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50287345269/artifacts/17222741322) inspected: JVM 40/40 passed; API 36 connected instrumentation 44/44 passed; zero failures, errors, or skipped tests. Suite breakdown: RoomProjectRepository 23, AndroidAudioDecoderValidator 6, AppPrivateMediaStore 5, ProjectAudioImportCoordinator 5, ProjectLifecycle 5. The post-commit metadata failure regression is present and passed.
- CircleCI exact-SHA statuses: 6/6 SUCCESS, including Android and Project Interchange Verify.
- Android SBOM [17221579408](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50287345269/artifacts/17221579408) inspected: CycloneDX 1.6, 272 components, root version 0.1.0, zero missing/unspecified component versions. Desktop SBOM [17221074350](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50287345269/artifacts/17221074350) inspected: CycloneDX 1.5, 27 components, root version 0.1.0, zero missing/unspecified component versions.
- Earlier pending statements in this document are historical snapshots at their stated commits. They are superseded for the tested source and regression paths by this exact-HEAD result; historical failed CI runs remain historical failures.
- LAB-04 remains PARTIAL: real ENOSPC/full-filesystem and low-storage behavior, abrupt process-kill recovery, physical SAF/provider/device validation, broader hostile-media corpus, and Desktop media lifecycle remain open. Desktop media import/decoding and cross-platform asset lifecycle are NOT_IMPLEMENTED. Local Gradle remains NOT_RUN.
- No merge, release, force-push, or default-branch modification.



## Verified CI and dependency inventory checkpoint — 2026-12-18

Source HEAD `312fe024728712dbe10ce72e078aa72f44cf483a` completed GitHub Actions run [#50287345269](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50287345269) with 5/5 jobs SUCCESS. The Android JUnit artifact confirms 40/40 JVM tests and 44/44 API 36 connected instrumentation tests passed, with zero failures, errors, or skipped tests. CircleCI reported 6/6 contexts SUCCESS on that exact SHA. Android SBOM CycloneDX 1.6 contains 272 components; Desktop SBOM CycloneDX 1.5 contains 27 components; both have root version 0.1.0 and no missing/unspecified component versions. This verifies Android and Desktop SBOMs, not a repository-wide SBOM. The documentation-only HEAD `741b3759031eb0890b0e6844e0402999c464395a` subsequently completed GitHub Actions 5/5 and CircleCI 6/6. Its JUnit artifact was inspected: JVM 40/40 and API 36 instrumentation 44/44 passed with zero failures/errors/skips. Android and Desktop SBOM artifacts were inspected (272 and 27 components respectively; no missing versions).

CircleCI Android failures recorded at earlier SHAs remain valid historical failures, but they are not the current result for 312fe. LAB-03/LAB-04 recovery, actual process-kill, low-storage/full-filesystem, physical SAF/provider/device, and Desktop media lifecycle gates remain open. Local Gradle remains `NOT_RUN`.


## Exact-HEAD verification — documentation checkpoint 741b — 2026-12-18

GitHub Actions run [#50288372811](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50288372811) completed SUCCESS, 5/5 jobs, on exact SHA `741b3759031eb0890b0e6844e0402999c464395a`. Downloaded Android report artifact [17221958345](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50288372811/artifacts/17221958345) and inspected all JUnit XML: 40/40 JVM unit tests and 44/44 API 36 connected instrumentation tests passed; zero failures, errors, or skipped tests; instrumentation exit code 0. Instrumentation suites: RoomProjectRepositoryTest 23, AndroidAudioDecoderValidatorTest 6, AppPrivateMediaStoreTest 5, ProjectAudioImportCoordinatorTest 5, ProjectLifecycleTest 5. The post-commit metadata failure regression and recovery cleanup boundary cases passed.

CircleCI exact-SHA statuses: 6/6 SUCCESS, including Android and Project Interchange Verify. Android SBOM [17221958020](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50288372811/artifacts/17221958020) inspected: CycloneDX 1.6, 272 components, root version 0.1.0, zero missing/unspecified component versions. Desktop SBOM [17223591248](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50288372811/artifacts/17223591248) inspected: CycloneDX 1.5, 27 components, root version 0.1.0, zero missing/unspecified component versions. This verifies Android and Desktop SBOMs, not a repository-wide SBOM.

LAB-04 remains PARTIAL for real ENOSPC/full-filesystem and low-storage behavior, actual abrupt process-kill recovery, physical SAF/provider/device validation, broader hostile-media corpus, and Desktop media lifecycle. Desktop media import/lifecycle remains NOT_IMPLEMENTED. Local Gradle remains NOT_RUN.


## Exact-HEAD verification — bounded stream regressions — 2026-12-18

- Branch `work/cinebeat-foundation`, source HEAD `f177090b236d63748118f2e347ee0e5818b0ac09`.
- GitHub Actions run [#50289746046](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50289746046) completed SUCCESS (5/5 jobs): Test Lab Catalog, Publishing Contract v1, Android debug build/unit/interchange plus API 36 instrumentation, Desktop typecheck/production build, and Native DSP.
- Downloaded Android report artifact [17223571935](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50289746046/artifacts/17223571935) and inspected its JUnit XML: JVM 42/42 passed, API 36 connected instrumentation 44/44 passed, zero failures/errors/skips. `BoundedMediaCopierTest` passed 10/10, including both zero-length bulk-read fallback and maximum-byte-ceiling regression cases.
- GitHub commit status reports all six CircleCI contexts SUCCESS on the same exact SHA: Test Lab Catalog, Publishing Contract, Desktop, Native Audio, Android, and Project Interchange Verify. CircleCI job logs were not independently inspected in this session.
- The two new deterministic JVM cases do not simulate actual ENOSPC/full-filesystem behavior, abrupt process termination, or physical SAF/provider/device behavior. LAB-04 remains PARTIAL. Remaining gaps: real low-storage/full-filesystem and process-kill recovery, physical SAF/provider/device validation, broader hostile-media corpus, and Desktop media lifecycle (NOT_IMPLEMENTED).
- Android/Desktop SBOM artifacts were generated by the workflow but were not independently inspected in this checkpoint. Local Gradle remains `NOT_RUN`.
- Historical failures remain historical; this evidence applies only to `f177090b236d63748118f2e347ee0e5818b0ac09`. No PR, merge, release, force-push, or default-branch modification.


## Durable media recovery across database restart — 2026-12-18

A new API 36 instrumentation case, `recoveryRemovesAbandonedPartialImportAfterDatabaseCloseAndReopen`, is added to `RoomProjectRepositoryTest`. It persists an `IMPORTING` Room row and partial sibling `.part` file, closes the file-backed database, reopens it, and verifies startup recovery removes the abandoned temporary file and registry row. This validates durable recovery across database close/reopen; it is not a literal operating-system process-kill test and does not replace physical-device or real low-storage validation. Exact-HEAD GitHub Actions and CircleCI validation are pending for the new test.


## Exact-HEAD verification — durable media recovery after database restart — 2026-12-18

- Source/test HEAD: `3b273de9e78e273d5195d09e329a918e93f1bf3c`, branch `work/cinebeat-foundation`.
- GitHub Actions run [#50296939690](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50296939690) completed SUCCESS, 5/5 jobs.
- Downloaded and inspected Android JUnit artifact [17227850219](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50296939690/artifacts/17227850219): JVM 42/42 and API 36 connected instrumentation 45/45 passed; zero failures, errors, or skipped tests.
- Instrumentation suite breakdown: RoomProjectRepositoryTest 24/24, AndroidAudioDecoderValidatorTest 6/6, AppPrivateMediaStoreTest 5/5, ProjectAudioImportCoordinatorTest 5/5, ProjectLifecycleTest 5/5.
- The new `recoveryRemovesAbandonedPartialImportAfterDatabaseCloseAndReopen` testcase is explicitly present in JUnit XML and PASSED.
- CircleCI exact-SHA statuses: 6/6 SUCCESS, including Project Interchange Verify.
- This test verifies durable cleanup across file-backed Room close/reopen. It is not a literal OS process-kill or power-loss test. LAB-04 remains PARTIAL for real ENOSPC/full-filesystem and low-storage, abrupt process termination, physical SAF/provider/device validation, expanded hostile-media corpus, and Desktop media lifecycle (NOT_IMPLEMENTED).
- Android/Desktop SBOM artifacts were generated but not independently inspected in this checkpoint. Local Gradle remains `NOT_RUN`.
- No PR, merge, release, force-push, or default-branch modification.


## Cleanup retry after filesystem deletion failure — 2026-12-18

- Extended `RoomProjectRepositoryTest.recoveryRetainsCleanupPendingRowWhenFileDeletionFails` to exercise the complete retry lifecycle: first recovery encounters a non-empty directory at the media path and retains the durable `CLEANUP_PENDING` row; after the obstruction is removed, a second recovery deletes the path and registry row; a third recovery confirms idempotency.
- This is deterministic filesystem deletion-failure coverage. It does not simulate an actual full filesystem, ENOSPC during writes, low-storage conditions, abrupt OS process termination, or power loss.
- The existing Android instrumentation test `AppPrivateMediaStoreTest.partialDestinationWriteFailureRemovesTemporaryAndFinalFiles` already injects a destination write exception after a partial write and verifies both temporary and final paths are absent. Do not duplicate that coverage or claim it represents physical ENOSPC.
- Exact-HEAD validation is pending for the new retry assertions. The source/test baseline is `c3d92b3ebe40609ee11416f09ba44b1a69c32b99`; the new documentation/test commit must receive its own GitHub Actions and CircleCI validation.
- LAB-04 remains PARTIAL. Physical SAF/provider/device, real ENOSPC/full-filesystem/low-storage, abrupt process-kill/power-loss, broader hostile-media corpus, and Desktop media lifecycle remain open. Local Gradle remains `NOT_RUN`.


## App-private media sync-failure cleanup regression — 2026-12-18

- Added an internal `syncOutput` seam to `AppPrivateMediaStore`, preserving the production default `FileDescriptor.sync()` behavior while allowing deterministic failure injection at the durability boundary.
- Added API 36 instrumentation test `AppPrivateMediaStoreTest.syncFailureAfterCompleteWriteRemovesTemporaryAndFinalFiles`. It writes a complete temporary payload, injects an IOException at sync, and asserts neither the temporary nor final media path remains.
- This covers cleanup after a sync/durability error, distinct from the existing partial destination-write exception test. It does not simulate actual ENOSPC/full-filesystem or physical low-storage conditions.
- Exact-HEAD CI validation is pending. LAB-04 remains PARTIAL; physical SAF/provider/device, real ENOSPC/full-filesystem/low-storage, abrupt process-kill/power-loss, broader hostile-media corpus, and Desktop media lifecycle remain open. Local Gradle remains `NOT_RUN`.


## Exact-HEAD verification — LAB-04 cleanup retry and sync-failure regressions — 2026-12-18

- Source/test HEAD: `81b0c3303e3a2d16fcc5b97168b15c4b68700dd5`, branch `work/cinebeat-foundation`.
- GitHub Actions run [#424](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50299457694) completed SUCCESS, 5/5 jobs, including Android debug build, JVM unit tests, Android/Desktop interchange, and API 36 Room/media instrumentation.
- Downloaded and inspected Android JUnit artifact [17228641366](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50299457694/artifacts/17228641366): JVM 42/42 and API 36 connected instrumentation 46/46 passed; zero failures, errors, or skipped tests. Instrumentation JUnit XML explicitly contains passing `RoomProjectRepositoryTest.recoveryRetainsCleanupPendingRowWhenFileDeletionFails` and `AppPrivateMediaStoreTest.syncFailureAfterCompleteWriteRemovesTemporaryAndFinalFiles`.
- CircleCI exact-SHA commit statuses: 6/6 SUCCESS (test-lab-catalog, publishing-contract, desktop, native-audio, android, project-interchange-verify). CircleCI job logs were not independently inspected; CircleCI Android remains assemble/JVM-unit scope and does not replace GitHub Actions emulator instrumentation.
- Android dependency SBOM and Desktop dependency SBOM artifacts were generated. Their contents were not independently inspected in this checkpoint; do not claim SBOM composition validation from artifact generation alone.
- The retry case proves deterministic cleanup retry after a filesystem deletion obstruction is removed. The sync case injects IOException at the sync durability boundary after a complete temporary write. Neither simulates actual ENOSPC/full-filesystem or physical low-storage behavior.
- LAB-04 remains PARTIAL: actual ENOSPC/full-filesystem and low-storage, abrupt OS process-kill/power-loss recovery, physical SAF/provider/device validation, broader hostile-media corpus, and Desktop media lifecycle remain open (Desktop media import/lifecycle NOT_IMPLEMENTED).
- Local Gradle remains `NOT_RUN`. This evidence applies only to the exact SHA above. No PR, merge, release, force-push, or default-branch modification.


## Master five-phase sequential gate policy (effective 2026-12-18)

The canonical roadmap is `docs/ROADMAP.md`. Development order is strictly Phase 1 Engineering Foundation → Phase 2 Core Engine & Playback → Phase 3 Creative Editing → Phase 4 Visual Effects & Rendering → Phase 5 Stabilization & Release. No phase may start until every mandatory exit criterion in the prior phase is VERIFIED.

### Current phase authorization

- Phase 1: ACTIVE.
- Phases 2–5: LOCKED.
- Phase 1 mandatory labs: LAB-01, LAB-02, LAB-03, LAB-04, LAB-06.
- LAB-04 is PARTIAL. Deterministic injected write/sync/deletion failures and database close/reopen recovery do not prove real ENOSPC/full-disk, abrupt OS process-kill/power-loss, or physical SAF/provider/device behavior. Desktop media lifecycle is NOT_IMPLEMENTED unless subsequent evidence changes this status.
- Phase 2 must not begin while any Phase 1 lab or exit criterion is incomplete, BLOCKED, NOT_RUN, or IMPLEMENTED_NOT_VERIFIED.

### Evidence and status invariants

- Bind every CI/test result to the exact commit SHA, provider, job, test scope, and artifact/report inspected.
- GitHub Actions and CircleCI must both be green on the same exact SHA for the Phase 1 gate.
- CircleCI Android assemble/JVM tests do not replace GitHub Actions API 36 instrumentation.
- Use NOT_RUN for unexecuted checks; IMPLEMENTED_NOT_VERIFIED for code without completed validation; BLOCKED for external environment constraints with evidence; PARTIAL while required lab scope remains uncovered.
- Historical successful runs do not validate a newer commit automatically.
- Run regression tests after each relevant patch. Do not weaken tests, skip failing suites, or relabel failures.
- Update docs/ROADMAP.md, docs/QUALITY_GATES.md, the affected lab README, tests/labs/manifest.json, artifact contracts, and the Notion CINEBEAT Skill after material changes.
- No merge, release, force-push, or default-branch change without explicit user authorization.

### Gate decision record

A phase gate may be marked TUNTAS only with a checklist/evidence record showing every required lab and acceptance criterion VERIFIED. A green CI badge alone is insufficient. Any missing real-device, provider, storage-failure, recovery, or manual acceptance evidence keeps the gate closed.

## Exact-commit evidence update — 2026-12-18

- Verified exact-commit evidence: `e0f73d2b99b6a456ad9f55dc2c814f1f2aa0edcb`.
- GitHub Actions #439: SUCCESS 5/5.
- CircleCI: SUCCESS 6/6 on the same SHA.
- Android JUnit: 42/42 JVM tests and 50/50 API 36 instrumentation tests; 92/92 total, zero failures/errors/skips.
- `AppPrivateMediaStoreTest.realFilesystemEnospcRemovesTemporaryAndFinalFiles` executed and passed on the bounded 2 GiB emulator filesystem.
- Phase 1 lab statuses are tracked separately from broader lab status in `tests/labs/manifest.json`. LAB-04 remains the Phase 1 blocker for abrupt OS process-kill recovery and physical SAF/provider/device validation. No Phase 2 transition is authorized.


## Exact-HEAD evidence reconciliation — 55d0634547aebb2e4bcf4f1b317f8a1b884a85c8 — 2026-12-18

Exact-HEAD verification — 55d0634547aebb2e4bcf4f1b317f8a1b884a85c8 (GitHub Actions run #50318538543, 2026-12-18):
- GitHub Actions completed SUCCESS 5/5 jobs: Test Lab Catalog, Android debug build/unit tests plus API 36 instrumentation, Desktop typecheck/production build, Publishing Contract, and Native DSP.
- CircleCI commit statuses: 6/6 SUCCESS on the same SHA (test-lab-catalog, publishing-contract, desktop, native-audio, android, project-interchange-verify). CircleCI job logs were not independently inspected; its Android scope is assembleDebug + testDebugUnitTest and does not replace emulator instrumentation.
- Inspected Android JUnit artifact 17236013610: JVM 42/42; API 36 connected instrumentation 51/51; zero failures, errors, or skipped tests. Instrumentation suites: RoomProjectRepositoryTest 27, AndroidAudioDecoderValidatorTest 6, AppPrivateMediaStoreTest 7, MediaProcessKillRecoveryTest 1, ProjectAudioImportCoordinatorTest 5, ProjectLifecycleTest 5.
- Explicit passing media-import cases: realFilesystemEnospcRemovesTemporaryAndFinalFiles and recoveryRemovesImportInterruptedByActualWorkerProcessKill. The former exercises actual filesystem exhaustion on the bounded 2 GiB emulator data partition. The latter starts a debug-only worker in a separate Android process, persists an IMPORTING row and partial .part file, terminates that worker process, then verifies recovery from the surviving instrumentation process.
- Inspected Android SBOM artifact 17236236963: CycloneDX 1.6, 272 components, root CINEBEAT-Android 0.1.0, zero missing/unspecified component versions. Inspected Desktop SBOM artifact 17237115611: CycloneDX 1.5, 27 components, root desktop 0.1.0, zero missing/unspecified component versions. This verifies Android/Desktop SBOMs only, not repository-wide SBOM coverage.
- Exact evidence is bound to this SHA only. Local Gradle remains NOT_RUN. No PR, merge, release, force-push, or default-branch modification.

### Phase 1 gate decision

- LAB-01 Phase 1 acceptance: VERIFIED. Broader repository-wide SBOM/provenance and CircleCI Docker digest hardening remain separate later-phase supply-chain work.
- LAB-02 Phase 1 acceptance: VERIFIED. Shared Project Format v1 golden fixtures and Android/Desktop interchange CI passed on the exact SHA.
- LAB-03 Phase 1 acceptance: VERIFIED. Room migration, CRUD/persistence, transactional media links, restart/recovery coverage, and concurrent replacement protections are included in the 27 passing Room instrumentation cases.
- LAB-04: PARTIAL / BLOCKER. Real filesystem ENOSPC and abrupt OS worker-process-kill recovery are now VERIFIED on this exact SHA. Still required: physical Android SAF/provider/device validation; expanded malformed/hostile-media corpus and cleanup; Desktop media lifecycle implementation or an explicitly approved and documented platform boundary.
- LAB-06 Phase 1 acceptance: VERIFIED. GitHub Actions Native DSP and CircleCI Native Audio jobs passed on this exact SHA. BPM/beat/section algorithm corpus, fuzzing, and ARM performance/tolerance are later-phase scope.

Phase 1 remains ACTIVE; Phases 2–5 remain LOCKED. Do not repeat the ENOSPC or process-kill tests merely to re-prove the same exact-commit result. Run them again only after relevant implementation changes or a new acceptance requirement. Physical-device validation is BLOCKED until a supported Android physical device and representative SAF document provider are available. No Phase 2 transition is authorized.

## Gate enforcement and latest exact-HEAD evidence — 2026-12-18

Exact-HEAD verification — 2c134121dc46d8b183178a5b61480f73f87a9e2b (GitHub Actions run #50329151539, 2026-12-18):
- GitHub Actions completed SUCCESS 5/5 jobs.
- CircleCI commit statuses: 6/6 SUCCESS on the same SHA. CircleCI logs were not independently inspected; its Android job is assembleDebug + JVM unit tests, not emulator instrumentation.
- Inspected Android JUnit artifact 17241613772: JVM 42/42; API 36 instrumentation 52/52; zero failures, errors, or skipped tests. Suites: Room 27, decoder 7, private media store 7, process-kill recovery 1, import coordinator 5, project lifecycle 5.
- New rejectsDeterministicMalformedMediaCorpus passed, covering ten deterministic malformed inputs.
- Actual bounded-filesystem ENOSPC and abrupt separate-worker-process-kill recovery tests also passed.
- Android SBOM 17241607959: CycloneDX 1.6, 272 components, root 0.1.0, no missing versions. Desktop SBOM 17240709060: CycloneDX 1.5, 27 components, root 0.1.0, no missing versions. Android/Desktop only, not repository-wide SBOM.
- Local Gradle remains NOT_RUN. No PR, merge, release, force-push, or default-branch modification.

The lab manifest now records phase1AcceptanceStatus independently from each lab's broader maturity status. The inventory validator enforces explicit acceptance status for every Phase 1 required lab, prevents TUNTAS unless all are VERIFIED, and keeps Phases 2–5 LOCKED until Phase 1 passes.

Current decision: Phase 1 ACTIVE / BLOCKED by LAB-04. Real ENOSPC, abrupt worker-process-kill recovery, and the initial malformed MP4 corpus are VERIFIED. Physical SAF/provider/device validation, broader cross-format hostile-media corpus, and the Desktop media lifecycle decision/implementation remain open. No Phase 2 work is authorized.

## Exact-HEAD gate evidence and intermediate failure reconciliation — 2026-12-18

Exact-HEAD verification — d825dc56b24f416c03c10b793fe06e9942058ed3 (GitHub Actions run #50332122115, 2026-12-18):
- GitHub Actions SUCCESS 5/5 jobs; CircleCI SUCCESS 6/6 contexts on the same SHA.
- Inspected Android JUnit artifact 17241514667: JVM 42/42; API 36 connected instrumentation 53/53; zero failures, errors, or skipped tests. Suites: Room 27, decoder 8, private media store 7, process-kill recovery 1, import coordinator 5, project lifecycle 5.
- decodesAllDeclaredAudioMimeFixturesThroughEndOfStream passed against six generated fixtures: AAC/ADTS, FLAC, M4A/AAC, MP3, Ogg/Vorbis, and WAV/PCM. The test validates all seven declared MIME labels, including audio/x-wav alias, and decodes each fixture through EOS.
- rejectsDeterministicMalformedMediaCorpus passed ten deterministic malformed inputs. Real bounded-filesystem ENOSPC and abrupt separate-worker-process-kill recovery also passed.
- Inspected Android SBOM 17242678500: CycloneDX 1.6, 272 components, root 0.1.0, zero missing/unspecified versions. Inspected Desktop SBOM 17240519861: CycloneDX 1.5, 27 components, root 0.1.0, zero missing/unspecified versions. These are Android/Desktop SBOMs only, not repository-wide SBOM proof.
- Native DSP CTest log: 1/1 target passed. Local Gradle remains NOT_RUN. No PR, merge, release, force-push, or default-branch modification.

An intermediate commit `289505d80aff049fc7b7c4365fa9b2268dbfe932` failed Android instrumentation compilation because the new test omitted the AndroidX `InstrumentationRegistry` import. Root cause was isolated from the GitHub Actions log; the import was added in `d825dc56b24f416c03c10b793fe06e9942058ed3`. The exact-HEAD run above then completed 5/5 GitHub Actions jobs and 6/6 CircleCI contexts, and the inspected JUnit artifact records 53/53 instrumentation tests with zero failures/errors/skips. The intermediate compile failure is superseded by the verified corrective commit; no unresolved failure remains on the stated exact HEAD.

The manifest records `phase1AcceptanceStatus` separately from broader lab maturity. The validator rejects Phase 1 TUNTAS unless all required labs are VERIFIED, and rejects unlocking Phases 2–5 while Phase 1 is not TUNTAS.

Current decision: Phase 1 ACTIVE / BLOCKED by LAB-04 physical SAF/provider/device validation, broader adversarial cross-format corpus/fuzzing and cleanup coverage, and Desktop media lifecycle implementation or explicit approved/documented platform boundary. No Phase 2 work is authorized.


## Exact-HEAD verification — LAB-04 malformed-media extension — 2026-12-18

- Source/test HEAD: `c9a5576c88941399c5972733636bdd4cb1aeb126` (commit: `test: reject corrupted variants across supported audio formats`).
- GitHub Actions run [#50333953771](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50333953771): completed SUCCESS, 5/5 jobs (Android debug build/unit tests, test-lab inventory, Desktop typecheck/production build, Native DSP, Publishing Contract).
- CircleCI commit statuses: 6/6 SUCCESS on the same SHA (publishing-contract, test-lab-catalog, native-audio, desktop, android, project-interchange-verify). These are GitHub-reported status contexts; CircleCI job logs were not independently inspected.
- Downloaded and inspected Android test artifact [17243718352](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50333953771/artifacts/17243718352): JVM unit tests 42/42 and API 36 connected instrumentation 54/54; zero failures, errors, or skipped tests. Explicit testcase `AndroidAudioDecoderValidatorTest.rejectsTruncatedAndZeroedFixturesAcrossSupportedFormats` is present and passed. It validates 12 corrupt payload variants (truncated and zero-filled payloads across six fixture formats: AAC/ADTS, FLAC, M4A/AAC, MP3, Ogg/Vorbis, WAV/PCM).
- Inspected Android SBOM artifact 17244405929: CycloneDX 1.6, 272 components, root CINEBEAT-Android 0.1.0, zero missing component versions. Inspected Desktop SBOM artifact 17242472686: CycloneDX 1.5, 27 components, root desktop 0.1.0, zero missing component versions. This is Android/Desktop SBOM evidence only, not repository-wide SBOM coverage.
- Android, Desktop, Native DSP, publishing-contract and lab-inventory jobs all passed. Local Gradle remains NOT_RUN. No PR, merge, release, force-push, or default-branch modification.
- This exact-HEAD run verifies the new 12-variant deterministic corruption test. It does not complete broad adversarial fuzzing, physical Android SAF/provider/device validation, or Desktop media lifecycle.

Phase 1 remains ACTIVE / BLOCKED; LAB-04 remains PARTIAL. Remaining blockers: (1) physical Android SAF import on a supported device and representative document providers; (2) broader adversarial cross-format corpus/fuzzing and cleanup/resource-boundary coverage beyond the current deterministic cases; (3) Desktop media lifecycle implementation and tests, or an explicitly approved and documented platform boundary. Phases 2–5 remain LOCKED.


## Exact-HEAD verification — LAB-04 and Phase 1 gate checkpoint — 2026-12-18

- Verified branch: `work/cinebeat-foundation`; exact HEAD: `1f12470d6501296fbbeb61c6bb968e5015207d56`.
- GitHub Actions run [#50336987972](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50336987972) completed SUCCESS, 5/5 jobs: Android debug build/unit tests, test-lab inventory, Desktop typecheck/production build, Publishing Contract v1, and Native DSP.
- CircleCI status contexts reported through GitHub: 6/6 SUCCESS on the same exact SHA (publishing-contract, test-lab-catalog, desktop, native-audio, android, project-interchange-verify). CircleCI job logs were not independently inspected.
- Downloaded and inspected Android JUnit artifact 17245347282: JVM unit tests 42/42 and API 36 connected instrumentation tests 54/54; zero failures, errors, or skipped tests. Instrumentation includes Room project/media lifecycle, full-track decoder fixtures, six-format malformed/truncated/zeroed media checks, bounded storage, cleanup, cancellation, and actual worker-process-kill recovery cases.
- The Android and Desktop build/test jobs passed on this SHA. This checkpoint does not add evidence of physical Android hardware/SAF-provider behavior. The inspected JUnit archive is the Android report artifact; no claim is made here that the latest SBOM artifact contents were re-inspected.
- Local Gradle remains NOT_RUN. No PR, merge, release, force-push, or default-branch modification.

Phase 1 remains ACTIVE / BLOCKED; LAB-04 remains PARTIAL. The remaining mandatory blockers are physical Android SAF/provider/device validation and broader adversarial cross-format fuzzing plus cleanup/resource-boundary coverage. Desktop media import/decoding is not part of the currently implemented Desktop companion scope described by the architecture; do not silently treat the current file-picker shell as a completed media lifecycle or start Phase 2. Phases 2–5 remain LOCKED.


## Desktop media lifecycle — gate clarification

The Desktop product boundary is described as a companion for project review and editing where browser capabilities permit. The current Desktop shell only selects a local audio file; it does not import, decode, or persist that media. This architecture description is not an approval to defer the Desktop media lifecycle. For Phase 1 LAB-04, the requirement remains open until the lifecycle is implemented and tested, or the user explicitly approves a documented platform boundary.


## Desktop project/media lifecycle implementation

- Project Format v1 documents persist in IndexedDB under stable project IDs.
- Audio bytes persist as project-scoped Blob records, separate from the portable project JSON.
- Import validates declared MIME against an allowlist, compares actual bytes read with the File byte count, and validates the actual encoded content through `AudioContext.decodeAudioData`.
- Desktop resource policy: 50 MiB encoded input, decoded duration no longer than 10 minutes, and at most 40 million decoded channel-samples. This is a Desktop-specific memory-safety policy; Android's SAF streaming policy remains separate.
- The asset Blob and updated project document are written in one IndexedDB read-write transaction. Replaced project-scoped assets no longer referenced by the new document are removed in the same transaction.
- The UI restores the latest local project on reload, retrieves the persisted Blob, and provides local audio preview with object-URL cleanup.
- Node tests cover decoder success/failure, MIME and byte budgets, decoded duration/sample limits, sanitized display names, project persistence, media replacement cleanup, and missing-project failure using an in-memory IndexedDB test double.
- Exact-HEAD CI is pending for this implementation. Real-browser codec/quota/eviction matrix and physical Android SAF/provider/device validation remain open.


## Expanded Android adversarial media corpus — exact source commit pending final CI

The Android instrumentation test `exercisesBoundedDeterministicMutationsAcrossSupportedFormats` now applies 11 variants to each of the six checked-in media fixtures (AAC/ADTS, FLAC, M4A/AAC, MP3, Ogg/Vorbis, WAV/PCM): half truncation, zeroed prefix, deterministic container-header mutation, and eight seeded bit-flip variants. Total: 66 bounded decoder cases. Each fixture is limited to 1 MiB, each decoder case has a 2-second validator deadline and 5-second observed wall-clock ceiling, and the temporary mutation file must be removed. Seeded randomness is fixed for reproducibility. This is deterministic mutation-based robustness testing, not coverage-guided fuzzing.

Source SHA: `33bb98f967313cdf49c61945c58be95e90456903`. GitHub Actions Android instrumentation and CircleCI Android exact-SHA results are pending; do not mark this corpus VERIFIED until the JUnit artifact and exact-SHA status contexts are inspected.


## Android SAF DocumentsProvider boundary tests — IMPLEMENTED, exact-HEAD validation pending

A test-only Android `DocumentsProvider` is registered in the `androidTest` manifest with the platform-required `android.permission.MANAGE_DOCUMENTS` provider protection and document-provider metadata. Instrumentation tests grant narrow read access to a generated document URI and exercise the actual `ContentResolver` path consumed by `AndroidMediaAssetImporter`.

The tests cover: normal document metadata and byte-for-byte copy into app-private storage; provider-reported unknown size with a stream exactly at the configured byte ceiling; and an oversized provider stream that must fail while leaving neither a temporary `.part` file nor a final `.media` file. This validates a DocumentsProvider implementation and the import boundary on the API 36 emulator. It does not automate the system `ACTION_OPEN_DOCUMENT` chooser, nor does it replace physical-device validation against OEM, removable-storage, and cloud providers. Exact-HEAD CI is pending.


## Chromium browser integration — IMPLEMENTED, exact-HEAD CI pending

The Desktop CI job now runs `tests/desktop_browser_smoke_test.mjs` after the Node unit suite. It launches headless Chromium against the Vite development server, constructs a valid PCM WAV in the browser, and exercises the actual Web Audio decoder plus native IndexedDB implementation. The smoke test creates a project, imports and persists a Blob, replaces the audio and verifies old-asset cleanup, reloads the browser page, then verifies the project and replacement Blob remain readable. No IndexedDB test double is used in this browser smoke test.

This establishes a Chromium runtime smoke only. It does not yet establish Firefox/Safari codec parity, browser storage quota/eviction behavior, or physical Android SAF compatibility. Exact-HEAD CI is pending.


## Exact-HEAD Desktop media lifecycle evidence — 2026-12-18

On `5a771bfbac9903ef367136578eef51424e2d9ac1`, GitHub Actions run [#50343887839](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50343887839) completed the Desktop typecheck, media-store Node tests, Chromium browser smoke, and production build successfully. The browser smoke exercises actual Web Audio decode and IndexedDB transactions, including project/media persistence, replacement cleanup, reload, and retrieval. This verifies Chromium only; Firefox/Safari and quota/eviction behavior remain NOT_RUN. CircleCI reports 6/6 status contexts SUCCESS on the same SHA, but raw CircleCI logs were not independently inspected. Android emulator instrumentation is still IN_PROGRESS and must be verified from its JUnit artifact. Physical Android SAF/provider/device validation remains a separate LAB-04 blocker; therefore LAB-04 is PARTIAL and Phase 1 is not TUNTAS.


## Android SAF DocumentsProvider instrumentation compile failure — 2026-12-18

GitHub Actions run [#474](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50343327992) on commit `3820c80e5c2fcb314d6dc8f8bd256c331aab17e3` completed FAILURE in `:app:compileDebugAndroidTestKotlin` before instrumentation assertions ran. The compiler reported `TestAudioDocumentsProvider.kt:42:35 Unresolved reference 'toTypedArray'`. The unsupported conversion was removed; commit `eb22cb2d69ae372afb5b6ac5b7faeb7d47a8de0c` now copies the nullable projection into an `Array<String>` with an indexed array constructor, matching the other DocumentsProvider query methods. This is a test-source compilation defect, not a product runtime or emulator assertion failure. Exact-HEAD validation of this correction is pending GitHub Actions run #478 and its Android JUnit/report artifact. Do not mark the SAF provider tests VERIFIED until that artifact is inspected.


## Exact-HEAD Android SAF DocumentsProvider instrumentation failure and fixture correction — 2026-12-18

GitHub Actions run [#478](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50343887839) on `5a771bfbac9903ef367136578eef51424e2d9ac1` completed FAILURE. Android build, JVM unit tests, and interchange passed. API 36 instrumentation executed 58 cases: 55 passed and 3 failed, all in `AndroidMediaAssetImporterTest` during test-instance setup because `AppPrivateMediaStore.<init>` threw `IllegalStateException: App-private media directory is unavailable`. The 27 Room, 10 decoder, 7 private-store, 1 process-kill, 5 coordinator, and 5 project-lifecycle cases passed. Android JUnit artifact 17249485068 was downloaded and inspected. The three failures occurred before DocumentsProvider import assertions ran.

Corrective test-only patch: `0ec97ff83c6a9f6d72745b22d80c576c2a5170fa`. Store construction is deferred to `@Before`; each test gets a unique app-private filesDir through a ContextWrapper; cleanup removes the isolated directory. Production media-store code and acceptance assertions were not weakened. Exact-HEAD validation is pending GitHub Actions run [#488](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50345428268) and its JUnit artifact. Do not promote SAF DocumentsProvider coverage until all three tests pass on the exact commit.


## Android SAF importer fixture correction — pending exact-HEAD validation — 2026-12-19

Runs #488 and #489 completed FAILURE. Inspected Android JUnit artifacts `17249830417` and `17248956754` each report 55/58 API 36 instrumentation tests passing; all three `AndroidMediaAssetImporterTest` failures occur during fixture setup with `FileNotFoundException`/`ENOENT` because instrumentation `context.cacheDir` is absent. JVM tests passed 42/42. Test-only patch `c5ec3f6c551eddcf4e4137cc139b061bf4c33247` creates and verifies that cache directory before fixture writes; follow-up `52bab9a5e04483776bc5f6b1c694fc22ad2f4daa` applies 15-second timeouts to all three provider cases. Exact-commit runs #492 and #493 are still in progress at Android assemble/interchange; instrumentation has not started. Android CircleCI contexts are pending. The patch is NOT_VERIFIED until its JUnit artifact is inspected. Physical Android SAF chooser/provider/device validation remains a separate required gate; Firefox/Safari and browser quota/eviction remain NOT_RUN. LAB-04 PARTIAL; Phase 1 ACTIVE/BLOCKED; Phases 2–5 LOCKED.


## Android DocumentsProvider fixture root cause and replacement — 2026-12-19

- Exact JUnit evidence from GitHub Actions run #492 (source SHA `c5ec3f6c551eddcf4e4137cc139b061bf4c33247`, artifact `17249512218`) and run #493 (source SHA `52bab9a5e04483776bc5f6b1c694fc22ad2f4daa`, artifact `17250615089`) shows the same result: JVM unit tests 42/42 passed; API 36 instrumentation 55/58 passed; three `AndroidMediaAssetImporterTest` setup failures occurred before importer assertions.
- The actual exception was `IllegalStateException: Unable to create instrumentation cache directory: /data/user/0/com.cinebeat.android.test/cache`. The previous `mkdirs()` check did not establish a writable fixture location; adding a check around the same cache directory in commit `c5ec3f6` did not resolve it. The 15-second test timeouts in `52bab9a` are retained.
- Test-only correction on the active branch: commit `258ed8a2c6242d732d745bf38f9d3712ebb02329` moves provider fixture files to a dedicated private directory created with `Context.getDir(..., MODE_PRIVATE)`; commit `ed90e175753c34fcdc293adc4439fef3fbb134c9` makes the test DocumentsProvider resolve that same directory. The fixture is removed during test cleanup. Production importer/store code and acceptance assertions were not changed.
- Exact-HEAD GitHub Actions run #499 (`50348530848`) is running on `ed90e175753c34fcdc293adc4439fef3fbb134c9`. Desktop, Native DSP, Publishing Contract, and Test Lab Catalog jobs are SUCCESS; Android assemble/interchange is still IN_PROGRESS. CircleCI currently has 4/6 contexts SUCCESS, Android PENDING, and Project Interchange Verify not yet reported. Do not mark the three provider tests VERIFIED until the exact-HEAD JUnit artifact is inspected and both CI systems finish on the same SHA.
- LAB-04 remains PARTIAL; Phase 1 remains ACTIVE/BLOCKED; Phases 2–5 remain LOCKED. Physical Android `ACTION_OPEN_DOCUMENT` picker/provider/device validation and Firefox/Safari codec plus IndexedDB quota/eviction coverage remain open. No merge, release, force-push, or default-branch modification.


## CI follow-up — Android DocumentsProvider fixture validation — 2026-12-19

- GitHub Actions run #499 on source commit `ed90e175753c34fcdc293adc4439fef3fbb134c9` passed Android assemble, JVM unit tests, and Android/Desktop interchange. The API 36 emulator is now executing `:app:connectedDebugAndroidTest`; the job remains IN_PROGRESS and its JUnit artifact is not yet available.
- CircleCI reports 6/6 SUCCESS contexts on the same source SHA, including Android and Project Interchange Verify. CircleCI does not replace the API 36 emulator instrumentation evidence.
- Documentation HEAD `0d0d3fa0e3b93e2d54768224ca2fe83ff1e36109` also has CircleCI 6/6 SUCCESS. GitHub Actions run #500 remains IN_PROGRESS in its Android job before instrumentation.
- The three DocumentsProvider importer tests remain NOT_YET_VERIFIED until run #499's JUnit artifact is downloaded and inspected. Do not promote their acceptance status based on build/interchange or CircleCI status alone.
- Remaining LAB-04 scope includes physical `ACTION_OPEN_DOCUMENT` and OEM/cloud/removable-storage provider/device validation, Firefox/Safari codec parity, and IndexedDB quota/eviction. LAB-04 remains PARTIAL; Phase 1 ACTIVE/BLOCKED; Phases 2–5 LOCKED.


## Android SAF DocumentsProvider permission-boundary correction — 2026-12-19

- Exact source/test checkpoint before patch: `21528d87ab2ef2046b04604d71adc3ae1eb3d3e0`. GitHub Actions run #50350086044 completed FAILURE. Inspected Android JUnit artifact 17252145396 (SHA-256 `d975fad81275f611c59caec0c57f7be50a645f34d2278f21977d80bdd07c9b9a`): 58 instrumentation tests, 55 passed, 3 failed, 0 skipped. All three failures were in `AndroidMediaAssetImporterTest` before importer assertions, at `grantUriPermission`, with `SecurityException: UID 10216 does not have permission to content://com.cinebeat.android.test.audio.documents/...`.
- The preceding target-app-context-only patch moved fixture setup to the target application but also attempted to grant a test-provider URI from the target app UID. The provider is declared in the androidTest manifest and the URI grant must be issued by the instrumentation/provider-owning context. Do not describe this as an importer production defect.
- Test-only correction is now implemented in commits `f68dbd00eb29c4870c1a0502fbf674122373da02`, `49bf3f27e6959a2e5db8e9f96a4c69dac0dd33a6`, and `76b2b8f6ab37610375b56edf9f6cd485cbc35990`: keep the target application context for `ContentResolver` and isolated media storage; use `InstrumentationRegistry` context to own the provider fixture directory and issue/revoke the URI grant to the target package; make the provider resolve fixture files from its own package `filesDir`; use the target app resolver consistently in all three importer tests. The fixture directory is explicitly created and checked with `mkdirs()` rather than relying on `Context.getDir` behavior observed failing on the earlier test package path.
- Production importer, private media store, persistence logic, and acceptance assertions are unchanged. The DocumentsProvider remains declared with `MANAGE_DOCUMENTS` and URI-grant support; no production permission policy was weakened.
- Source patch HEAD: `76b2b8f6ab37610375b56edf9f6cd485cbc35990`. GitHub Actions run #50431299863 was QUEUED at the latest observation; exact-HEAD instrumentation/JUnit is NOT_RUN pending run completion. CircleCI exact-HEAD statuses have not yet been observed. Do not mark the provider tests VERIFIED until the API 36 JUnit artifact is inspected.
- LAB-04 remains PARTIAL; Phase 1 ACTIVE/BLOCKED; Phases 2–5 LOCKED. Physical Android `ACTION_OPEN_DOCUMENT` with OEM/cloud/removable-storage providers and device validation remain external acceptance requirements. Desktop Firefox/Safari codec parity and IndexedDB quota/eviction remain NOT_RUN.


## Desktop IndexedDB quota rollback coverage — 2026-12-19

- Added deterministic quota-failure coverage in `tests/desktop_media_store_test.mjs` (source commit `a382b8642c1fdbbc21561b3d563242173f8bfff1`). The fake IndexedDB can now inject a `QuotaExceededError` on asset insertion and preserves the transaction error for realistic abort propagation.
- The new test asserts the store maps quota exhaustion to `DesktopMediaStoreError.code === "STORAGE_QUOTA"`, leaves the project audio reference and timeline unchanged, and stores no partial asset. This is deterministic unit-test coverage only; it does not prove real browser quota/eviction behavior.
- Browser quota/eviction and cross-browser codec parity (Firefox/Safari) remain NOT_RUN. Chromium browser persistence smoke remains separately evidenced by its earlier exact-commit CI run.
- This test-only change does not alter production media-store code. Exact-HEAD Node/Chromium CI on the updated branch is pending; do not promote the browser quota/eviction criterion based on the fake IndexedDB test.


## Real Chromium IndexedDB quota-boundary integration test — 2026-12-19

- Added a real-browser quota failure scenario to `tests/desktop_browser_smoke_test.mjs` in source commit `6340ad11d4f07f1ea70e5b260ff0ec714809bca3`. The test uses the Chromium DevTools Protocol `Storage.getUsageAndQuota` and `Storage.overrideQuotaForOrigin` to force a one-byte origin quota, attempts a valid audio import, then verifies `STORAGE_QUOTA`, unchanged project audio/timeline, and zero project-scoped asset rows. The quota override is reset in the test cleanup path.
- This is an automated Chromium quota-exhaustion test, not proof of browser eviction policy, physical disk exhaustion, or Firefox/Safari behavior. Those remain NOT_RUN. The deterministic fake-IndexedDB quota test from commit `a382b8642c1fdbbc21561b3d563242173f8bfff1` remains in place as a separate unit-level check.
- Exact-HEAD GitHub Actions run #50431831529 on `6340ad11d4f07f1ea70e5b260ff0ec714809bca3` was QUEUED at the latest observation; this integration test is IMPLEMENTED_NOT_VERIFIED pending the browser job result. No promotion of LAB-04 is permitted until the result is inspected.


## Chromium quota test correction — constrained profile filesystem — 2026-12-19

- Prior browser run #50431831529 on source SHA `6340ad11d4f07f1ea70e5b260ff0ec714809bca3` passed all 61 Desktop Node tests but failed the browser quota scenario. The artifact/log showed `Storage.getUsageAndQuota` reporting an active one-byte DevTools quota override while the IndexedDB import still succeeded, creating the project audio reference and one asset row. This is an observed result; the reason the override did not induce an IndexedDB write failure on that runner is not established. The CDP override-based assertion has been removed rather than weakening the expected behavior.
- Replacement test is implemented in `tests/desktop_browser_smoke_test.mjs`: Chrome's user-data profile is placed on a bounded 64 MiB tmpfs in GitHub Actions or the 64 MiB `/dev/shm` volume in CircleCI. The browser attempts to import a valid 42,000,044-byte stereo PCM WAV (21,000,000 decoded samples, within the 40,000,000 sample policy) and must receive `STORAGE_QUOTA`; the project audio/timeline and project-scoped asset count must remain unchanged. The test requires the bounded profile environment and refuses to silently skip in CI.
- GitHub Actions now creates and cleans up the 64 MiB tmpfs around the browser test. CircleCI Desktop now uses the Node browsers image plus the pinned Browser Tools orb and runs the same browser test against `/dev/shm`. This also closes the prior CircleCI gap where browser smoke was not executed.
- Source/CI commits: `60baff5e5ca3900e7c881a8a3eee3c4670013a40`, `442912176b36b7e54ce717143fffa0e17ed29a2e`, `d221e85ba0b70211d0f74aef3c2a1bc58ffc0cfd`, `07f19473ffe2a56c50e77c5a2ae814bdbc8fd321`. Exact-HEAD validation is pending; the bounded-storage test remains IMPLEMENTED_NOT_VERIFIED. If the browser profile filesystem is not in the required size range, CI must fail with the observed capacity rather than silently skip.
- Real eviction policy, cross-browser Firefox/Safari behavior, and physical Android ACTION_OPEN_DOCUMENT/OEM/cloud/removable-storage validation remain NOT_RUN. LAB-04 and Phase 1 remain PARTIAL/BLOCKED.


## CI reconciliation after bounded Chromium quota test — 2026-12-19

- GitHub Actions run #50432235795 on source SHA `07f19473ffe2a56c50e77c5a2ae814bdbc8fd321`: Desktop job SUCCESS, including Node unit tests, Chromium browser smoke, bounded-profile quota exhaustion, cleanup, and production build. Browser evidence from the job log: Chrome `159.0.8154.58`; quota WAV `42,000,044` bytes; `STORAGE_QUOTA`; project audio reference `null`; timeline tracks `0`; project-scoped asset rows `0`. This verifies quota failure mapping and atomic rollback on the GitHub Actions runner.
- The CircleCI attempt to add the same browser smoke to the Docker Desktop job (Node browsers image + Browser Tools orb + `/dev/shm`) produced a FAILURE context on source SHA `07f19473ffe2a56c50e77c5a2ae814bdbc8fd321`. The available GitHub status connector exposes only the failure state and job URL; CircleCI job logs are not accessible through the connected tools, so the failure cause is UNKNOWN and must not be guessed.
- To restore the last known passing CircleCI scope without weakening the product test, the CircleCI-only browser additions were reverted in commit `4dc223a0d7e8f3de85ded635b5477dc15f4588e4`: the original `cimg/node:22.12.0` desktop unit/build pipeline is restored. GitHub Actions remains responsible for the real Chromium quota integration. CircleCI exact-HEAD status on `4dc223a0d7e8f3de85ded635b5477dc15f4588e4` is pending.
- The real browser quota test is VERIFIED only on GitHub Actions source SHA `07f19473ffe2a56c50e77c5a2ae814bdbc8fd321`. The latest branch HEAD is now `4dc223a0d7e8f3de85ded635b5477dc15f4588e4`; exact-HEAD GitHub Actions and CircleCI must still be checked before the Phase 1 gate can use this evidence.
- CircleCI does not currently run the browser quota integration test. Do not claim browser parity between pipelines. Firefox/Safari and browser eviction policy remain NOT_RUN. Physical Android ACTION_OPEN_DOCUMENT/OEM/cloud/removable-storage validation remains NOT_RUN.


## Android DocumentsProvider fixture moved to pipe streaming — 2026-12-19

- Android instrumentation run #50431299863 on source SHA `76b2b8f6ab37610375b56edf9f6cd485cbc35990` completed FAILURE. Inspected artifact `android-unit-test-reports` (artifact ID 17286546313): the two provider tests failed in `@Before` because the test APK could not create `/data/user/0/com.cinebeat.android.test/files/cinebeat-documents-provider-fixtures`. The earlier `getDir` and explicit `filesDir/mkdirs` approaches are both rejected; this is test fixture storage, not production importer behavior.
- Replaced filesystem-backed provider fixtures with deterministic in-memory payload generation streamed through `ParcelFileDescriptor.createPipe()`. Document IDs select payload size, byte pattern, display name, and whether `COLUMN_SIZE` is reported. The provider writer runs on a daemon thread and tolerates early reader close when the importer enforces its byte limit.
- Test class no longer creates or cleans a provider fixture directory. It still uses the instrumentation context to grant/revoke the URI to the target app, the target app ContentResolver for import, and the app-private isolated media store for copied files. Production importer and storage code are unchanged.
- The unknown-size overflow case now explicitly returns no `COLUMN_SIZE` and sends a payload larger than `maximumBytes`, so the test exercises streaming enforcement rather than preflight size rejection. The known-size fixture and exact-byte successful imports remain covered.
- Source commits: `887c1515da03975e5e0f97dcd97bec60946b5dbd`, `561e43199fbea9f770275f349520eafc86dd14ad`, `9bb3e5fb334c3d9de7e86a78e0d0ebf32c64dead`, `394106bb4a7264cd98472c45808a23115bf28fd1`. Exact-HEAD GitHub Actions run #50432851587 was QUEUED at latest observation; CircleCI contexts were PENDING. The pipe-based provider tests remain IMPLEMENTED_NOT_VERIFIED until API 36 JUnit is inspected.
- LAB-04 remains PARTIAL; Phase 1 ACTIVE/BLOCKED; Phases 2–5 LOCKED. Physical Android ACTION_OPEN_DOCUMENT/OEM/cloud/removable-storage validation remains NOT_RUN.


## Android DocumentsProvider URI-grant ownership correction — 2026-12-19

- API 36 instrumentation run #50432851587 on source SHA `394106bb4a7264cd98472c45808a23115bf28fd1` compiled and executed the pipe-backed provider tests, but all three importer tests failed at `Context.grantUriPermission` with `SecurityException`: instrumentation UID `10216` was not authorized to grant the provider URI. JUnit artifact `android-unit-test-reports` ID `17286124845` records the failure at `AndroidMediaAssetImporterTest.grantReadPermission`; this is a URI-grant ownership issue, not a pipe read or importer-copy failure.
- The test provider is now registered only in the Debug app variant (`android/app/src/debug/AndroidManifest.xml`) and implemented in `src/debug/java`; it is absent from the Release variant. The test APK requests grant/revoke through the exported debug provider's narrow `ContentProvider.call` interface. The provider executes `grantUriPermission`/revoke in its owning process, grants only to the expected instrumentation package, and validates the URI authority. The provider is test-only and does not change production importer behavior.
- The instrumentation test now verifies the instrumentation package identity, asks the provider owner to grant the URI to that package, imports through the target app ContentResolver, and revokes through the same owner endpoint during cleanup. The pipe-streamed deterministic payloads remain; the unknown-size overflow case still omits `COLUMN_SIZE` and must fail at the streaming byte limit.
- Source commits for this correction: `b08067f62abc89b15f98f99b11d8ec851f4ed8ca`, `25a5dc206aa5b4d98690e876cd85c9942c3aaedf`, `f5a75648a6c2ee553a15b4fc8e481993a1ab8193`, `504eba0d86180c8b9a47570045e1dea28c9ad39f`, `714b54732e8037790deb6b6927de6a39ca55f476`, `6caefb22507aac3429b061d836ee9c0f79be4172`, `d193b8eabac3563ad96448b1e519ba97cbdfb4ac`, `0232ccc06751227b868ec424af1b30d3ce647afd`, `aadad7c9d81fcb7719ad8c1774779d59ce35b070`, `291913c9d6ca2e41bd3174f7001691c8e547a22d`, `da510b6ae55e471ecd7192b68f07ea80edea7933`, `8a1f5b30497136635c76b55cdb6a53e24e088a05`, `a437bbd5c29d19dbd3a745550da2b639dd26d406`.
- Exact-HEAD GitHub Actions run #50433910949 was QUEUED at latest observation; CircleCI contexts were pending. The owner-issued URI-grant tests remain IMPLEMENTED_NOT_VERIFIED until API 36 JUnit is inspected. LAB-04 remains PARTIAL and Phase 1 BLOCKED.
- This provider fixture does not exercise the Android system picker. Physical ACTION_OPEN_DOCUMENT and OEM/cloud/removable-storage provider validation remain NOT_RUN.


## Debug provider access hardening — signature permission — 2026-12-19

- The Debug-only DocumentsProvider now declares app-specific signature permission `com.cinebeat.android.permission.TEST_DOCUMENTS_PROVIDER`; the instrumentation APK requests that permission in `android/app/src/androidTest/AndroidManifest.xml`. The provider is therefore not anonymously callable by arbitrary apps in Debug builds. Release variant remains unaffected because the provider class/registration live only under `src/debug`.
- The provider's restricted `ContentProvider.call` interface grants/revokes URI read access from the provider owner process to the expected instrumentation package only. The importer still opens the URI through ContentResolver, and the provider streams deterministic payloads through a pipe. This is a test fixture, not production SAF picker implementation.
- Signature permission wiring was added in source commits `151f3b83ed409b6d73c566a5fbbd7a42401af73b` and `3421a706ae9cb9f9ecd9a1d4101c62b2929be508`. Exact-HEAD API 36 instrumentation and signature-permission installation are pending; do not mark provider tests VERIFIED until the JUnit artifact is inspected.


## URI grant test caller identity alignment — 2026-12-19

- The provider-owner grant endpoint issues the read grant to the instrumentation package. The importer test now uses `InstrumentationRegistry.getInstrumentation().context.contentResolver` for both the provider call and the importer, so the Binder caller identity matches the package receiving the URI grant. The private media store remains rooted in the target app's isolated files directory; production importer code remains unchanged.
- Candidate source commit: `e01c9d0d6c6a05e882882245a4ea8c3dae38120c`. Exact-HEAD GitHub Actions/CircleCI validation and API 36 JUnit are pending. The test provider is Debug-only and signature-permission protected.


## CINEBEAT — instrumentation URI caller consistency correction — 2026-12-19

- Source patch commit: `20f3994d4e38302e3bc1bade187d8a43cb3d7519` on `work/cinebeat-foundation`.
- Forensic inspection of the current Android test source found a remaining inconsistency after the provider-owner URI-grant patch: `copiesAudioFromDocumentsProviderIntoPrivateStorage` used the instrumentation ContentResolver, but the unknown-size success and over-limit cleanup tests still used the target-app ContentResolver. The provider explicitly grants URI read permission to `com.cinebeat.android.test` (the instrumentation package), so those two calls did not use the UID/package receiving the grant.
- Corrected both remaining importer invocations to use `instrumentationContext.contentResolver`. The isolated media store remains rooted in the target app's private files directory; only the ContentResolver caller was aligned. Provider grant/revoke still executes in the Debug provider's owner process through its signature-protected call endpoint. No production importer/storage code or acceptance assertion was changed.
- This is a source-level diagnosis/correction, not a test result. The preceding exact-HEAD workflow #50434840566 was still running against ancestor SHA `d9b8e7ba39abe6c20a3b901950f933315f5aed5e` when inspected; its validator had passed, but Android instrumentation had not yet completed. New patch SHA `20f3994d4e38302e3bc1bade187d8a43cb3d7519` requires its own GitHub Actions, CircleCI, and API 36 JUnit verification.
- LAB-04 remains PARTIAL; Phase 1 remains ACTIVE/BLOCKED; Phases 2–5 remain LOCKED. Physical `ACTION_OPEN_DOCUMENT`/OEM/cloud/removable-storage validation, browser eviction policy, Firefox/Safari codec parity, and other declared adversarial/resource-boundary gaps remain NOT_RUN or open as previously recorded.


## Android instrumentation false-green guard and logcat capture — 2026-12-19

- JUnit artifact `android-unit-test-reports` ID `17287697826` from GitHub Actions run #50434053343 on source SHA `c14b54421a461bf37bf96b52d4496376fadc281d` contains only one test case: `testRunFailed`, with `Instrumentation run failed due to Process crashed.` The Gradle step nevertheless returned exit code 0 and the job was marked SUCCESS. This is a verified CI false-green condition; no instrumentation testcases actually ran in that artifact.
- The same process-crash report recurred in run #50434446938 on source SHA `d87c3b31427aed6c0b60a900e126a71799377d6a`. The current JUnit report contains no fatal stack/logcat details, so the crash root cause remains UNKNOWN.
- Added `scripts/ci/verify_android_instrumentation_results.py`: it requires at least 58 testcases, all seven expected instrumentation test classes, zero failures/errors/skips, and valid JUnit XML. It explicitly rejects the one-test `testRunFailed` report even when Gradle exits 0. Added Python unit tests in `tests/android_instrumentation_report_test.py` for complete, crashed, failed, skipped, and missing-report cases.
- Updated GitHub Actions emulator script to capture `adb logcat -d -v threadtime` into the Android test artifact before emulator teardown, and added an `if: always()` JUnit verification step before artifact upload. This makes missing/crashed/incomplete instrumentation a hard CI failure and preserves logs for diagnosis.
- CI/test commits: `c3dd49ed40e9a77452181f2cd9f3aa68ddccd0fc`, `c2ca1b09e315c85df3048559925a1b4c03185e87`, `9109ed5e9818a17e111463507a587cc49149269a`. Exact-HEAD GHA/CircleCI validation is pending. LAB-04 remains PARTIAL; Phase 1 BLOCKED.


## Instrumentation report validator unit tests — 2026-12-19

- Added `tests/android_instrumentation_report_test.py` to verify the JUnit gate accepts a complete 58-test/seven-class suite and rejects process-crash, failure, skip, and missing-report cases. The test file is discovered by the repository's existing `*_test.py` Python test pattern.
- Exact CI candidate now includes the validator, its unit tests, logcat capture, and always-run JUnit gate at commit `9a6116abf78c1bbe82f7862d082230d6793fa4aa`. GitHub Actions run #50435493839 was QUEUED at the last observation; exact-HEAD CircleCI contexts were pending.
- The current emulator crash remains UNKNOWN pending logcat from the next instrumentation run. LAB-04 PARTIAL; Phase 1 BLOCKED.


## Android instrumentation report gate test coverage and Python suite recovery — 2026-12-19

- The earlier Publishing Contract test failure was reproduced from GitHub Actions run #50435493839: the test fixture called `results_dir.mkdir()` even though `TemporaryDirectory` had already created it. The actual fix was committed in `7c746c781467ac5153286d6088371292b6cdd031`; current repository test no longer makes the redundant call.
- CircleCI Publishing Contract is SUCCESS on current candidate branch HEAD `4609a1ade877290d66760dfcdcb37633766fa5e7`; Test Lab Catalog and Desktop are also SUCCESS, Native Audio/Android still pending. The prior GHA log showed the remaining publishing-contract tests passed, with only the fixture setup error.
- Expanded `tests/android_instrumentation_report_test.py` to nine cases: complete suite, process crash, JUnit failure, JUnit error, skipped test, incomplete required class, malformed XML, nonzero Gradle exit code, and missing report. Local Python validation of the advisory and instrumentation report tests: 23 tests PASS; exact-HEAD CircleCI Publishing Contract is the authoritative full-suite CI evidence.
- Exact-HEAD GitHub Actions run #50436211342 was QUEUED at latest observation. Android instrumentation false-green guard remains NOT_VERIFIED until this run captures logcat and the JUnit report passes the strict validator. LAB-04 PARTIAL; Phase 1 BLOCKED.


## JUnit false-green fixture replay — validator behavior confirmed — 2026-12-19

- Replayed the previously uploaded Android JUnit artifact `17287697826` from run #50434053343 through the repository's `verify_android_instrumentation_results.py` validator in the working container. The validator exited `1` as intended and reported: only 1 instrumentation testcase versus minimum 58; all seven required test classes missing; and `testRunFailed` with `Instrumentation run failed due to Process crashed`.
- This confirms the strict validator rejects the exact false-green artifact that earlier CI marked SUCCESS. It does not identify the emulator crash root cause. The current API 36 rerun must still capture logcat and pass the full suite before LAB-04 can advance.
- Exact-HEAD GitHub Actions #50436283295 was still running at latest observation; CircleCI on current documentation HEAD had Test Lab Catalog, Publishing Contract, Desktop, Native Audio SUCCESS and Android PENDING.


## Emulator script shell-scope correction — 2026-12-19

- GitHub Actions run #50436283295 on SHA `c272087f42475cab34dc3fed37068d06d66232fe` booted API 36 successfully, then failed before instrumentation because the `android-emulator-runner` action executed each line of the multiline `script` input in a separate `sh -c`. The standalone `cd android` therefore did not persist; `./gradlew` ran from repository root and failed with `/usr/bin/sh: 1: ./gradlew: not found`. The JUnit validator correctly failed because no connected-test result directory existed.
- Corrected the runner script in `.github/workflows/ci.yml` to execute the complete sequence in one persistent `bash -euo pipefail -c` shell: change to `android`, run `:app:connectedDebugAndroidTest`, capture the Gradle exit code, save emulator logcat, and return the original Gradle status. The independent JUnit validator remains an always-run hard gate.
- This failure was a CI shell-scope defect, not an Android app crash. The prior synthetic `testRunFailed` artifact remains separate historical evidence; the actual API 36 test run has still not completed on the corrected script.
- Workflow fix commit: `e063258b39dcc129ea5424cf2acfeab355acc1d3`. Exact-HEAD rerun pending. LAB-04 PARTIAL; Phase 1 BLOCKED.


## Exact-HEAD Android DocumentsProvider permission diagnosis — 2026-12-19

- Repository source HEAD at this record: `55167278ec129a68a8e982a92634d2d0ccb50c41` on `work/cinebeat-foundation`.
- GitHub Actions run [#50437010930](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50437010930) on ancestor `a3c394767174a27061a06de8494435faa7dd89ef` failed the strict instrumentation gate. The uploaded Android artifact `17289315505` was downloaded and inspected; logcat shows the exact fatal exception `SecurityException: Provider must be protected by MANAGE_DOCUMENTS` during `TestAudioDocumentsProvider.attachInfo`. The API 36 emulator booted, but no actual instrumentation testcase ran.
- Root cause is the debug manifest's custom signature permission on a class extending `DocumentsProvider`; Android requires the provider declaration to use `android.permission.MANAGE_DOCUMENTS`.
- Implemented correction: commit `76ddedfdda02c0351ea14e504abb9134050dc32f` assigns the platform permission to the DocumentsProvider, introduces a separate debug-only signature-protected grant/revoke ContentProvider, and switches instrumentation control calls to its dedicated authority. Commit `55167278ec129a68a8e982a92634d2d0ccb50c41` explicitly unwraps the nullable Bundle before reading arguments.
- Exact-HEAD GitHub Actions run [#50444740456](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50444740456) was QUEUED at this record. CircleCI statuses on the new source HEAD were not yet complete. Android instrumentation, test artifact inspection, and exact-SHA two-provider green status remain NOT_RUN/pending. LAB-04 PARTIAL; Phase 1 BLOCKED; Phases 2–5 LOCKED.


## Exact-HEAD verification — 37ef81a45e1e289913b8081f72f7977b47c4b9ce — 2026-12-19

- Exact-HEAD verification — 37ef81a45e1e289913b8081f72f7977b47c4b9ce (2026-12-19): GitHub Actions run #50450487794 completed SUCCESS (5/5 jobs). Android debug build and JVM tests passed; inspected artifact 17294651393 confirms JVM 42/42 across six suites and API 36 connected instrumentation 58/58 across seven suites, zero failures/errors/skips, instrumentation exit code 0, and strict JUnit verifier SUCCESS. AndroidMediaAssetImporterTest passed all 3 DocumentsProvider ContentResolver cases; AppPrivateMediaStoreTest passed actual bounded-filesystem ENOSPC cleanup; MediaProcessKillRecoveryTest passed actual worker-process-kill recovery; AndroidAudioDecoderValidatorTest passed 10 cases. Emulator logcat contains zero CINEBEAT FATAL EXCEPTION or CINEBEAT ANR markers. Desktop job passed 65/65 Node tests, TypeScript and Vite production build, Chromium 159.0.8154.58 IndexedDB/Blob import, replacement cleanup and reload restoration (8,864 bytes, 100 ms); real 64 MiB profile quota test returned STORAGE_QUOTA for a 42,000,044-byte WAV and preserved null project audio, zero timeline tracks, and zero project-scoped assets. Native DSP CTest 1/1 passed; Publishing Contract Python tests 44/44 passed; Test Lab Catalog passed; Android/Desktop interchange passed. Android SBOM CycloneDX 1.6 has 272 components/273 dependency records; Desktop SBOM CycloneDX 1.5 has 27 components/28 dependency records; no missing component versions. CircleCI exact-SHA contexts are 6/6 SUCCESS. This evidence does NOT close physical Android system ACTION_OPEN_DOCUMENT and OEM/cloud/removable-storage provider/device matrix, browser eviction policy, or Firefox/Safari codec/runtime parity. LAB-04 remains PARTIAL; Phase 1 ACTIVE/BLOCKED; Phases 2–5 LOCKED. Local Gradle NOT_RUN.
- The latest desktop persistence activation correction is verified on this exact SHA: `navigator.storage.persist()` is invoked synchronously from the initiating project-create/audio-import action. Chromium returned `denied` in headless CI, and the app correctly kept local import/reload functional while displaying the eviction warning. This is a denied-path verification, not proof of a persistent grant.
- Do not promote LAB-04 based solely on CI: real physical Android system-picker/provider coverage and the browser runtime/eviction matrix remain mandatory.


## Android physical-device validation artifact

- CI now publishes the assembled debug APK as `android-debug-apk-<exact-commit-sha>` for 14 days, even when a later instrumentation step fails. This makes the exact tested binary available for the still-required physical-device acceptance matrix.
- Artifact availability is not evidence that physical validation has passed. Record device manufacturer/model, Android version/API, provider type (local/OEM/cloud/removable), selected URI metadata, import/cancel/revoke behavior, and app-private asset verification for each test.
- Required manual matrix remains open until evidence from physical devices is attached: Android system `ACTION_OPEN_DOCUMENT`, OEM provider, cloud provider, removable storage, cancellation, unknown-size streaming, and process interruption/recovery.


## Exact-HEAD verification — 81aab7ae088d25ad4f8d7e20dcc8ecbd225b23cc — 2026-12-19

- Working branch HEAD: `81aab7ae088d25ad4f8d7e20dcc8ecbd225b23cc` (`work/cinebeat-foundation`). This supersedes earlier statements that the same source checkpoint was still running.
- GitHub Actions run [#50452585136](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50452585136) completed SUCCESS 5/5 jobs on this exact SHA: Publishing Contract, Native DSP, Android debug build/unit/instrumentation, Test Lab Catalog, and Desktop typecheck/production build.
- CircleCI commit statuses are 6/6 SUCCESS on the same SHA: publishing-contract, desktop, native-audio, test-lab-catalog, android, and project-interchange-verify.
- Inspected the Desktop job log (job 155673876040): Node test suite 66/66 passed, including the regression proving `StorageManager.persist()` is invoked synchronously in the initiating call stack before awaiting and memoized thereafter. TypeScript and Vite production build passed.
- Chromium 159.0.8154.58 smoke passed IndexedDB/Blob import, replacement cleanup, reload restoration (8,864 bytes; 100 ms), and bounded-profile quota rollback. The 42,000,044-byte WAV returned `STORAGE_QUOTA`; project audio remained null, timeline track count 0, and asset count 0. Browser persistence request returned `denied`; normal local storage remained functional. This is denied-path evidence, not proof of a persistence grant or browser-managed eviction behavior.
- Android job and Native DSP job completed SUCCESS. Android JUnit report details are recorded only where separately inspected; this checkpoint does not add new test counts beyond the verified artifact evidence.
- LAB-04 remains PARTIAL; Phase 1 ACTIVE/BLOCKED; Phases 2–5 LOCKED. Remaining external acceptance: physical Android system `ACTION_OPEN_DOCUMENT` and OEM/cloud/removable-storage provider/device matrix; browser-managed eviction behavior; Firefox/Safari codec/runtime parity. No merge, release, force-push, or default-branch change.


## Test-artifact inspection addendum — source SHA 81aab7ae088d25ad4f8d7e20dcc8ecbd225b23cc — 2026-12-19

- Downloaded and inspected Android artifact [17295746499](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50452585136/artifacts/17295746499): JVM unit tests 42/42 across six suites; API 36 connected instrumentation 58/58 across seven required suites; zero failures, errors, or skipped tests. Strict JUnit verifier logged `ANDROID INSTRUMENTATION VERIFIED`; instrumentation task and job succeeded. Captured emulator logcat contains zero CINEBEAT FATAL EXCEPTION and zero CINEBEAT ANR markers.
- Publishing Contract job log: Python unittest discovery ran 44 tests; all passed.
- Native DSP job log: CTest 1/1 passed (100%).
- Test Lab Catalog job log: manifest validator reported 12 labs validated (5 partial, 7 scaffolded); immutable action pins and advisory-exception registry validators passed.
- Desktop job log: Node test suite 66/66 passed; TypeScript/Vite production build passed; Chromium import/reload/replacement and quota rollback smoke passed.
- These are results for source/test SHA `81aab7ae088d25ad4f8d7e20dcc8ecbd225b23cc`, not the later documentation-only HEAD. The manifest validator's reported lab counts describe the manifest at that source/test SHA; the later manifest evidence addendum preserves LAB-04 as PARTIAL.


## Exact-HEAD CI and artifact verification — 2026-12-19 — 8c525f4ec11d576ef04d2d157f27bc295b04ab0d

- GitHub Actions [run #50471508174](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50471508174) completed SUCCESS 5/5 jobs on exact source SHA `8c525f4ec11d576ef04d2d157f27bc295b04ab0d`.
- CircleCI commit statuses completed SUCCESS 6/6 on the same exact SHA: publishing-contract, test-lab-catalog, desktop, native-audio, android, and project-interchange-verify.
- Android build/interchange step succeeded; API 36 emulator instrumentation succeeded; strict verifier logged `ANDROID INSTRUMENTATION VERIFIED` and `tests=58`. Downloaded JUnit artifact [17303173756](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50471508174/artifacts/17303173756) was inspected: JVM unit tests 42/42 across six suites; instrumentation 58/58 across seven suites; zero failures, errors, or skips. Instrumentation suite counts: Room repository 27, decoder 10, DocumentsProvider importer 3, app-private store 7, process-kill recovery 1, import coordinator 5, project lifecycle 5.
- Instrumentation covers actual worker-process-kill recovery, real filesystem ENOSPC cleanup, full-track decode of declared audio fixtures, malformed/truncated media corpus, provider ContentResolver imports including unknown-size bounded streams, and Room persistence/migration/recovery. This is API 36 emulator evidence; it is not physical system picker/OEM/cloud/removable-storage validation.
- Captured emulator logcat has no CINEBEAT fatal exception or ANR marker. One ANR line belongs to `com.google.android.gms.persistent`, not CINEBEAT.
- Desktop CI passed npm audit, Node suite 66/66, TypeScript/Vite production build, Chromium IndexedDB import/reload/replacement and constrained-profile quota rollback smoke. Native DSP CTest 1/1; Publishing Contract 44/44; Test Lab Catalog and project interchange validators passed.
- APK artifact [17302909399](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50471508174/artifacts/17302909399), Android SBOM [17302574059](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50471508174/artifacts/17302574059), and Desktop SBOM [17302659495](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50471508174/artifacts/17302659495) were uploaded. APK SHA-256 (artifact ZIP digest): `311402ef8c72d4f476c2e5c8dc1356769b4c747d6c5aff75c1bcddc739d8cc9c`.
- LAB-04 remains PARTIAL: physical Android `ACTION_OPEN_DOCUMENT`/provider matrix; browser-managed eviction; Firefox/Safari codec/runtime parity remain unverified. Phase 1 remains ACTIVE/BLOCKED; Phases 2–5 LOCKED.
- Non-blocking warnings observed: Android test references deprecated `MediaCodec.INFO_OUTPUT_BUFFERS_CHANGED`; GitHub Actions reports upstream Node 20 deprecation for pinned actions. Track as maintenance follow-up; no test failure.

## Exact-HEAD verification — a940f0c826e826503013e7d705b098c35081cb2d — 2026-12-19

- GitHub Actions run [#50475734650](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50475734650) completed SUCCESS (5/5 jobs); CircleCI reported 6/6 SUCCESS contexts on the same exact SHA.
- Downloaded and inspected Android JUnit artifact [17305117120](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50475734650/artifacts/17305117120): JVM 42/42 across six suites and API 36 instrumentation 58/58 across seven suites; zero failures, errors, or skipped tests. Suite counts: Room 27, decoder 10, DocumentsProvider importer 3, app-private store 7, process-kill recovery 1, import coordinator 5, project lifecycle 5. Strict instrumentation verifier passed.
- The exact-HEAD Android evidence includes actual worker-process-kill recovery, bounded-filesystem ENOSPC cleanup, full-track decoding of six declared audio formats (AAC, FLAC, M4A, MP3, Ogg, WAV), 66 deterministic cross-format mutations, and 12 truncated/zeroed fixture variants. Emulator logcat contains zero FATAL EXCEPTION and zero Fatal signal matches; its single ANR marker belongs to com.google.android.gms.persistent, not CINEBEAT.
- Desktop CI passed 66/66 Node tests, TypeScript and Vite production build, and Chromium 159.0.8154.58 IndexedDB/Blob import, replacement cleanup, and reload restoration. The 42,000,044-byte WAV quota scenario returned STORAGE_QUOTA while preserving null project audio, zero timeline tracks, and zero project-scoped assets. Chromium's persistence request returned denied; normal local operation remained functional. This is not proof of browser-managed eviction behavior.
- Publishing Contract passed 44/44 tests; Native DSP CTest passed 1/1; Test Lab Catalog validated 12 labs, immutable action pins, and advisory-exception records. Artifacts: [Android Debug APK 17305400519](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50475734650/artifacts/17305400519), [Android SBOM 17304936840](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50475734650/artifacts/17304936840), and [Desktop SBOM 17304479938](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50475734650/artifacts/17304479938).
- Remaining mandatory external LAB-04 evidence: physical Android system ACTION_OPEN_DOCUMENT and OEM/cloud/removable-storage provider matrix; Firefox/Safari codec/runtime parity; and browser-managed eviction behavior. These remain NOT_RUN. Emulator DocumentsProvider tests and Chromium quota rollback do not substitute for those external scenarios. LAB-04 remains PARTIAL; Phase 1 ACTIVE/BLOCKED; Phases 2–5 LOCKED.


## Exact-HEAD verification — 2026-12-19 — 9386e2a3872040f4f7ee82370e232979e5c50248

- GitHub Actions run [#50476914938](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50476914938) completed SUCCESS, 5/5 jobs, on this exact HEAD. CircleCI commit statuses report 6/6 SUCCESS on the same SHA: publishing-contract, test-lab-catalog, native-audio, desktop, android, and project-interchange-verify.
- Downloaded and inspected Android JUnit artifact [17305428597](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50476914938/artifacts/17305428597): JVM unit tests 42/42 across six suites; API 36 connected instrumentation 58/58 across seven suites; zero failures, errors, or skipped tests. Instrumentation suite counts: Room repository 27, Android decoder 10, DocumentsProvider importer 3, app-private media store 7, worker-process-kill recovery 1, import coordinator 5, project lifecycle 5.
- Captured emulator logcat scan: zero FATAL EXCEPTION and zero Fatal signal matches. Three ANR markers are for com.google.android.gms.persistent, com.google.android.gms, and com.google.android.dialer; none identify CINEBEAT. This is bounded emulator log evidence only.
- Desktop CI completed the Node suite (66/66), TypeScript/Vite production build, Chromium IndexedDB/Blob import, replacement cleanup and reload restoration, and bounded-profile quota rollback. The 42,000,044-byte WAV quota scenario returned STORAGE_QUOTA without mutating project audio, timeline tracks, or project asset rows. Chromium persistence request was denied while local operations remained functional; this does not prove browser-managed eviction behavior.
- Publishing Contract 44/44; Native DSP CTest 1/1; Test Lab Catalog, immutable action-pin, advisory-exception, and Android/Desktop interchange validations passed.
- Exact-HEAD Android Debug APK artifact [17305931091](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50476914938/artifacts/17305931091) was downloaded and inspected. ZIP digest: sha256:8a6269a86c1267096fb86f8d0c419b2278e6a9a173b52fa43cc27a6f148da120. Extracted app-debug.apk: 13,570,319 bytes; SHA-256 cb18a8512686a5c49b35f5dfbb7ab0046c99c24e0951f350b4c1d23bcf5bffb4; APK ZIP integrity check passed. APK creation/integrity does not substitute for physical installation or runtime acceptance.
- Remaining external LAB-04 scenarios remain NOT_RUN: physical Android system ACTION_OPEN_DOCUMENT and OEM/cloud/removable-storage provider/device matrix; Firefox/Safari codec/runtime parity; and browser-managed eviction behavior. LAB-04 remains PARTIAL; Phase 1 ACTIVE/BLOCKED; Phases 2–5 LOCKED. No Phase 2 work, merge, release, force-push, or default-branch change.


## Exact-HEAD verification — 2026-12-19 — `da6f8497895e56a9ae216c6bfa8ad0f83d598491`

- GitHub Actions [run #50482280977](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50482280977) completed SUCCESS, 5/5 jobs. CircleCI exact-SHA statuses are 6/6 SUCCESS: publishing-contract, test-lab-catalog, native-audio, desktop, android, and project-interchange-verify.
- Inspected Android JUnit artifact [17308195274](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50482280977/artifacts/17308195274): JVM 42/42 across six suites and API 36 connected instrumentation 58/58 across seven suites; 100 total tests, zero failures/errors/skips. Strict JUnit verification and report upload passed.
- Instrumentation suite counts: Room repository 27; Android decoder 10; DocumentsProvider importer 3; app-private media store 7; worker-process-kill recovery 1; import coordinator 5; project lifecycle 5.
- Emulator logcat: zero FATAL EXCEPTION and zero Fatal signal. One ANR marker is for com.google.android.gms.persistent, not CINEBEAT. Emulator evidence does not replace physical-device acceptance.
- Desktop CI passed 66/66 Node tests, TypeScript checks, Vite production build, Chromium IndexedDB/Blob import, replacement cleanup/reload restoration, and bounded-profile quota rollback. The 42,000,044-byte WAV returned STORAGE_QUOTA without mutating project audio, timeline tracks, or project-scoped asset rows. Chromium persistent-storage request was denied; this does not prove browser-managed eviction behavior.
- Publishing Contract 44/44; Native DSP CTest 1/1; Test Lab Catalog and Android/Desktop interchange validations passed.
- Android Debug APK artifact [17307084428](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50482280977/artifacts/17307084428): ZIP SHA-256 `280b7218d9107f4ef5c1ed79798901f0030ad447fc18bc4e2c23639cf844b6ab`; extracted app-debug.apk size 13,570,319 bytes; APK SHA-256 `0c4d79d8801d0d694244af12305dabedcec89e3d1808334331636a55a97de4ff`; ZIP integrity check passed. Android SBOM [17307731928](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50482280977/artifacts/17307731928) and Desktop SBOM [17307572147](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50482280977/artifacts/17307572147) were uploaded.
- Automated exact-HEAD CI gate is now VERIFIED. External LAB-04 acceptance remains open: physical Android system ACTION_OPEN_DOCUMENT across OEM/cloud/removable-storage providers; Firefox/Safari codec/runtime parity; browser-managed eviction behavior. These remain NOT_RUN. LAB-04 PARTIAL; Phase 1 ACTIVE/BLOCKED; Phases 2–5 LOCKED. Do not start Phase 2.


## Exact-HEAD evidence reconciliation — 2026-12-19 — `f86cddbb9d31083350bbbf6c3499d52cb3e40c1c`

- Active branch: `work/cinebeat-foundation`; exact branch HEAD at verification: `f86cddbb9d31083350bbbf6c3499d52cb3e40c1c`.
- GitHub Actions [run #50483101089](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50483101089) completed SUCCESS, 5/5 jobs on this exact SHA. Android build/interchange, API 36 instrumentation, strict JUnit verifier and report upload all succeeded.
- CircleCI commit statuses on the same exact SHA: 6/6 SUCCESS (test-lab-catalog, publishing-contract, desktop, native-audio, android, project-interchange-verify). Status records were inspected; CircleCI job logs/artifacts were not independently inspected.
- Android JUnit artifact [17308340611](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50483101089/artifacts/17308340611) downloaded and inspected. JVM unit tests: 42/42 across six suites; API 36 instrumentation: 58/58 across seven suites; zero failures, errors, or skipped tests. Instrumentation exit code was 0. Captured emulator logcat contained zero CINEBEAT FATAL EXCEPTION, Fatal signal, or ANR markers.
- Desktop job passed 66/66 Node tests, TypeScript checks, Vite production build, Chromium IndexedDB/Blob import, replacement cleanup, reload restoration, and constrained-filesystem quota rollback. The 42,000,044-byte WAV returned `STORAGE_QUOTA` without mutating project audio, timeline tracks, or project-scoped asset rows. Chromium persistence request returned denied; this is not proof of browser-managed eviction behavior.
- Publishing Contract: 44/44 tests. Native DSP: CTest 1/1. Test Lab Catalog and Android/Desktop interchange validation passed.
- Android Debug APK artifact [17307378657](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50483101089/artifacts/17307378657) downloaded and inspected. ZIP SHA-256: `0f8987efd6c8ebf9dabdc9ccd44f4d34d1d0de62116a17588c838c0f97b9d3a2`; extracted APK size: 13,570,319 bytes; APK SHA-256: `556ba6e7160f1928f91dfd09484f7ef769bf64be55a3a016537805bc1e2c89b2`; archive integrity passed. Artifact integrity is not physical installation/runtime acceptance.
- LAB-01, LAB-02, LAB-03, and LAB-06 Phase 1 acceptance remain VERIFIED. LAB-04 remains PARTIAL. External scenarios remain NOT_RUN: physical Android system `ACTION_OPEN_DOCUMENT` with OEM/cloud/removable-storage providers; Firefox/Safari codec/runtime parity; and browser-managed eviction behavior.
- Phase 1 remains ACTIVE/BLOCKED. Phases 2–5 remain LOCKED. No source code changed; no merge, release, force-push, or default-branch change was performed.


## Exact-HEAD verification — 2026-12-19 — fe02fa2263033ed87c3a2b2dfba99cb66ad33321

- GitHub Actions [run #50484724189](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50484724189) completed SUCCESS (5/5 jobs) on exact branch HEAD `fe02fa2263033ed87c3a2b2dfba99cb66ad33321`.
- Downloaded and inspected Android JUnit artifact [17308746829](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50484724189/artifacts/17308746829): ZIP integrity passed; Android JVM unit tests 42/42 and API 36 emulator instrumentation 58/58; combined 100/100, zero failures, errors, or skips. Instrumentation suite breakdown: Room repository 27, Android decoder 10, media importer 3, app-private media store 7, process-kill recovery 1, import coordinator 5, project lifecycle 5. Strict JUnit verification and report upload steps completed SUCCESS.
- CircleCI exact-SHA commit statuses: 6/6 SUCCESS (Publishing Contract, Test Lab Catalog, Desktop, Native Audio, Android assemble/unit scope, Project Interchange Verify).
- GitHub Actions jobs: Test Laboratory Inventory, Publishing Contract, Android Debug Build and Unit Tests, Desktop Typecheck and Production Build, and Native DSP — all SUCCESS.
- Artifacts: Android Debug APK [17308647314](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50484724189/artifacts/17308647314); Android SBOM [17308751837](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50484724189/artifacts/17308751837); Desktop SBOM [17308288431](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50484724189/artifacts/17308288431); Android JUnit reports [17308746829](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50484724189/artifacts/17308746829).
- Coverage boundary: this proves emulator-backed Android instrumentation and the exact CI jobs only. It does not prove installation or system `ACTION_OPEN_DOCUMENT` behavior on a physical Android device, OEM/cloud/removable-storage provider interoperability, Firefox/Safari runtime parity, or browser-managed eviction. Those external LAB-04 scenarios remain NOT_RUN. No source-code change was made; Phase 1 remains ACTIVE/BLOCKED and Phases 2–5 remain LOCKED.
