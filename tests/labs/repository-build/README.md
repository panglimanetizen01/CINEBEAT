# LAB-01 — Repository build and dependency integrity

**Status:** `partial`

## Purpose

This laboratory covers repository build and dependency integrity for CINEBEAT.

## Executable entrypoints

- `.github/workflows/ci.yml`
- `.circleci/config.yml`
- `.github/workflows/lab01-bootstrap-artifacts.yml` (hosted generation and artifact validation of official Gradle Wrapper files and npm lockfile)

## CI coverage

- GitHub Actions: inspect `.github/workflows/ci.yml` for the exact job.
- CircleCI: inspect `.circleci/config.yml` for the exact job.


## Verified CI evidence

- Commit `e7e69e966955101e8a747527c1ec7c37de04bc5e` passed all five GitHub Actions jobs in [run #87](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50051583414).
- The same commit passed all five CircleCI jobs: Android, Desktop, Native Audio, Publishing Contract, and Test Lab Catalog. See [CircleCI workflow](https://app.circleci.com/workflow/ad90a0ee-7e5f-41d9-87cd-2c0d9ca552a6).
- These results validate the listed commit only; they do not validate later changes.

## Hosted bootstrap laboratory

- Workflow: `.github/workflows/lab01-bootstrap-artifacts.yml`.
- Uses GitHub-hosted runners with Node 22.12.0 / npm 10.9.0 and Gradle 9.6.0 to generate the lockfile and wrapper artifacts from official tooling.
- The workflow validates generated inputs, commits them to the working branch, dispatches GitHub Actions CI, and uploads a 7-day provenance artifact. Successful generation is separate from proof that the regular CI workflows consume the files.
- Failed bootstrap attempts are retained as evidence; only a successful run with validation and artifact upload satisfies generation.

## Verified build-input generation

- Bootstrap workflow run [#5](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50053694226) completed SUCCESS: npm lock generation, Gradle 9.6.0 Wrapper generation, file validation, branch commit, GitHub Actions dispatch, and artifact upload.
- Generated files were committed in [`9431fb156038ec7e657d2ead93929062f6dfb1e4`](https://github.com/panglimanetizen01/CINEBEAT/commit/9431fb156038ec7e657d2ead93929062f6dfb1e4).

## Known gaps

- Exact branch HEAD `5395459cd2c533313b9f8c49a7bb9845d729886b` passed GitHub Actions run #50206622937 (5/5 jobs) and all six CircleCI status contexts. The action-pin guard, Desktop npm audit, SBOM generation/upload, Desktop tests/build, Android build/unit/instrumentation, Native DSP, and Project Interchange Verify steps passed.
- Android artifact ID `17186407218` was inspected: 38/38 JVM tests and 35/35 API 36 connected instrumentation tests passed, zero failures/errors/skips. Both LAB-04 cleanup retry/idempotency tests are present and passed.
- Gradle 9.6.0 distribution SHA-256 is configured from the official Gradle checksum listing. The setup-gradle v4+ step completed successfully and v4+ includes Wrapper JAR validation; independent manual comparison of the repository Wrapper JAR against the official checksum remains open.
- Desktop SBOM artifact ID `17186626174` was downloaded and inspected: valid CycloneDX 1.5, 27 components, 28 dependency records. SBOM scope is Desktop/npm only. GitHub artifact retained through 2027-01-17.
- Desktop audit policy: fail on high/critical advisories; low/moderate remain report-only and require review. CI does not run `npm audit fix` automatically. The audit step passed on this SHA; this does not establish absence of all low/moderate advisories.
- Remaining: CircleCI Docker image immutability and `android:default` machine-image exception record, Android/Gradle SBOM, clean-room reproducibility, full dependency provenance, advisory exception lifecycle, independent Wrapper JAR checksum comparison, and verifiable provenance/attestation. CircleCI logs/artifacts were not independently inspected in this session.
- Do not mark LAB-01 complete until both CI providers pass the committed wrapper and lockfile on the same final branch commit.

## Promotion criteria

Add deterministic fixtures, explicit expected outcomes, reproducible commands, supported-environment notes, pass/fail criteria and inspected CI evidence before marking this lab complete. Keep mock/simulator results separate from real device/provider integration.


## Observed plugin-resolution failure — GitHub Actions run #237

Run [#237](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50123539588) failed while resolving the Compose Compiler Gradle plugin marker `org.jetbrains.kotlin.plugin.compose.gradle.plugin:2.4.10`, before Android compilation or tests. The requested plugin version is published. To avoid relying on the separate marker lookup, `android/settings.gradle.kts` now maps the Compose plugin ID to the official implementation module `org.jetbrains.kotlin:compose-compiler-gradle-plugin:<requested version>` using Gradle's documented `pluginManagement.resolutionStrategy.eachPlugin/useModule` mechanism. This is a resolution-path adjustment, not a Kotlin version upgrade. Exact-commit Android build, JVM tests, and emulator instrumentation remain NOT_RUN pending the next CI run.


## Immutable GitHub Actions reference guard

- scripts/ci/validate_action_pins.py scans all top-level GitHub Actions workflow files and rejects external uses references that are not pinned to a full 40-character lowercase commit SHA. Local repository actions (./...) are excluded.
- The guard runs in both GitHub Actions and CircleCI Test Lab Catalog jobs. This prevents later workflow edits from silently reintroducing mutable action tags.
- Exact-HEAD execution verified: GitHub Actions run #50206622937 and CircleCI Test Lab Catalog context both passed on `5395459cd2c533313b9f8c49a7bb9845d729886b`. Static inspection found 19 external action references across both workflows; all 19 use full SHAs.


## CircleCI executor image review and exception register — 2026-12-18

### Android machine executor exception

`.circleci/config.yml` uses the CircleCI-managed machine executor image `android:default` with resource class `medium`. This is not a Docker image reference: Docker digest pinning does not apply to this executor image. CircleCI documents `default` as the stable Gen1 Android machine-image tag and updates it quarterly; `current` is the Gen2 stable tag. Keep Gen1 `android:default` as a reviewed exception for now because changing generations/resource classes would change the CI environment and is not justified by a compatibility assessment. Mitigations: record this exception, retain explicit Java/SDK checks, install the compile SDK explicitly, and review the CircleCI Android image release notes quarterly and on security advisories. Do not switch to Gen2 as a supply-chain-only change.

### Docker executor image digest status

Docker executor references remain `cimg/python:3.12`, `cimg/node:22.12.0`, and `cimg/base:current`. CircleCI supports digest references for Docker executors. However, exact full digests for the exact currently configured image tags were not verified from the CircleCI job's `Spin up environment` logs in this session. Public Docker Hub listings show newer/different image versions and do not prove which image digest the existing jobs actually pulled. Do not substitute a digest for another tag/version or infer an index digest from a short manifest prefix. Pin each Docker image only after capturing and verifying its full digest from the corresponding CircleCI job log, then validate all affected jobs.

### CI evidence boundary

The pipeline on documentation commit `74393f4b6337f16fd10f506fbb1694af86f6e588` reports CircleCI SUCCESS for publishing-contract, test-lab-catalog, native-audio, and desktop; CircleCI Android reports FAILURE at [job dd51f75c](https://app.circleci.com/workflow/e1338ba6-8207-4834-ba07-cb277e54fb82/job/dd51f75c-1bdf-4d72-bcb9-cbc5450f5023). The CircleCI UI/log endpoint is not accessible through the connected tools in this session, so the failing command and root cause are NOT_VERIFIED. GitHub Actions run #50210790005 had four jobs SUCCESS and Android still IN_PROGRESS at the last observation. Do not attribute this CircleCI failure to Android source code without the first failing log command.

References: [CircleCI Android image update policy](https://circleci.com/docs/guides/execute/android-images-support-policy/); [CircleCI Docker executor image/digest guidance](https://circleci.com/docs/guides/server/execute/using-docker/); [CircleCI configuration reference](https://circleci.com/docs/reference/configuration-reference/).

## Exact-HEAD CI checkpoint — 2026-12-18 (CircleCI Android failure)

- Branch: `work/cinebeat-foundation`.
- Exact commit evaluated: `ec3cdce951bfe11bc53080897ceddec983d3643b`.
- GitHub Actions run [#336](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50219074323): SUCCESS, 5/5 jobs. The Android job completed assemble, JVM unit tests, Android/Desktop interchange, and API 36 Room instrumentation; its logs ended with `BUILD SUCCESSFUL`.
- CircleCI workflow [d46c14fd-c2dc-400d-b1e7-88e8a6eda196](https://app.circleci.com/workflow/d46c14fd-c2dc-400d-b1e7-88e8a6eda196): Android FAILURE; Desktop, Native Audio, Publishing Contract, and Test Lab Catalog SUCCESS. Project Interchange Verify is blocked by its dependency on Android.
- CircleCI Android job: [497f09a5-18a1-4c8a-b155-7fadce110eb2](https://app.circleci.com/workflow/d46c14fd-c2dc-400d-b1e7-88e8a6eda196/job/497f09a5-18a1-4c8a-b155-7fadce110eb2). The first failing command and root cause remain NOT_VERIFIED because the job log is not accessible through the connected GitHub/Notion tools.
- CI scope differs: CircleCI Android runs compile SDK provisioning, `:app:assembleDebug`, and `:app:testDebugUnitTest`; it does not run emulator instrumentation. GitHub Actions owns the API 36 connected instrumentation gate.
- Do not attribute the CircleCI failure to Android source, emulator, Room instrumentation, or a specific SDK package until the first failing CircleCI step is inspected.
- LAB-01 remains `partial`. Outstanding controls include verified full digests for the exact CircleCI Docker images, Android/Gradle SBOM, clean-room reproducibility, full dependency provenance/attestation, and advisory-exception lifecycle.
- No application source/configuration patch was made in this diagnostic checkpoint. Local build/test: NOT_RUN. No merge or release was performed.


## Android/Gradle SBOM checkpoint — 2026-12-18

- GitHub Actions run [#340](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50221206251) on `f5c5725f1fc4b23f591da3dcc7155ba4b81891d8` completed Android assemble/JVM tests/interchange, CycloneDX SBOM generation, and artifact upload successfully; Room instrumentation was still in progress at the time of this checkpoint.
- Android SBOM artifact ID `17194325690` (108,404-byte ZIP; archive digest `sha256:ca36d9e9a7db5a471112411db55412943b3e50d20c56aad856485ac96c662aff`) contains `bom.json` (602,156 bytes), CycloneDX 1.6, 272 components, and 273 dependency records. Inner JSON SHA-256: `1a3479003bf596f934b828f9c8d862461ac383653d02a580a5c46ffd8e6fb67d`.
- The inspected root and app components both reported version `unspecified`. The root Android Gradle build now sets all project versions to `0.1.0`, matching the current Android app `versionName`. The change is IMPLEMENTED_NOT_VERIFIED until the next exact-commit artifact is inspected.
- Scope boundary: Android SBOM generation is currently configured only in GitHub Actions, not CircleCI. Do not treat this as repository-wide SBOM coverage or completion of LAB-01.
- CircleCI Android status for the preceding exact commit was PENDING; no root cause can be assigned without the first failing command/log. No CircleCI workaround was applied.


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

The exact-HEAD checkpoint above supersedes earlier summary bullets that listed Android/Gradle SBOM generation or version metadata as unverified. Android SBOM generation and component-version metadata correction are VERIFIED on source SHA `6d142f54b5519042058a197827096adc41cf7650` (GitHub Actions run [#345](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50222027201)). Android SBOM generation is currently GitHub Actions only; CircleCI SBOM coverage remains open.

Remaining LAB-01 controls: exact CircleCI Docker image digests for the configured tags, clean-room reproducibility, full dependency provenance/attestation, advisory exception lifecycle, and historical CircleCI Android first-failure diagnosis. The CircleCI Android `android:default` machine image is tracked as a reviewed machine-image exception. Keep LAB-01 PARTIAL until all controls are evidenced and both CI providers pass the final checkpoint.

Latest observed HEAD `216370c3510cb08f65e939d838262e76db4c71a6`: GitHub Actions run #348 is IN_PROGRESS (4/5 jobs SUCCESS; Android active); CircleCI has four SUCCESS contexts and Android PENDING. This status is a snapshot, not a final pass.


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

## Phase 1 gate status — VERIFIED

Verified on commit `95437b49cd523ee8a825b568a9ce534916e7149d`: GitHub Actions #436 5/5 and CircleCI 6/6 on the same SHA. Android debug build, Desktop production build, native DSP, publishing contract, project interchange, and Android/Desktop SBOM generation passed. The inspected SBOMs were CycloneDX 1.6 (272 Android components) and CycloneDX 1.5 (27 Desktop components), with no missing component versions.

The overall LAB-01 status remains `partial` for broader supply-chain hardening (repository-wide SBOM/provenance attestation and CircleCI image digest pinning). These are tracked as Phase 5 security/release work, not Phase 1 blockers. The documentation-only commit currently being prepared must receive its own exact-SHA CI evidence before the Phase 1 master gate can pass.

## Exact-HEAD Phase 1 acceptance evidence — 2026-12-18

Exact-HEAD verification — 55d0634547aebb2e4bcf4f1b317f8a1b884a85c8 (GitHub Actions run #50318538543, 2026-12-18):
- GitHub Actions completed SUCCESS 5/5 jobs: Test Lab Catalog, Android debug build/unit tests plus API 36 instrumentation, Desktop typecheck/production build, Publishing Contract, and Native DSP.
- CircleCI commit statuses: 6/6 SUCCESS on the same SHA (test-lab-catalog, publishing-contract, desktop, native-audio, android, project-interchange-verify). CircleCI job logs were not independently inspected; its Android scope is assembleDebug + testDebugUnitTest and does not replace emulator instrumentation.
- Inspected Android JUnit artifact 17236013610: JVM 42/42; API 36 connected instrumentation 51/51; zero failures, errors, or skipped tests. Instrumentation suites: RoomProjectRepositoryTest 27, AndroidAudioDecoderValidatorTest 6, AppPrivateMediaStoreTest 7, MediaProcessKillRecoveryTest 1, ProjectAudioImportCoordinatorTest 5, ProjectLifecycleTest 5.
- Explicit passing media-import cases: realFilesystemEnospcRemovesTemporaryAndFinalFiles and recoveryRemovesImportInterruptedByActualWorkerProcessKill. The former exercises actual filesystem exhaustion on the bounded 2 GiB emulator data partition. The latter starts a debug-only worker in a separate Android process, persists an IMPORTING row and partial .part file, terminates that worker process, then verifies recovery from the surviving instrumentation process.
- Inspected Android SBOM artifact 17236236963: CycloneDX 1.6, 272 components, root CINEBEAT-Android 0.1.0, zero missing/unspecified component versions. Inspected Desktop SBOM artifact 17237115611: CycloneDX 1.5, 27 components, root desktop 0.1.0, zero missing/unspecified component versions. This verifies Android/Desktop SBOMs only, not repository-wide SBOM coverage.
- Exact evidence is bound to this SHA only. Local Gradle remains NOT_RUN. No PR, merge, release, force-push, or default-branch modification.

LAB-01 Phase 1 acceptance is VERIFIED on this exact SHA. The broader lab remains PARTIAL for repository-wide SBOM/provenance attestation, exact CircleCI Docker executor image digest pinning, and independent CircleCI log/artifact inspection. These do not supersede or invalidate the passing Phase 1 build/CI baseline; track them as later-phase supply-chain hardening. Local Gradle remains NOT_RUN.
