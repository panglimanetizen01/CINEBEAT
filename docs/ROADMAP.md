# CINEBEAT Roadmap

This roadmap is a sequence of verifiable deliverables, not a claim that the features already exist.

## Phase 0 — Foundation

- [x] Create repository and establish product scope.
- [x] Document architecture, quality gates, and third-party license policy.
- [x] Add Android and Desktop source/build configuration scaffolds.
- [x] Pin initial Android, Kotlin, Compose, React, TypeScript, and Vite versions using official release documentation.
- [x] Add CI workflow configuration for Android, Desktop, and native DSP.
- [x] Validate Android, Desktop, Native DSP, Publishing Contract, and Test Lab Catalog in CircleCI and GitHub Actions on commit `e7e69e966955101e8a747527c1ec7c37de04bc5e` (5/5 jobs passed in each system; subsequent commits require fresh verification).
- [x] Generate and commit the official Gradle 9.6.0 Wrapper scripts/JAR and npm lockfile (`9431fb156038ec7e657d2ead93929062f6dfb1e4`).
- [x] Verify GitHub Actions (5/5 jobs) and CircleCI (6/6 contexts) on exact LAB-01 checkpoint `5395459cd2c533313b9f8c49a7bb9845d729886b`; Desktop npm audit and action-pin guard passed, and the retained CycloneDX 1.5 Desktop SBOM was inspected (27 components). [Evidence: GitHub Actions run #50206622937](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50206622937). This does not complete LAB-01: CircleCI image immutability, Android/Gradle SBOM generation and component-version metadata correction are VERIFIED on exact source commit `6d142f54b5519042058a197827096adc41cf7650` (GitHub Actions run [#345](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50222027201); CycloneDX 1.6 artifact inspected with root/app versions `0.1.0` and no `unspecified` component versions); CircleCI Android SBOM coverage remains open, clean-room reproducibility, dependency provenance/attestation, advisory exception lifecycle, and independent Wrapper JAR checksum comparison remain open.

## Phase 1 — Android application foundation

- [x] Minimal Kotlin / Jetpack Compose application entry screen.
- [ ] Navigation, app theme, adaptive layouts, and accessibility baseline.
- [x] Initial Room v1 database, canonical Project Format v1 repository, Room v2 media registry/project-scoped links, exported schema history, and non-destructive `MIGRATION_1_2`; exact-HEAD GitHub Actions run #242 passed the v1-to-v2 migration instrumentation test and its generated schema v2 matches the committed file byte-for-byte.
- [x] Initial SAF audio document picker is wired to the active project through `ProjectAudioImportCoordinator`; it stages an opaque Project Format v1 audio reference, performs app-private copy/full-track decoder validation on IO, persists decoded metadata, and restores the previous audio reference on import failure. Exact-HEAD GitHub Actions #375 passed 37/37 API 36 instrumentation tests and 38/38 JVM tests on `f6429e0663163dc67935af313445124efc32a6f4`; CircleCI passed 6/6 contexts on the same SHA. Manual provider/device validation, user-visible progress reporting, and broader hostile-media/low-storage/process-death coverage remain pending.
- [ ] Complete Android media import: bounded app-private copy, metadata policy, Room v2 media registry/project-scoped links, importer state machine, full-track decoder drain, and startup cleanup recovery are implemented in source. Exact-HEAD GitHub Actions #375 passed 38/38 JVM tests and 37/37 API 36 instrumentation tests; decoder validation passed 6/6, including full-track EOS, truncated/invalid media, malformed MP4 box-length, and deadline cases. CircleCI passed 6/6 contexts on the same SHA (its Android job does not run emulator instrumentation). Remaining gates: broader hostile-media corpus, physical SAF provider/device validation, user-visible progress, and low-storage/process-death recovery. Strategy B intentionally does not retain persisted SAF URI grants.
- [ ] Media3 playback with lifecycle-safe resource handling.
- [ ] Initial Android project create/open/rename UI and persisted active-project selection (implementation committed; exact-commit Android CI and manual UI validation still pending); `ProjectLifecycle` coordinates the Room repository and stores only the active project ID in private SharedPreferences. Five API 36 instrumentation tests cover create/persist/select, open selection, rename metadata, stale selection cleanup, and invalid names. Project delete UI remains deferred until recoverable deletion/undo semantics are defined.

## Phase 2 — Audio analysis

- [x] Initial native C++ peak, RMS, and zero-crossing primitives with CTest cases.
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

- [ ] Pin and review a maintained Whisper.cpp source revision.
- [ ] Validate model licensing, binary provenance, ABI support, RAM, CPU, and latency.
- [ ] Add optional local transcription adapter.
- [ ] Keep manual lyrics fully functional without ASR.

## Phase 6 — Desktop companion

- [x] React + TypeScript + Vite PWA shell and basic service-worker cache.
- [x] Strict Project Format v1 parser/validator, deterministic serializers, and shared golden fixtures on Android and Desktop.
- [x] CI-level actual file interchange: Desktop serializer → Android JVM decoder/serializer → Desktop parser; verified by GitHub Actions and CircleCI on `48ac1e60b5beb1de9a80b1fe6b86a07e5794d408`.
- [ ] Physical device-level Android/Desktop project file handoff validation.
- [ ] IndexedDB persistence and media access adapter.
- [ ] Project review and supported editing workflows.
- [ ] Browser capability detection and offline behavior.
- [ ] Document feature parity and rendering limitations.

## Phase 7 — Verification and release

- [ ] Execute the 12 testing labs and publish evidence.
- [ ] Device/OS compatibility matrix.
- [ ] Media import fuzzing and malformed project tests.
- [ ] Long-duration, low-storage, cancellation, and recovery tests.
- [ ] Accessibility and usability review.
- [ ] Dependency, license, and security audit.
- [ ] Select and add the root open-source project license.
- [ ] Release artifacts, checksums, changelog, and reproducible build notes.

## Phase 8 — Multi-platform publishing (approved; free-only constraint applies)

- [ ] Define a versioned publishing job and per-platform result contract (v1 schemas, fixtures, and semantic tests committed; awaiting CI verification).
- [ ] Define secure account linking, OAuth consent, token refresh/revocation, and account ownership boundaries.
- [ ] Complete runtime capability registry and per-target media/metadata preflight across Android/Desktop and wire dispatch (canonical JSON loading, shared golden parity tests, and read-only Android Compose/Desktop readiness panels are implemented; live account/eligibility context, dispatch, OAuth, and provider adapters remain NOT_IMPLEMENTED).
- [ ] Implement durable publish queue, idempotency, retries, cancellation, and per-platform status tracking.
- [ ] Add YouTube Data API upload adapter.
- [ ] Add TikTok Content Posting API adapter; complete required developer audit before public Direct Post.
- [ ] Add Instagram professional-account publishing adapter using the approved Meta API and permissions.
- [ ] Add Facebook Page video/Reels publishing adapter using approved Page permissions.
- [ ] Define Spotify audio delivery without mandating a paid distributor; prepare a local release package and verify any genuinely free official route. If none exists, clearly mark direct Spotify delivery unavailable under the free-only rule.
- [ ] Support Spotify music-video delivery only through a verified no-cost official eligible/partner route or handoff; never require a paid distributor.
- [ ] Generate platform-specific exports, captions, thumbnails, and metadata without destructive edits to the master render.
- [ ] Add mocked contract tests, provider sandbox tests, failure/retry tests, token-security tests, and end-to-end publishing evidence.
- [ ] Document platform approvals, quotas, account eligibility, media restrictions, rights/consent checks, and disclose any external cost before the user chooses a route.
- [ ] Enforce the free-only architecture gate: no mandatory paid API, cloud backend, storage, transcoding, subscription, or distributor; use free official handoff/export or mark unsupported.

## Definition of done

A feature is done only when implementation, automated tests, relevant manual validation, error states, and documentation are present. A checkbox is not complete based on a plan or code draft alone.


### Project Format v1 compatibility (LAB-02)

- [x] Implement strict Desktop and Android Project Format v1 decoders.
- [x] Implement deterministic Desktop and Android serialization round trips.
- [x] Add shared valid/invalid golden vectors and run them from both platform test suites.
- [x] Validate Desktop-generated JSON on Android and Android-generated JSON on Desktop through actual platform serializer/parser implementations in CI; GitHub Actions run [#161](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50063662352) and CircleCI `project-interchange-verify` both passed on commit `48ac1e60b5beb1de9a80b1fe6b86a07e5794d408`.
- [ ] Add physical Android-device/Desktop runtime file handoff coverage.

- [ ] Define and implement legacy migration only when a prior persisted schema is identified; unknown versions currently fail closed.


## Exact-commit verification checkpoint — 2026-12-18

- Working branch `work/cinebeat-foundation`, HEAD `698fdcc5fdf535e8da5811099bee325265afc61a`, 286 commits ahead of `main`, 0 behind.
- GitHub Actions run [#242](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50126084359): 5/5 jobs SUCCESS. Android assemble/JVM tests, Desktop/Android interchange, and API 36 Room instrumentation completed successfully.
- CircleCI workflow [2fece1b9-fed3-4531-8895-d8b38ff25f88](https://app.circleci.com/workflow/2fece1b9-fed3-4531-8895-d8b38ff25f88): 6/6 status contexts SUCCESS (test-lab-catalog, publishing-contract, desktop, android, native-audio, project-interchange-verify). CircleCI Android does not run emulator instrumentation; that evidence is supplied by GitHub Actions.
- Android artifact ID `17150253765`: 38 JVM tests and 23 connected instrumentation tests passed with zero failures/errors/skips. Room v1-to-v2 migration passed. Generated schema v2 matches the committed Git blob byte-for-byte (blob SHA `d2245a98a02ab125d02a7bd189ba4c1f1b6808a1`).
- The Room migration/schema validation gate is complete for this exact HEAD. LAB-03 and LAB-04 remain partial for their other documented gaps. Next dependency: validate the initial SAF picker and project-scoped import on the exact commit and a physical device/provider; project create/open/select and the picker-to-importer application path are now implemented.


## Android project lifecycle slice — implementation checkpoint

- Application boundary: `android/app/src/main/java/com/cinebeat/android/project/ProjectLifecycle.kt`.
- Presentation: `MainActivity.kt` now exposes create, list, open/select, and rename flows; Room remains the project-document source of truth.
- Active session: private SharedPreferences stores only the selected `projectId`; stale IDs are cleared when the corresponding Room row is missing.
- Validation: project names are trimmed and constrained to 1–80 characters; create uses an empty canonical Project Format v1 document; rename preserves ID and creation time and updates `updatedAt`.
- Deletion is intentionally not exposed until undo/recovery semantics are designed. The existing repository delete primitive remains unchanged.
- Instrumentation coverage added in `ProjectLifecycleTest.kt`; exact-commit CI results are required before promotion.


### SAF audio import implementation checkpoint

- UI: Android Compose launches `ActivityResultContracts.OpenDocument` for `audio/*` from the active project panel. Project switching and edits are disabled while the picker is outstanding.
- Orchestration: `ProjectAudioImportCoordinator` creates the project-scoped reference before invoking the existing Room-backed importer, then writes decoded audio metadata into Project Format v1.
- Failure behavior: the previous audio reference is restored only if the staged reference still owns the current project audio field; the existing importer removes incomplete media rows and private files on validation failure.
- Threading: ContentResolver reads, bounded file copy, and decoder probing run on `Dispatchers.IO`.
- URI policy: provider URI is transient and not persisted; no SAF permission grant is retained under accepted Strategy B.
- Size policy: no fixed product-wide size ceiling is introduced; copy remains fixed-buffer streaming and device storage is the practical limit.
- Exact-HEAD CI evidence: GitHub Actions #375 passed the valid full-stream EOS, truncated-container, malformed MP4 box-length, non-media bytes, and decode-deadline instrumentation cases on API 36; CircleCI passed its six commit contexts. Still open: physical SAF provider/device validation, user-visible progress, broader hostile-media corpus, and low-storage/process-death recovery.


## Exact-HEAD Android instrumentation compile failure — 2026-12-18

GitHub Actions run [#257](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50135205112) on `00de03ca5021edce7939c0d341a82f1abea594a9` completed FAILURE. Android assemble, JVM unit tests, and Android/Desktop interchange completed successfully; the emulator booted and the connected instrumentation step started. Compilation then failed at `AndroidAudioDecoderValidatorTest.kt:55:18` with `Unresolved reference 'setLength'`. The test attempted to call `setLength` on `java.io.File`, which has no such method. This is an instrumentation test-source compilation defect; no connected instrumentation assertions ran on this SHA. Desktop, Native DSP, Publishing Contract v1, and Test Lab Catalog jobs passed.

CircleCI commit statuses for this exact SHA report all six contexts SUCCESS (publishing-contract, test-lab-catalog, desktop, android, native-audio, project-interchange-verify). CircleCI Android runs assemble plus JVM unit tests and does not compile/run Android instrumentation sources; its green status does not contradict the GitHub Actions failure.

The focused correction uses `java.io.RandomAccessFile(file, "rw").use { it.setLength(...) }` to truncate the fixture through the API that owns the file-length mutation. Re-run exact-commit GitHub Actions to validate instrumentation compilation and execute the valid AAC, truncated-container, and timeout cases. LAB-04 remains partial; malformed/hostile media corpus, manual SAF provider/device validation, and low-storage/process-death recovery remain open.


## Exact-HEAD Android instrumentation failure and corrective patch — 2026-12-18

GitHub Actions run [#258](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50187360485) on `723b299c9495e0a353dafe0ecafadab677de106b` completed FAILURE. The Android build, JVM tests, and Android/Desktop interchange step passed; connected instrumentation executed 33 tests and reported 2 failures (31 passed, 0 skipped):

- `RoomProjectRepositoryTest.recoveryDeletesUnreferencedCleanupPendingFileAndRegistryRow` failed during `AppPrivateMediaStore` construction at `AppPrivateMediaStore.kt:20`. Source inspection found a startup/test initialization race: `exists() || mkdirs()` can fail if another caller creates the directory after the existence check, because the losing `mkdirs()` call returns false even though the directory is now valid. The constructor now attempts creation when absent and then verifies `isDirectory`, making concurrent initialization idempotent. Patch commit: `b9b8dabd4f34832092dbd1ef71a8527586d585a6`.
- `AndroidAudioDecoderValidatorTest.rejectsTruncatedAudioContainer` failed because truncating the generated MP4/AAC fixture to half its length still left a decodable container on the API 36 emulator. The test now truncates to one byte, ensuring the fixture cannot retain a valid container/sample table. Patch commit: `129fa7fb87606f17c44e935a101e5d966ddf0e0d`.

CircleCI reported all six contexts SUCCESS for the pre-patch SHA; its Android job does not run emulator instrumentation, so it does not override the GitHub Actions result. The two corrective commits are implemented but their exact-commit validation is pending. Do not mark LAB-04 instrumentation as passing until the next GitHub Actions JUnit artifact is inspected. Manual SAF/provider validation, hostile-media corpus, and low-storage/process-death recovery remain open.

## Validation checkpoint — 2026-12-18

The Android media import baseline is now verified on exact SHA `a0ae35d9613464feb57f976e0da0b5d35d8b92cd`: GitHub Actions run [#50189420420](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50189420420) passed all five jobs; the JUnit artifact confirms 38/38 JVM tests and 33/33 API 36 instrumentation tests passed. All six observed CircleCI contexts passed. The two fixes for run #258 are verified on this SHA.

Next LAB-04 work adds retry-retention and repeated-recovery idempotency tests in commit `d48aa5db0885fc2b08737f884ad3f0ee32e8adda`. Their status is IMPLEMENTED_NOT_VERIFIED until a new exact-commit CI run completes. LAB-04 remains PARTIAL; prioritize proving retry behavior, then address hostile media, real SAF providers/devices, low-storage/process-death recovery, and Desktop media lifecycle.


## Exact-HEAD CI verification checkpoint — 2026-12-18

GitHub Actions run [#50204601738](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50204601738) completed SUCCESS on exact HEAD `5c68b6e34b36a92ff7e7eed244f46137457f0a73` (five of five jobs passed). CircleCI reported all six contexts SUCCESS on the same commit, including Android and Project Interchange Verify.

The Android artifact `android-unit-test-reports` (artifact ID `17185903014`) was downloaded and inspected. JVM unit tests: 38/38 passed, zero failures/errors/skips. API 36 connected instrumentation: 35/35 passed, zero failures/errors/skips. The report explicitly contains and passes `recoveryRetainsCleanupPendingRowWhenFileDeletionFails` and `recoveryIsIdempotentWhenCleanupFileIsAlreadyMissing`. This exact HEAD is four commits ahead of LAB-04 test commit `d48aa5db0885fc2b08737f884ad3f0ee32e8adda`, with no intervening changes to the tested Android source/test files; the comparison shows only documentation and manifest files changed. Therefore both LAB-04 recovery regression tests are VERIFIED on this tested tree. Artifact SHA-256: `454604ca5d016844e53512fbdaba445b47cf078e53037418fad6eae5faa11fd8`.

This checkpoint verifies CI on the stated commit only. It does not close LAB-04: malformed/hostile media corpus, manual SAF/provider/device validation, low-storage/process-death recovery, and Desktop media lifecycle remain open.


- [x] Document the CircleCI Gen1 `android:default` machine executor as a reviewed exception: machine image is CircleCI-managed and quarterly updated, not a Docker image that can be pinned by registry digest. Keep Gen1 for compatibility; review release notes quarterly and on security advisories.
- [ ] Pin CircleCI Docker executor images by verified full digests. Current references are `cimg/python:3.12`, `cimg/node:22.12.0`, and `cimg/base:current`; full digests must be captured from each exact job's CircleCI Spin up environment log before patching. Do not substitute a digest from a different version.
- [ ] Diagnose CircleCI Android failure on commit `74393f4b6337f16fd10f506fbb1694af86f6e588`; exact failing command is BLOCKED pending access to [CircleCI job logs](https://app.circleci.com/workflow/e1338ba6-8207-4834-ba07-cb277e54fb82/job/dd51f75c-1bdf-4d72-bcb9-cbc5450f5023).


## LAB-01 Gradle Wrapper binary identity check — 2026-12-18

- [x] Compare the committed `android/gradle/wrapper/gradle-wrapper.jar` byte-for-byte with `gradle/wrapper/gradle-wrapper.jar` at the official Gradle `v9.6.0` source tag. Both retrieved base64 payloads and Git blob IDs match (`b1b8ef56b44f16b14dc800fa8103a6d89abb526f`).
- [x] Retain the previously verified official Wrapper JAR SHA-256 evidence in the LAB-01 manifest: `497c8c2a7e5031f6aa847f88104aa80a93532ec32ee17bdb8d1d2f67a194a9c7`.
- [ ] Complete remaining LAB-01 controls: exact CircleCI Docker image digests, clean-room reproducibility, complete dependency provenance/attestation, advisory exception lifecycle, CircleCI Android SBOM coverage, and historical CircleCI Android first-failure diagnosis. Android/Gradle SBOM generation and component-version metadata are already VERIFIED on source SHA `6d142f54b5519042058a197827096adc41cf7650` (GitHub Actions run #345).
- Note: upstream byte identity is a source-integrity check; it does not execute Gradle or replace runtime checksum verification.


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

- GitHub Actions run [#370](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50241733761) exposed a path mismatch after the cache-output change: the Android JVM test searched for the Desktop-generated input under `android/app/build/interchange`, while `tests/project_interchange.mjs prepare` writes it under repository-root `build/interchange`. The exact failure is retained in Android report artifact [17202910000](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50241733761/artifacts/17202910000).
- The test now receives separate Desktop input and Android output directories. Gradle declares the Desktop JSON as a task input and `android/app/build/interchange/android-generated-v1.json` as a task output, preserving correct cache semantics and the CircleCI workspace contract.
- Status: corrective patch and documentation committed; exact-HEAD CI revalidation pending. LAB-02 interchange automation remains unverified until GitHub Actions Android, CircleCI Android, and Project Interchange Verify pass on the same commit.


## Exact-HEAD CI verification — 2026-12-18

- Corrective commit `8d23d65b49f8c919444c05fa66de2d67a73a9172` is fully green: GitHub Actions #371 passed all 5/5 jobs and CircleCI passed all 6/6 contexts, including Android and downstream Project Interchange Verify.
- Android report artifact [17202368389](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50242376542/artifacts/17202368389) was inspected: 38/38 JVM unit tests and 37/37 emulator instrumentation tests passed; zero failures, errors, or skipped tests. The previously failing Desktop-to-Android interchange test passed.
- Android and Desktop SBOM artifacts were generated and uploaded on this SHA. Local Gradle remains `NOT_RUN`; remote CI is the validation evidence. LAB-04 remains PARTIAL with its broader hostile-media/device/Desktop coverage gaps open.
- Follow-up maintenance: remove deprecated `MediaCodec.INFO_OUTPUT_BUFFERS_CHANGED` usage and plan migration of pinned GitHub Actions away from Node.js 20 runtime compatibility notices. Neither warning failed this run.


## Exact-HEAD documentation CI verification — 2026-12-18

- GitHub Actions run [#50243437585](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50243437585) completed SUCCESS on exact HEAD `508d24fb3734a6311a3eab33ddd2c0c46fdaf7c5`; all five jobs passed: Android debug build/unit tests, Desktop typecheck/production build, Native DSP, Publishing Contract v1, and Test Lab Catalog.
- CircleCI reported all six contexts SUCCESS on the same SHA: Publishing Contract, Test Lab Catalog, Desktop, Native Audio, Android, and Project Interchange Verify. The documentation-only HEAD is therefore green on both CI providers (GitHub Actions 5/5; CircleCI 6/6).
- Android report artifact [17202902653](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50243437585/artifacts/17202902653) was downloaded and inspected. JVM unit tests: 38/38 passed. API 36 emulator instrumentation: 37/37 passed (Room persistence 21, decoder validator 6, app-private media store 3, project audio import coordinator 2, project lifecycle 5). Total: 75/75 tests passed, zero failures, errors, or skipped tests. The previously failing `desktopGeneratedProjectIsDecodedAndSerializedByAndroid` test passed.
- Android report ZIP SHA-256: `54c541c513d1abaa9fa1b99c508836ba5cae7993d930568ae529635a29b0c464`. Android SBOM artifact [17203470250](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50243437585/artifacts/17203470250), SHA-256 `1313c199893117ccf475dee4b7fd772ccfc05a4bc7274b59a3d82c7d1c5fa391`. Desktop SBOM artifact [17202537516](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50243437585/artifacts/17202537516), SHA-256 `bc3986e64c7aabd87d1558f398eae7d3ba93468669578c6366a7e1655fa458a0`.
- Non-blocking warnings remain: deprecated `MediaCodec.INFO_OUTPUT_BUFFERS_CHANGED` usage at `AndroidAudioDecoderValidatorTest.kt:162`; `actions/setup-java@v4` reports that v4 is deprecated and recommends v5; several pinned actions target Node.js 20 and were forced to run under Node.js 24. No test failed because of these warnings. Follow-up maintenance must verify upstream release/runtime compatibility before changing immutable action pins.
- Local Gradle remains `NOT_RUN`. LAB-04 remains PARTIAL; this CI pass does not close broader malformed-media corpus, real SAF/provider/device, low-storage/process-death, or Desktop media lifecycle coverage. No PR, merge, release, or default-branch modification was performed.


## Exact-HEAD media-import verification — 2026-12-18

- Branch `work/cinebeat-foundation` HEAD: `f6429e0663163dc67935af313445124efc32a6f4` (419 ahead, 0 behind `main`).
- GitHub Actions run [#50244340965](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50244340965) completed SUCCESS on this exact SHA (5/5 jobs). Android debug build, JVM tests, Desktop/Android interchange, SBOM generation, and API 36 emulator instrumentation completed successfully.
- Downloaded Android report artifact [17203811682](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50244340965/artifacts/17203811682): 38/38 JVM tests and 37/37 API 36 instrumentation tests passed; zero failures, errors, or skipped tests. Decoder validator passed 6/6, including valid full-track EOS, truncated audio, invalid non-media bytes, oversized and undersized MP4 first-box lengths, and decode deadline. Room persistence/recovery passed 21/21.
- GitHub commit checks show all six CircleCI contexts SUCCESS on the same SHA: Publishing Contract, Test Lab Catalog, Desktop, Native Audio, Android, and Project Interchange Verify. CircleCI logs were not independently retrieved; its Android job runs assembleDebug and testDebugUnitTest, not emulator instrumentation.
- LAB-04 remains PARTIAL. Outstanding: broader hostile-media corpus, real SAF provider/device validation, user-visible progress, low-storage/process-death recovery, and Desktop media lifecycle. Local Gradle remains `NOT_RUN`.


## Abandoned media-import crash recovery — implementation checkpoint

- Root cause: `AppPrivateMediaStore.copy()` writes a sibling `.<asset-id>.part` file before the atomic move. A process kill bypasses the `finally` cleanup, while the prior `MediaAssetRecovery` only removed the registered final `.media` path. This could leave an untracked temporary file after an interrupted copy.
- Patch: startup recovery now removes both the final `.media` file and its deterministic sibling `.part` file for stale `IMPORTING` rows. `CinebeatApplication` captures a process-start timestamp and passes it to recovery; `IMPORTING` rows created at or after that boundary are retained so asynchronous startup cleanup cannot delete a new import in progress.
- Tests added: recover an abandoned import with only a `.part` file; recover an import whose atomic move completed but whose Room transaction did not; skip an import created after the current startup boundary.
- Status: implementation and emulator tests are committed in this work unit; exact-HEAD GitHub Actions and CircleCI validation are pending. Local Gradle remains `NOT_RUN`. Real process-kill and low-storage pressure tests remain open.


## Android import provider-read failure regression — 2026-12-18

- After the abandoned-import recovery patch passed exact-HEAD CI, a focused instrumentation test was added for a provider stream that returns a non-empty prefix and then throws IOException.
- The test verifies the app-private media store removes the partial .part file and leaves no final .media file after an ordinary stream failure.
- This is distinct from process-kill recovery and does not simulate disk exhaustion. Real low-storage/full-filesystem and process-kill validation remain open.
- Updated tests/labs/media-import/README.md, tests/labs/manifest.json, and this Roadmap entry in the same change.
- Exact-HEAD validation completed: GitHub Actions run [#379](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50247570661) passed 5/5 jobs on commit `a2f72092d7d6315bb2897c0f62ad77234bbf25a9`. Inspected Android artifact [17205455239](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50247570661/artifacts/17205455239): JVM 38/38 and API 36 instrumentation 40/40 passed, zero failures/errors/skips; the new provider-read failure test is present and passed in JUnit XML. CircleCI passed 6/6 contexts on the same SHA. Local Gradle remains NOT_RUN. Real full-filesystem/low-storage and process-kill tests remain open.



## Destination write failure cleanup regression — 2026-12-18

- Added an internal output-stream factory seam to `AppPrivateMediaStore` without changing its public constructor or default production behavior.
- Added `AppPrivateMediaStoreTest.partialDestinationWriteFailureRemovesTemporaryAndFinalFiles`: the injected destination stream writes a non-empty prefix and then throws `IOException`; the test asserts both the sibling `.part` and final `.media` paths are absent.
- This is a deterministic write-error injection, not a real disk-full/full-filesystem test. Exact-HEAD GitHub Actions and CircleCI verification for the follow-up commit is pending. Local Gradle remains `NOT_RUN`.
- The prior documentation checkpoint #380 is verified independently: GitHub Actions 5/5, JVM 38/38, API 36 instrumentation 40/40, and CircleCI 6/6 on `0ab770e8a0b9eed89555e322d3e921635ee96ea9`. LAB-04 remains PARTIAL.


## Android partial destination-write failure — exact-HEAD verification

- Exact implementation commit `68115d5600a4c2508b61ebff30598d0fee7c3f61` passed GitHub Actions run [#381](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50250443567), 5/5 jobs, and all six CircleCI contexts.
- Inspected Android report artifact [17206900591](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50250443567/artifacts/17206900591): JVM 38/38 and API 36 connected instrumentation 41/41 passed, zero failures/errors/skips. The JUnit report explicitly includes the new `partialDestinationWriteFailureRemovesTemporaryAndFinalFiles` test.
- The test injects an IOException after writing a non-empty prefix and verifies temporary and final files are absent. This is not a real disk-full/full-filesystem or abrupt process-kill test.
- LAB-04 remains PARTIAL. Physical SAF/provider/device validation, real low-storage/full-filesystem and process-kill recovery, broader hostile-media corpus, progress/cancellation, and Desktop media lifecycle remain open. Local Gradle remains `NOT_RUN`.


## Exact-HEAD documentation/CI verification — 2026-12-18

- Verified working branch `work/cinebeat-foundation` at exact HEAD `5965efc0951d580b42f4179bc987b7410ccef1fb`; GitHub comparison reports 429 commits ahead of `main`, 0 behind. The merge base is the current `main` HEAD `336a1c282a2757674da3bb763ff2ef93b7276848`.
- GitHub Actions run [#50252771768](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50252771768) completed SUCCESS on this exact HEAD (5/5 jobs): Android build/unit/interchange plus API 36 instrumentation, Desktop typecheck/production build, Native DSP, Publishing Contract, and Test Lab Catalog.
- CircleCI commit statuses on the same exact SHA report SUCCESS for all 6/6 contexts: Test Lab Catalog, Publishing Contract, Native Audio, Desktop, Android, and Project Interchange Verify. These are commit-status results; CircleCI raw job logs were not independently inspected in this session.
- The latest commit range after implementation commit `68115d5600a4c2508b61ebff30598d0fee7c3f61` changes documentation/manifest files only; no Android source or test code changed. The previously inspected implementation report for #381 remains the direct test-count evidence: JVM 38/38 and API 36 instrumentation 41/41, zero failures/errors/skips.
- GitHub Actions produced Android and Desktop CycloneDX SBOM artifacts on this exact HEAD; artifact records are present and unexpired. Artifact contents were not independently inspected in this verification.
- LAB-04 remains PARTIAL. Open gaps: real low-storage/full-filesystem behavior, abrupt process-kill validation during import, physical SAF/provider/device validation, broader hostile-media corpus, user-visible import progress/cancellation, and Desktop media lifecycle. Local Gradle remains NOT_RUN.


## LAB-04 — Android media import progress and cancellation — 2026-12-18

Implemented on `work/cinebeat-foundation` in commits `bca391b504394419c38262e3ffd3ec3f363af261` and follow-up rollback-scope fix `ed97875de02d3fc37d332852eff0e74409e6c7c5` (with deterministic tests in `ddc29e0f0d121db084594af31936005ddb5c3f7c`). The import path now reports structured stage/byte progress, supports cooperative cancellation during bounded copying and decoder validation, exposes Cancel import in Compose, and performs rollback/cleanup without inheriting coroutine cancellation. The READY/media-link transaction and project metadata finalization are treated as a non-cancellable commit boundary.

Tests added: JVM actual-byte progress for unknown provider size and copier cancellation at a chunk boundary; API 36 instrumentation for cancellation during copy and decoder-validation entry, asserting project reference restoration, file cleanup, and registry cleanup. These tests are IMPLEMENTED_NOT_VERIFIED until exact-HEAD CI completes. A provider read already blocked inside `InputStream.read()` cannot be interrupted until the call returns.

Remaining LAB-04 gaps: physical SAF/provider/device validation, actual low-storage/full-filesystem behavior, abrupt process-kill recovery, broader hostile-media corpus, and Desktop media lifecycle. Local Gradle remains NOT_RUN.


## LAB-04 cancellation commit-boundary refinement — 2026-12-18

User cancellation is represented by a thread-safe token and does not cancel the UI coroutine itself. This permits cleanup to complete and prevents the UI job from being marked cancelled when cancellation is handled normally. The progress state now includes COMMITTING. The READY/link transaction and matching portable project metadata finalization are treated as a single non-cancellable commit boundary. Lifecycle cancellation racing with commit return is handled without reverting only the portable project reference. The JVM cancellation regression now exercises the same token used by Compose. Exact-HEAD validation remains pending.


## LAB-04 cancellation cleanup retry — 2026-12-18

A failed import now retries deletion of both the final media file and its sibling temporary `.part` file before deleting the registry row. If either file remains, the registry row is retained as `CLEANUP_PENDING`. Startup recovery retries temporary-file cleanup for both `IMPORTING` and `CLEANUP_PENDING` states. Added API 36 instrumentation coverage for stale temporary-file cleanup from an unreferenced `CLEANUP_PENDING` row. Exact-HEAD validation remains pending.


## LAB-04 post-commit consistency guard — 2026-12-18

ProjectAudioImportCoordinator now restores the previous audio reference only when the Room media/link transaction has not committed. If portable project metadata persistence fails after the Room link commits, it retains the staged asset ID in the project document to keep reference identity consistent and surfaces the failure. This avoids a dangling Room link, although optional metadata may require later repair. Exact-HEAD validation pending.


## LAB-04 CI compile remediation — 2026-12-18

Two CI compile defects were diagnosed from job logs and corrected: missing JUnit `assertTrue` import in `BoundedMediaCopierTest.kt` (commit `63a4926d79005cf6a448049c4dcc487ab7791d2a`), and missing explicit `return finalized` in the block-bodied `ProjectAudioImportCoordinator.importAudio` function (commit `a5525cab29d5ee18000e22701173266eaa084aaf`). The failed historical runs remain recorded as FAIL; corrected exact-HEAD CI is pending.


## LAB-04 exact-HEAD verification — progress/cancellation — 2026-12-18

GitHub Actions run [#50276955695](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50276955695) passed all 5/5 jobs on exact commit `5f8e912886cf0b7457c424895e1c52ef0a93fce7`. Downloaded and inspected Android report artifact [17217774674](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50276955695/artifacts/17217774674): JVM unit tests 40/40 and API 36 connected instrumentation tests 43/43 passed, with zero failures, errors, or skips. The coordinator cancellation tests during copy and decoder validation are present and passing. CircleCI passed all six contexts on the same SHA.

Progress/cancellation is VERIFIED. LAB-04 remains PARTIAL for real low-storage/full-filesystem behavior, abrupt process-kill recovery, physical SAF/provider/device validation, broader hostile-media corpus, and Desktop media lifecycle. Local Gradle remains `NOT_RUN`.


## LAB-04 post-commit metadata failure regression — 2026-12-18

Added `ProjectAudioImportCoordinatorTest.postCommitMetadataFailureRetainsProjectReferenceAndCommittedRoomLink` in commit `d78ba0d1a8e6505f600a5c7aafc5bf07c48dc8b7`. The test forces the final project metadata persistence step to fail after Room has committed the READY asset and project link, then asserts the project keeps the staged asset reference matching that link and the stored file remains present. This specifically guards against reverting only the project JSON after the media commit. This was pending at the time of the historical entry. The regression was subsequently verified passing on exact HEAD 312fe024728712dbe10ce72e078aa72f44cf483a; see the exact-HEAD reconciliation record below. LAB-04 remains PARTIAL.

The failure fixture uses both SQLite BEFORE INSERT and BEFORE UPDATE triggers to make the injected metadata failure independent of the exact upsert SQL strategy.


### Regression test JUnit signature correction — 2026-12-18

The new post-commit metadata failure regression initially failed JUnit class initialization because Kotlin inferred a Boolean return type, violating JUnit4's void test-method contract. Corrected in commit `4b9f1731dd15e1e67bead45c96d5ce67db1ef3ff` with an explicit trailing `Unit`. The failing run's JVM suite passed 40/40; instrumentation has one class initialization error. Subsequently verified passing on exact HEAD 312fe024728712dbe10ce72e078aa72f44cf483a; see the exact-HEAD reconciliation record below.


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



## Repository integrity and CI reconciliation — 2026-12-18

Verified source checkpoint `312fe024728712dbe10ce72e078aa72f44cf483a`: GitHub Actions 5/5 SUCCESS; Android JVM tests 40/40; API 36 connected instrumentation 44/44; CircleCI 6/6 contexts SUCCESS. Android CycloneDX 1.6 SBOM contains 272 components and Desktop CycloneDX 1.5 SBOM contains 27 components; both have complete component versions and root version 0.1.0. These are Android and Desktop SBOMs, not a repository-wide SBOM. Historical CircleCI Android failures on earlier commits remain historical and must not be reported as current failures on this verified SHA.

Documentation HEAD `741b3759031eb0890b0e6844e0402999c464395a` triggered a new CI run; at the latest poll its four non-Android GitHub Actions jobs were successful and Android API 36 Room instrumentation remained in progress. Its final result is NOT_YET_VERIFIED until the run and JUnit artifact are inspected. Keep LAB-01 and LAB-04 PARTIAL while their remaining scope is uncovered. Local Gradle remains NOT_RUN. No merge, release, force-push, or default-branch modification.


## Exact-HEAD verification — 2026-12-18 (741b)

GitHub Actions [#50288372811](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50288372811) passed 5/5 jobs on `741b3759031eb0890b0e6844e0402999c464395a`. Android JUnit artifact 17221958345 was inspected: JVM 40/40 and API 36 connected instrumentation 44/44 passed, zero failures/errors/skips, instrumentation exit code 0. CircleCI passed 6/6 contexts, including Android and Project Interchange Verify. Android SBOM CycloneDX 1.6: 272 components; Desktop SBOM CycloneDX 1.5: 27 components; both complete version metadata and root version 0.1.0. This is not a repository-wide SBOM.

The post-commit metadata failure regression and Room recovery cleanup tests passed. LAB-04 remains PARTIAL for actual ENOSPC/full-filesystem and low-storage, abrupt process-kill recovery, physical SAF/provider/device validation, broader hostile-media corpus, and Desktop media lifecycle. Local Gradle remains NOT_RUN.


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
