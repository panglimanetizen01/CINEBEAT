# LAB-04 — Media import and file-boundary validation

**Status:** `partial`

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

## Latest exact-HEAD verification — 2026-12-19

- Branch/source HEAD: `715dc9f86c59ad553be91faad2edd019bf03ea3d`; GitHub Actions [run #50445817785](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50445817785) SUCCESS 5/5; CircleCI 6/6 contexts SUCCESS on the same SHA.
- Inspected Android report artifact [17292732171](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50445817785/artifacts/17292732171): JVM 42/42 (six suites), API 36 instrumentation 58/58 (seven suites), zero failures/errors/skips. All three DocumentsProvider importer tests passed; strict JUnit verifier and report upload succeeded.
- Android logcat has no CINEBEAT fatal exception or ANR; instrumentation exit code 0.
- Android CycloneDX 1.6 SBOM artifact 17292970481: 272 components, 273 dependency records. Desktop SBOM artifact 17292756099 uploaded.
- Desktop CI passed typecheck/build, 61-test suite, Chromium persistence/reload, and bounded-profile quota rollback. CI does not validate physical system picker/provider interoperability, browser eviction, or Firefox/Safari parity.
- LAB-04 remains PARTIAL; Phase 1 ACTIVE/BLOCKED; Phases 2–5 LOCKED. External blockers: physical Android `ACTION_OPEN_DOCUMENT` with OEM/cloud/removable-storage providers; browser eviction policy; Firefox/Safari codec/runtime parity.

## Purpose

Validate untrusted audio asset metadata before an asset is registered or opened. The executable scope now includes a platform-independent metadata policy and bounded byte-copy primitive. Strategy B (app-private copy) is approved.

## Executable entrypoints

- `android/app/src/main/java/com/cinebeat/android/media/MediaImportPolicy.kt`
- `android/app/src/test/java/com/cinebeat/android/media/MediaImportPolicyTest.kt`
- `android/app/src/main/java/com/cinebeat/android/media/BoundedMediaCopier.kt`
- `android/app/src/test/java/com/cinebeat/android/media/BoundedMediaCopierTest.kt`
- `android/app/src/main/java/com/cinebeat/android/media/AppPrivateMediaStore.kt`
- `android/app/src/main/java/com/cinebeat/android/media/AndroidMediaAssetImporter.kt`
- `android/app/src/main/java/com/cinebeat/android/media/AndroidAudioDecoderValidator.kt`
- `android/app/src/main/java/com/cinebeat/android/media/RoomMediaAssetImporter.kt`
- `android/app/src/main/java/com/cinebeat/android/media/ProjectAudioImportCoordinator.kt`
- `android/app/src/androidTest/java/com/cinebeat/android/media/ProjectAudioImportCoordinatorTest.kt`

## Validated boundaries

- Only `content://` URIs with a non-empty authority and no embedded user information are accepted.
- Display names must be non-empty, at most 255 characters, and contain no control characters or path separators.
- Accepted declared MIME types: `audio/aac`, `audio/flac`, `audio/mp4`, `audio/mpeg`, `audio/ogg`, `audio/wav`, and `audio/x-wav`.
- Provider-reported size may be unknown. If present it must be positive and no larger than the caller-supplied maximum. Actual copied bytes are authoritative and bounded by `BoundedMediaCopier`; no product-wide maximum is hard-coded.

The MIME type and size are provider-supplied metadata. They are not proof of the actual file format or safe decoder behavior. `AndroidAudioDecoderValidator` feeds the selected audio track to the platform decoder until output EOS, requires input EOS and at least one non-empty non-codec-config output buffer, and enforces a five-minute wall-clock deadline. This is full-track decode validation. Valid AAC/M4A, truncated-container, and decoder-deadline instrumentation cases have been implemented and covered by historical exact-commit Android test evidence; broader device-specific decoder behavior remains subject to physical-device validation. The Debug-only provider-owner URI-grant implementation is verified by the exact-HEAD API 36 JUnit report on SHA `068d8a50976f562d4cec0a633a4689c4729517be` (run #50444800131). Physical system-picker/device/provider coverage remains open.

## CI coverage

- GitHub Actions and CircleCI Android jobs run `:app:testDebugUnitTest`.
- The bounded copier and metadata policy have JVM tests; the Room-backed importer state machine has instrumentation tests with an injected document importer, including decoder-failure rollback that removes both the private copy and incomplete registry row. Room-backed asset lifecycle and the earlier decoder-probe behavior have historical Android instrumentation evidence in GitHub Actions run #242; that run predates the full-stream decoder change. Exact-commit CI for the full-stream implementation is pending.

## Known gaps

- Initial SAF audio picker UI is wired from the active-project panel through `ProjectAudioImportCoordinator`; exact-commit CI and manual document-provider/device validation remain pending.
- Room v2 media registry, project-scoped links, `RoomMediaAssetImporter`, and `ProjectAudioImportCoordinator` are implemented in source. The importer creates an `IMPORTING` row, copies and validates the media, then marks it `READY` but unlinked. The coordinator uses `RoomProjectRepository.replaceAudioIfUnchanged` to compare the original audio snapshot and atomically persist the latest project document plus the media link. Concurrent unrelated project edits are preserved; a concurrent audio replacement aborts and cleans up the new unlinked asset.
- `CinebeatApplication` now invokes `MediaAssetRecovery` on an IO application scope at process startup; failures are logged without crashing startup, and pending rows remain retryable.
- `AndroidAudioDecoderValidator` now drains the selected track through output EOS with a five-minute wall-clock deadline and requires input EOS plus decoded payload. Instrumentation source now generates a short AAC/M4A fixture with Android MediaCodec/MediaMuxer and covers successful decode-through-EOS, truncated-container rejection, and injected decoder-deadline failure. These new tests are committed; execution on this exact commit remains pending. Malformed/hostile media corpus, low-storage/process-death recovery, and physical-device/provider coverage remain open.
- Desktop media import/decoding and the cross-platform asset lifecycle are implemented (IndexedDB project documents, Blob-backed project-scoped media, Web Audio decode validation, atomic project/media updates, replacement cleanup, reload restoration, and preview). Exact-HEAD GitHub Actions run #50444800131 on `068d8a50976f562d4cec0a633a4689c4729517be` passed 61/61 Desktop Node tests, real Chromium persistence/reload and bounded-filesystem quota rollback smoke, TypeScript project build, and Vite production build. Browser eviction policy and Firefox/Safari codec parity remain NOT_RUN.
- Android import UI displays structured stage/byte progress and exposes Cancel import. A percentage is shown only when the provider reports a positive size; unknown-size imports report actual copied bytes without estimating a denominator. Cancellation is cooperative between provider reads and during decoder work; an individual blocking provider `InputStream.read()` cannot be interrupted. The UI still does not impose a product-wide byte ceiling; bounded fixed-buffer copying remains enforced with an explicit caller-supplied maximum.

## Promotion criteria

Promotion requires exact-commit API 36 JUnit evidence for the current provider-owned URI-grant instrumentation tests; physical Android `ACTION_OPEN_DOCUMENT` validation with OEM/cloud/removable-storage providers on a physical device; any remaining adversarial cross-format and cleanup/resource-boundary coverage; browser eviction-policy and Firefox/Safari codec validation; reproducible commands; and inspected exact-commit GitHub Actions/CircleCI evidence. Actual bounded-filesystem ENOSPC, abrupt worker-process-kill recovery, full-track decode of the six supported audio formats, and the seeded 66-case malformed-media corpus have prior verified evidence on their recorded exact commits; do not repeat them unless source changes invalidate that evidence. Keep metadata-only tests separate from actual media decoding and real-device/provider integration.


## Architecture checkpoint — ADR-0001 (2026-12-18)

The source audit confirmed that Project Format v1 uses opaque, project-scoped asset references in audio and timeline clips. Room v2 registry/reference mapping, bounded app-private import, importer orchestration, decoder probe, startup cleanup recovery, and the initial SAF picker UI are implemented in source. Full-track decoder draining is implemented; valid/truncated stream fixtures and exact-commit validation remain outstanding.

The accepted strategy B and lifecycle are documented in [ADR-0001](../../docs/ADR-0001-android-media-asset-lifecycle.md). The current implementation supports unknown provider sizes, bounded streaming with an explicit caller-supplied maximum, atomic app-private file storage, and Room-backed project-scoped asset lifecycle. Project Format v1 remains unchanged. Room importer orchestration, decoder probing, startup cleanup recovery, and initial picker UI are implemented; full-stream decode validation remains outstanding.


## Instrumentation compile follow-up — GitHub Actions run #236

The Room instrumentation suite containing LAB-04 importer/reference lifecycle tests did not execute on commit `363c194ceaf5efd4e575194f4950921c496cb806`: Kotlin test compilation failed in the shared Room migration fixture at `RoomProjectRepositoryTest.kt:242` because a heterogeneous SQLite bind-argument `arrayOf` inferred an intersection type. The fixture now uses explicit `arrayOf<Any?>`; exact-commit instrumentation and schema-v2 export remain pending. LAB-04 stays `partial`.


## Exact-HEAD instrumentation evidence — GitHub Actions run #242

Run [#242](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50126084359) on `698fdcc5fdf535e8da5811099bee325265afc61a` completed SUCCESS. Its connected JUnit artifact (ID `17150253765`) records 23 tests with zero failures, errors, or skips: 19 Room project/import lifecycle tests, 3 app-private media store tests, and 1 Android decoder-probe test. The Room migration test passed. The committed Room schema v2 matches the generated artifact byte-for-byte. This does not complete LAB-04: at the time of run #242 the SAF picker UI was not yet integrated; the initial picker is implemented in the later checkpoint below. Full-stream decode validation, malformed/hostile media fixtures, low-storage/process-death recovery, and Desktop media lifecycle remain open.


## SAF audio picker implementation checkpoint

The Android project panel now exposes an Open Document picker filtered to `audio/*`. The URI is passed transiently to the existing Android importer and is not persisted. `ProjectAudioImportCoordinator` creates the project-scoped reference identity, imports a READY-but-unlinked media record, then finalizes the project document and media link together through a compare-and-swap Room transaction. Failed imports leave the previous audio reference unchanged and clean up the unlinked media record. Blocking provider reads, file copying, and decoder probing execute on `Dispatchers.IO`. Automated coordinator instrumentation tests cover successful metadata/link creation, decoder-failure rollback, and cancellation during copy/decoder validation. Visible progress/cancellation is implemented and now has exact-HEAD CI evidence; manual provider/device validation, real low-storage/process-kill recovery, and broader hostile-media coverage remain open. LAB-04 remains `partial`.


## JUnit instrumentation harness correction — 2026-12-18

GitHub Actions run [#249](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50130719967), attempt 2, booted the API 36 emulator and executed 29 instrumentation cases. 27 passed. `ProjectAudioImportCoordinatorTest` failed during JUnit class initialization because `successfulImportCreatesProjectReferenceAndPersistsDecodedMetadata()` returned the Boolean result of `mediaStore.delete(...)`; JUnit 4 requires test methods to return `void`. The test was changed to a block-bodied method whose return type is Unit in commit `f60e89fa4d9d64d3cb0f9725de64355f3c7067f1`. The next exact-commit run must verify the full test suite. This is a test-harness defect, not a product runtime assertion failure.


## Exact-HEAD Android instrumentation compile failure — 2026-12-18

GitHub Actions run [#257](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50135205112) on `00de03ca5021edce7939c0d341a82f1abea594a9` completed FAILURE. Android assemble, JVM unit tests, and Android/Desktop interchange completed successfully; the emulator booted and the connected instrumentation step started. Compilation then failed at `AndroidAudioDecoderValidatorTest.kt:55:18` with `Unresolved reference 'setLength'`. The test attempted to call `setLength` on `java.io.File`, which has no such method. This is an instrumentation test-source compilation defect; no connected instrumentation assertions ran on this SHA. Desktop, Native DSP, Publishing Contract v1, and Test Lab Catalog jobs passed.

CircleCI commit statuses for this exact SHA report all six contexts SUCCESS (publishing-contract, test-lab-catalog, desktop, android, native-audio, project-interchange-verify). CircleCI Android runs assemble plus JVM unit tests and does not compile/run Android instrumentation sources; its green status does not contradict the GitHub Actions failure.

The focused correction uses `java.io.RandomAccessFile(file, "rw").use { it.setLength(...) }` to truncate the fixture through the API that owns the file-length mutation. Re-run exact-commit GitHub Actions to validate instrumentation compilation and execute the valid AAC, truncated-container, and timeout cases. LAB-04 remains partial; malformed/hostile media corpus, manual SAF provider/device validation, and low-storage/process-death recovery remain open.


## Exact-HEAD Android instrumentation failure and corrective patch — 2026-12-18

GitHub Actions run [#258](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50187360485) on `723b299c9495e0a353dafe0ecafadab677de106b` completed FAILURE. The Android build, JVM tests, and Android/Desktop interchange step passed; connected instrumentation executed 33 tests and reported 2 failures (31 passed, 0 skipped):

- `RoomProjectRepositoryTest.recoveryDeletesUnreferencedCleanupPendingFileAndRegistryRow` failed during `AppPrivateMediaStore` construction at `AppPrivateMediaStore.kt:20`. Source inspection found a startup/test initialization race: `exists() || mkdirs()` can fail if another caller creates the directory after the existence check, because the losing `mkdirs()` call returns false even though the directory is now valid. The constructor now attempts creation when absent and then verifies `isDirectory`, making concurrent initialization idempotent. Patch commit: `b9b8dabd4f34832092dbd1ef71a8527586d585a6`.
- `AndroidAudioDecoderValidatorTest.rejectsTruncatedAudioContainer` failed because truncating the generated MP4/AAC fixture to half its length still left a decodable container on the API 36 emulator. The test now truncates to one byte, ensuring the fixture cannot retain a valid container/sample table. Patch commit: `129fa7fb87606f17c44e935a101e5d966ddf0e0d`.

CircleCI reported all six contexts SUCCESS for the pre-patch SHA; its Android job does not run emulator instrumentation, so it does not override the GitHub Actions result. The two corrective commits are implemented but their exact-commit validation is pending. Do not mark LAB-04 instrumentation as passing until the next GitHub Actions JUnit artifact is inspected. Manual SAF/provider validation, hostile-media corpus, and low-storage/process-death recovery remain open.

## Android media cleanup recovery retry coverage — 2026-12-18

GitHub Actions run [#50189420420](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50189420420) on `a0ae35d9613464feb57f976e0da0b5d35d8b92cd` completed SUCCESS. The Android report artifact records 33/33 connected instrumentation tests passing (0 failures, 0 errors, 0 skipped) and 38/38 JVM unit tests passing. The two corrective patches for run #258 are therefore verified on this exact SHA. All five GitHub Actions jobs and all six observed CircleCI status contexts are SUCCESS.

Two additional recovery regression tests were added in commit `d48aa5db0885fc2b08737f884ad3f0ee32e8adda`: (1) a deterministic non-empty-directory deletion failure retains the CLEANUP_PENDING registry row and reports retainedForRetry; (2) recovery with an already-missing file removes the orphan registry row and a second invocation is a no-op. These new tests are implemented but NOT_YET_VERIFIED; exact-commit CI is required. LAB-04 remains partial. Hostile-media corpus, SAF provider/device validation, low-storage/process-death recovery, and Desktop media lifecycle remain open.


## Exact-HEAD CI verification checkpoint — 2026-12-18

GitHub Actions run [#50204601738](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50204601738) completed SUCCESS on exact HEAD `5c68b6e34b36a92ff7e7eed244f46137457f0a73` (five of five jobs passed). CircleCI reported all six contexts SUCCESS on the same commit, including Android and Project Interchange Verify.

The Android artifact `android-unit-test-reports` (artifact ID `17185903014`) was downloaded and inspected. JVM unit tests: 38/38 passed, zero failures/errors/skips. API 36 connected instrumentation: 35/35 passed, zero failures/errors/skips. The report explicitly contains and passes `recoveryRetainsCleanupPendingRowWhenFileDeletionFails` and `recoveryIsIdempotentWhenCleanupFileIsAlreadyMissing`. This exact HEAD is four commits ahead of LAB-04 test commit `d48aa5db0885fc2b08737f884ad3f0ee32e8adda`, with no intervening changes to the tested Android source/test files; the comparison shows only documentation and manifest files changed. Therefore both LAB-04 recovery regression tests are VERIFIED on this tested tree. Artifact SHA-256: `454604ca5d016844e53512fbdaba445b47cf078e53037418fad6eae5faa11fd8`.

This checkpoint verifies CI on the stated commit only. It does not close LAB-04: malformed/hostile media corpus, manual SAF/provider/device validation, low-storage/process-death recovery, and Desktop media lifecycle remain open.


## Malformed MP4 container fixtures — 2026-12-18

The Android decoder instrumentation suite now mutates the first top-level MP4 box length to two invalid values (an oversized 32-bit length and a value smaller than the eight-byte box header). Both cases must fail closed with `AudioMediaValidationException`. These complement the existing non-media, one-byte truncation, valid full-track decode, and decode-deadline cases. Exact-HEAD GitHub Actions run [#380](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50248741901) on commit `0ab770e8a0b9eed89555e322d3e921635ee96ea9` completed SUCCESS; the inspected API 36 JUnit report explicitly records all six `AndroidAudioDecoderValidatorTest` cases passing, including both malformed first-box lengths. The report contains 40/40 instrumentation tests and 38/38 JVM tests, with zero failures, errors, or skips. This is initial malformed-container coverage, not a complete hostile-media corpus; nested box corruption, malformed sample tables, unusual track layouts, and device/provider behavior remain open.


## Partial provider-read failure regression — 2026-12-18

`AppPrivateMediaStoreTest.partialProviderReadFailureRemovesTemporaryAndFinalFiles` injects an `IOException` after the provider stream has already returned a non-empty prefix. The assertion verifies that `AppPrivateMediaStore.copy()` removes the partially written sibling `.part` file and leaves no final `.media` file. This covers provider read interruption and the regular exception cleanup path; it is not a substitute for a real device low-storage/full-filesystem test.

The abandoned-import recovery tests were executed on exact commit `5bad2a7fecfe275e5a93963d316f06ac6a18b4e6`: GitHub Actions #378 passed 38/38 JVM tests and 39/39 API 36 instrumentation tests, with zero failures, errors, or skips. The two recovery tests `recoveryRemovesAbandonedImportRowsAndTemporaryOrFinalFiles` and `recoverySkipsImportCreatedAfterCurrentStartupBoundary` are confirmed in the uploaded JUnit XML artifact. CircleCI passed all six contexts on the same commit.


## Exact-HEAD provider-read failure verification — 2026-12-18

GitHub Actions run [#379](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50247570661) completed SUCCESS on exact commit `a2f72092d7d6315bb2897c0f62ad77234bbf25a9` (5/5 jobs). The downloaded Android report artifact [17205455239](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50247570661/artifacts/17205455239) was inspected: JVM unit tests 38/38 passed; API 36 connected instrumentation 40/40 passed; zero failures, errors, or skipped tests. The JUnit XML explicitly contains and passes `AppPrivateMediaStoreTest.partialProviderReadFailureRemovesTemporaryAndFinalFiles`. CircleCI reported all six contexts SUCCESS on the same SHA. This verifies ordinary partial provider-read exception cleanup only; real full-filesystem/low-storage, abrupt process-kill, physical SAF provider/device, broader hostile-media, import progress/cancellation, and Desktop media lifecycle validation remain open. Local Gradle remains `NOT_RUN`.



## Exact-HEAD CI verification — documentation checkpoint #380

GitHub Actions run [#380](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50248741901) completed SUCCESS on exact commit `0ab770e8a0b9eed89555e322d3e921635ee96ea9` (5/5 jobs). The downloaded Android report artifact [17206040639](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50248741901/artifacts/17206040639) was inspected: JVM unit tests 38/38 passed; API 36 connected instrumentation tests 40/40 passed; zero failures, errors, or skipped tests. All six `AndroidAudioDecoderValidatorTest` cases passed, including oversized and undersized MP4 first-box lengths, invalid non-media bytes, truncated container, valid full-track decode through EOS, and decode-deadline failure. CircleCI reported all six contexts SUCCESS on the same SHA.

This is verification of commit `0ab770e` and its source tree, not of the subsequent destination-write regression added below. The new destination-write failure test injects an IOException after a non-empty prefix is written and asserts cleanup of both sibling `.part` and final `.media` paths; exact-HEAD CI for that follow-up commit is required before calling that test verified. This injection does not simulate actual disk exhaustion/full filesystem. LAB-04 remains `partial`.


## Exact-HEAD destination-write failure verification — 2026-12-18

GitHub Actions run [#381](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50250443567) completed SUCCESS on exact commit `68115d5600a4c2508b61ebff30598d0fee7c3f61` (5/5 jobs). The downloaded Android report artifact [17206900591](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50250443567/artifacts/17206900591) was inspected: JVM unit tests 38/38 passed; API 36 connected instrumentation tests 41/41 passed; zero failures, errors, or skipped tests. The JUnit XML explicitly contains and passes `AppPrivateMediaStoreTest.partialDestinationWriteFailureRemovesTemporaryAndFinalFiles`. All six CircleCI contexts passed on the same SHA, including Android and Project Interchange Verify.

This verifies exception cleanup after an injected partial destination write; it does not simulate actual disk exhaustion/full filesystem, abrupt process termination during write, or physical storage/provider behavior. LAB-04 remains PARTIAL. Real low-storage/full-filesystem and process-kill validation, physical SAF provider/device validation, broader hostile-media corpus, import progress/cancellation, and Desktop media lifecycle remain open. Local Gradle remains `NOT_RUN`.


## Exact-HEAD documentation/CI verification — 2026-12-18

- Verified working branch `work/cinebeat-foundation` at exact HEAD `5965efc0951d580b42f4179bc987b7410ccef1fb`; GitHub comparison reports 429 commits ahead of `main`, 0 behind. The merge base is the current `main` HEAD `336a1c282a2757674da3bb763ff2ef93b7276848`.
- GitHub Actions run [#50252771768](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50252771768) completed SUCCESS on this exact HEAD (5/5 jobs): Android build/unit/interchange plus API 36 instrumentation, Desktop typecheck/production build, Native DSP, Publishing Contract, and Test Lab Catalog.
- CircleCI commit statuses on the same exact SHA report SUCCESS for all 6/6 contexts: Test Lab Catalog, Publishing Contract, Native Audio, Desktop, Android, and Project Interchange Verify. These are commit-status results; CircleCI raw job logs were not independently inspected in this session.
- The latest commit range after implementation commit `68115d5600a4c2508b61ebff30598d0fee7c3f61` changes documentation/manifest files only; no Android source or test code changed. The previously inspected implementation report for #381 remains the direct test-count evidence: JVM 38/38 and API 36 instrumentation 41/41, zero failures/errors/skips.
- GitHub Actions produced Android and Desktop CycloneDX SBOM artifacts on this exact HEAD; artifact records are present and unexpired. Artifact contents were not independently inspected in this verification.
- LAB-04 remains PARTIAL. Open gaps: real low-storage/full-filesystem behavior, abrupt process-kill validation during import, physical SAF/provider/device validation, broader hostile-media corpus, and Desktop media lifecycle. User-visible import progress/cancellation is implemented and verified on exact HEAD below. Local Gradle remains NOT_RUN.


## Android import progress and cancellation — implementation checkpoint 2026-12-18

The Android import path now exposes structured progress stages (`PREPARING`, `COPYING`, `VALIDATING`, `COMMITTING`, `COMPLETED`) and actual copied-byte counts. If the document provider reports a positive size, progress includes a percentage; when the provider size is unknown, the UI reports copied bytes without inventing a denominator.

Cancellation is cooperative. The active coroutine job is observed through a cancellation control checked between bounded stream reads, during decoder track discovery and decode iterations, before the READY/link transaction, and before file promotion. Cancellation during copy or validation enters non-cancellable cleanup: temporary/final files are removed where possible, the unreferenced IMPORTING row is deleted or retained as CLEANUP_PENDING for recovery, and the portable project audio reference is restored only if the cancelled operation still owns the staged reference. The READY/link transaction and matching portable project metadata finalization form a non-cancellable commit boundary to prevent a half-committed project/media pair. A thread-safe cancellation signal is used by the UI instead of cancelling the owning coroutine job; lifecycle-driven coroutine cancellation is also handled without rolling back only one side after commit.

The Compose project panel now displays import stage and byte progress and exposes a Cancel import action. Deterministic tests cover actual-byte progress with unknown provider size, cancellation-token behavior at a copy chunk boundary, cancellation during copy with project-reference rollback and file/registry cleanup, and cancellation at decoder-validation entry with the same cleanup guarantees.

Cancellation cannot interrupt a provider's individual blocking `InputStream.read()` call; it is observed immediately after that call returns. Physical SAF/provider behavior, real low-storage/full-filesystem, abrupt process-kill recovery, expanded hostile-media corpus, and Desktop media lifecycle remain open. These changes are IMPLEMENTED and VERIFIED on exact HEAD `5f8e912886cf0b7457c424895e1c52ef0a93fce7` by GitHub Actions run #50276955695 and all six CircleCI contexts, as detailed in the latest verification checkpoint below. Local Gradle remains `NOT_RUN`.


A separate `COMMITTING` progress stage identifies the short READY/link persistence boundary. Cancellation is accepted before that boundary; once the atomic persistence transaction starts, the transaction and matching project metadata finalization complete together to avoid a dangling media link or staged project reference.


Cleanup retry refinement: import failure cleanup now attempts both the final `.media` file and sibling `.part` file before deleting the IMPORTING registry row. If either remains, the row is retained as CLEANUP_PENDING. Startup recovery retries sibling temporary-file deletion for both IMPORTING and CLEANUP_PENDING rows, so a transient failure in the initial cancellation cleanup does not orphan a .part file without a registry record. The API 36 recovery test now creates a stale .part file beside a CLEANUP_PENDING asset and asserts both files and the registry row are removed.


Post-commit project-reference protection: the coordinator records when the Room media asset/link transaction has committed. Before that point, failures restore the previous project audio reference. After that point, a failure while persisting optional project audio metadata does not roll the JSON reference back to the old asset, because doing so would leave the committed Room link pointing at an asset no longer referenced by the project document. The staged asset ID is retained so project and Room link identity remain consistent; metadata persistence failure is surfaced to the caller for follow-up repair.


## CI compile failures and corrections — 2026-12-18

- GitHub Actions #50275704330 on `d2f38e633ab95a57dbbe400f6e989465a50b0c78` failed at `:app:compileDebugUnitTestKotlin`: `BoundedMediaCopierTest.kt:65` had an unresolved `assertTrue` reference. Added the missing JUnit import in commit `63a4926d79005cf6a448049c4dcc487ab7791d2a`.
- GitHub Actions #50276117326 on `079154a0f7471f7c162f15378f13d51a53e78f4c` and #50276357488 on `53b47cb954e08709590af33e39ff40f4a4e2b80a` failed at `:app:compileDebugKotlin`: `ProjectAudioImportCoordinator.kt:97` lacked an explicit return in its block-bodied suspend function. Added `return finalized` in commit `a5525cab29d5ee18000e22701173266eaa084aaf`.
- These are implementation compile failures, not infrastructure failures. The latest branch commit includes both corrections. Exact-HEAD CI for the corrected implementation and synchronized docs is pending; do not mark Android build/tests PASS yet.


## Latest exact-HEAD CI verification — 2026-12-18

GitHub Actions run [#50276955695](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50276955695) completed SUCCESS on exact commit `5f8e912886cf0b7457c424895e1c52ef0a93fce7` (5/5 jobs). The Android report artifact [17217774674](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50276955695/artifacts/17217774674) was downloaded and its JUnit XML inspected: 40/40 JVM unit tests and 43/43 API 36 connected instrumentation tests passed, with zero failures, errors, or skips. Instrumentation includes all four ProjectAudioImportCoordinator tests, including cancellation during copy and decoder validation; six decoder tests; five private media-store tests; and 23 Room repository tests. CircleCI reported all six commit contexts SUCCESS on the same SHA.

This exact-HEAD run verifies the progress/cancellation implementation and its deterministic tests. LAB-04 remains PARTIAL: real low-storage/full-filesystem behavior, abrupt process-kill recovery, physical SAF/provider/device validation, broader hostile-media corpus, and Desktop media lifecycle remain open. Local Gradle remains `NOT_RUN`.


## Post-commit metadata failure regression — 2026-12-18

Added `ProjectAudioImportCoordinatorTest.postCommitMetadataFailureRetainsProjectReferenceAndCommittedRoomLink`. The test injects a SQLite trigger that rejects the portable project metadata update only after the Room media asset/link import transaction has committed. It asserts the failure is surfaced while the staged project asset reference remains aligned with the committed Room link, the asset remains READY, and the app-private media file remains present. This protects against split-brain state if the second persistence step fails. The regression test is implemented. The pending statement in this historical entry is superseded by the exact-HEAD validation record below: the regression is present in JUnit XML and passed. LAB-04 remains PARTIAL.


The injected failure regression uses both SQLite BEFORE INSERT and BEFORE UPDATE triggers so the test exercises the metadata write regardless of whether the Room upsert resolves through insert-conflict or update behavior.


### Regression-test JUnit signature correction — 2026-12-18

The first CI attempt for `postCommitMetadataFailureRetainsProjectReferenceAndCommittedRoomLink` failed during JUnit class initialization: Kotlin inferred a Boolean return type from the final cleanup expression, but JUnit4 test methods must return void. The test now ends explicitly with `Unit` (commit `4b9f1731dd15e1e67bead45c96d5ce67db1ef3ff`). The preceding run's 40 JVM tests passed; instrumentation was 39 runnable test methods plus one class initialization error. The corrected regression test was subsequently verified on exact HEAD 312fe024728712dbe10ce72e078aa72f44cf483a; see the exact-HEAD validation record below.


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



## Exact-HEAD validation — 2026-12-18 (741b)

GitHub Actions run [#50288372811](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50288372811) completed SUCCESS 5/5 on `741b3759031eb0890b0e6844e0402999c464395a`. Android report artifact [17221958345](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50288372811/artifacts/17221958345) inspected: JVM 40/40 and API 36 connected instrumentation 44/44 passed; zero failures, errors, or skipped tests; instrumentation exit code 0. Suite breakdown: RoomProjectRepositoryTest 23/23, AndroidAudioDecoderValidatorTest 6/6, AppPrivateMediaStoreTest 5/5, ProjectAudioImportCoordinatorTest 5/5, ProjectLifecycleTest 5/5. The post-commit metadata failure regression and recovery cleanup tests passed.

CircleCI passed 6/6 contexts on this exact SHA, including Android and Project Interchange Verify. Android SBOM artifact [17221958020](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50288372811/artifacts/17221958020): CycloneDX 1.6, 272 components, zero missing/unspecified versions. Desktop SBOM artifact [17223591248](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50288372811/artifacts/17223591248): CycloneDX 1.5, 27 components, zero missing/unspecified versions. Both root components are version 0.1.0.

LAB-04 remains PARTIAL: real ENOSPC/full-filesystem and low-storage behavior, actual abrupt process-kill recovery, physical SAF/provider/device validation, broader hostile-media corpus, and Desktop media lifecycle remain open. Desktop media import/lifecycle is NOT_IMPLEMENTED. Local Gradle remains NOT_RUN.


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


## Master roadmap phase gate — 2026-12-18

LAB-04 is a mandatory Phase 1 gate under the five-phase sequential roadmap. Existing deterministic tests for partial writes, sync failure, deletion retry, and database close/reopen recovery are useful verified slices, but they do not satisfy the remaining real-environment acceptance criteria.

Verified on exact HEAD `068d8a50976f562d4cec0a633a4689c4729517be` (GitHub Actions #50444800131; CircleCI 6/6 contexts on the same SHA):
- [x] Actual bounded-filesystem ENOSPC cleanup and abrupt separate-worker-process-kill recovery.
- [x] Six-format full-track decode and deterministic 66-case seeded mutation corpus.
- [x] Strict API 36 JUnit suite: 58/58 tests, seven required classes, zero failures/errors/skips; includes all three provider-import tests.
- [x] Desktop lifecycle Node suite: 61/61; Chromium IndexedDB persistence/reload and bounded-profile quota rollback; TypeScript and Vite production build.

Remaining mandatory validation:
- [ ] Physical Android system `ACTION_OPEN_DOCUMENT` flow on a physical device with representative OEM, cloud, and removable-storage providers. Emulator `ContentResolver` tests are not equivalent.
- [ ] Browser storage eviction-policy behavior and Firefox/Safari codec/runtime parity. Current browser runtime evidence is Chromium only.

Until the physical-device/provider and cross-browser/eviction criteria are verified (or the acceptance boundary is formally changed by an authorized decision), LAB-04 remains PARTIAL and Phase 2 remains LOCKED.

## Phase 1 gate status — PARTIAL (updated 2026-12-18)

**Real filesystem ENOSPC: VERIFIED.** GitHub Actions #439 on exact commit `e0f73d2b99b6a456ad9f55dc2c814f1f2aa0edcb` passed 5/5 jobs; CircleCI passed 6/6 contexts. Android JUnit recorded 42/42 JVM and 50/50 API 36 instrumentation tests, 92/92 total with zero failures/errors/skips. The test `realFilesystemEnospcRemovesTemporaryAndFinalFiles` filled the bounded 2 GiB emulator data partition through filesystem allocation, induced an actual ENOSPC write failure, and verified cleanup of temporary and final media paths.

The importer/finalizer invariant:
1. Create `IMPORTING` registry row.
2. Bounded private copy and full-track decoder validation.
3. Mark media `READY` but unlinked.
4. In one compare-and-swap Room transaction, write the latest canonical project document and attach the media link.
5. If the original audio snapshot changed or the project disappeared, abort and clean up the unlinked asset.
6. Startup recovery removes READY-but-unlinked assets from a prior process, subject to the process-start cutoff.

Remaining mandatory LAB-04 blockers:
- [ ] Abrupt OS process-kill recovery; database close/reopen simulation is not equivalent.
- [ ] Physical Android SAF/provider/device import validation.
- [ ] Expanded malformed/hostile-media decoder corpus and failure cleanup.
- [ ] Confirm platform-specific Desktop media lifecycle boundary before closing the Phase 1 architecture gate.

The earlier `/dev/full` attempt was rejected by Android SELinux and was removed; no permission weakening was introduced. LAB-04 remains `partial`; Phase 2 remains LOCKED.

## Superseding exact-HEAD verification — ENOSPC and actual worker process kill — 2026-12-18

Exact-HEAD verification — 55d0634547aebb2e4bcf4f1b317f8a1b884a85c8 (GitHub Actions run #50318538543, 2026-12-18):
- GitHub Actions completed SUCCESS 5/5 jobs: Test Lab Catalog, Android debug build/unit tests plus API 36 instrumentation, Desktop typecheck/production build, Publishing Contract, and Native DSP.
- CircleCI commit statuses: 6/6 SUCCESS on the same SHA (test-lab-catalog, publishing-contract, desktop, native-audio, android, project-interchange-verify). CircleCI job logs were not independently inspected; its Android scope is assembleDebug + testDebugUnitTest and does not replace emulator instrumentation.
- Inspected Android JUnit artifact 17236013610: JVM 42/42; API 36 connected instrumentation 51/51; zero failures, errors, or skipped tests. Instrumentation suites: RoomProjectRepositoryTest 27, AndroidAudioDecoderValidatorTest 6, AppPrivateMediaStoreTest 7, MediaProcessKillRecoveryTest 1, ProjectAudioImportCoordinatorTest 5, ProjectLifecycleTest 5.
- Explicit passing media-import cases: realFilesystemEnospcRemovesTemporaryAndFinalFiles and recoveryRemovesImportInterruptedByActualWorkerProcessKill. The former exercises actual filesystem exhaustion on the bounded 2 GiB emulator data partition. The latter starts a debug-only worker in a separate Android process, persists an IMPORTING row and partial .part file, terminates that worker process, then verifies recovery from the surviving instrumentation process.
- Inspected Android SBOM artifact 17236236963: CycloneDX 1.6, 272 components, root CINEBEAT-Android 0.1.0, zero missing/unspecified component versions. Inspected Desktop SBOM artifact 17237115611: CycloneDX 1.5, 27 components, root desktop 0.1.0, zero missing/unspecified component versions. This verifies Android/Desktop SBOMs only, not repository-wide SBOM coverage.
- Exact evidence is bound to this SHA only. Local Gradle remains NOT_RUN. No PR, merge, release, force-push, or default-branch modification.

### Current remaining LAB-04 Phase 1 blockers

- [ ] Physical Android device SAF import across representative document providers; emulator instrumentation does not satisfy this requirement.
- [ ] Expanded malformed/hostile-media corpus with decoder rejection, bounded resource use, and cleanup verified.
- [ ] Desktop media lifecycle implemented and tested, or an explicitly approved and documented platform boundary.

The real ENOSPC and abrupt worker-process-kill recovery items are complete and must not be reported as open. The test MediaProcessKillRecoveryTest.recoveryRemovesImportInterruptedByActualWorkerProcessKill terminates a separate debug worker process after a durable IMPORTING row and partial .part file exist, then runs recovery from the surviving instrumentation process. The exact-HEAD JUnit XML records this test and the real ENOSPC test as PASS. Physical provider/device validation remains BLOCKED on hardware/provider availability; it is not replaced by an emulator result.

**LAB-04 status: PARTIAL. Phase 1 gate: BLOCKED. Phase 2 remains LOCKED.**

## Exact-HEAD verification — malformed-media corpus extension — 2026-12-18

Exact-HEAD verification — 2c134121dc46d8b183178a5b61480f73f87a9e2b (GitHub Actions run #50329151539, 2026-12-18):
- GitHub Actions completed SUCCESS 5/5 jobs.
- CircleCI commit statuses: 6/6 SUCCESS on the same SHA. CircleCI logs were not independently inspected; its Android job is assembleDebug + JVM unit tests, not emulator instrumentation.
- Inspected Android JUnit artifact 17241613772: JVM 42/42; API 36 instrumentation 52/52; zero failures, errors, or skipped tests. Suites: Room 27, decoder 7, private media store 7, process-kill recovery 1, import coordinator 5, project lifecycle 5.
- New rejectsDeterministicMalformedMediaCorpus passed, covering ten deterministic malformed inputs.
- Actual bounded-filesystem ENOSPC and abrupt separate-worker-process-kill recovery tests also passed.
- Android SBOM 17241607959: CycloneDX 1.6, 272 components, root 0.1.0, no missing versions. Desktop SBOM 17240709060: CycloneDX 1.5, 27 components, root 0.1.0, no missing versions. Android/Desktop only, not repository-wide SBOM.
- Local Gradle remains NOT_RUN. No PR, merge, release, force-push, or default-branch modification.

The initial deterministic malformed-media corpus is VERIFIED on this exact SHA. It supplements valid AAC full-track decode, non-media rejection, truncated-container, oversized/undersized box-length, and deadline tests. It is not a broad cross-format fuzz corpus or physical SAF provider validation.

Remaining LAB-04 blockers:
- [ ] Physical Android device SAF import across representative document providers.
- [ ] Broader cross-format hostile-media corpus for declared supported formats, with bounded resource use and cleanup verified.
- [ ] Desktop media lifecycle implementation and tests, or an explicitly approved and documented platform boundary.

Real ENOSPC and abrupt separate-worker-process-kill recovery remain VERIFIED and are not open tasks. LAB-04 remains PARTIAL; Phase 1 remains BLOCKED; Phase 2 remains LOCKED.

## Exact-HEAD supported-format verification — 2026-12-18

Exact-HEAD verification — d825dc56b24f416c03c10b793fe06e9942058ed3 (GitHub Actions run #50332122115, 2026-12-18):
- GitHub Actions SUCCESS 5/5 jobs; CircleCI SUCCESS 6/6 contexts on the same SHA.
- Inspected Android JUnit artifact 17241514667: JVM 42/42; API 36 connected instrumentation 53/53; zero failures, errors, or skipped tests. Suites: Room 27, decoder 8, private media store 7, process-kill recovery 1, import coordinator 5, project lifecycle 5.
- decodesAllDeclaredAudioMimeFixturesThroughEndOfStream passed against six generated fixtures: AAC/ADTS, FLAC, M4A/AAC, MP3, Ogg/Vorbis, and WAV/PCM. The test validates all seven declared MIME labels, including audio/x-wav alias, and decodes each fixture through EOS.
- rejectsDeterministicMalformedMediaCorpus passed ten deterministic malformed inputs. Real bounded-filesystem ENOSPC and abrupt separate-worker-process-kill recovery also passed.
- Inspected Android SBOM 17242678500: CycloneDX 1.6, 272 components, root 0.1.0, zero missing/unspecified versions. Inspected Desktop SBOM 17240519861: CycloneDX 1.5, 27 components, root 0.1.0, zero missing/unspecified versions. These are Android/Desktop SBOMs only, not repository-wide SBOM proof.
- Native DSP CTest log: 1/1 target passed. Local Gradle remains NOT_RUN. No PR, merge, release, force-push, or default-branch modification.

The generated Android instrumentation fixture archive verifies end-to-end decode through EOS for AAC/ADTS, FLAC, M4A/AAC, MP3, Ogg/Vorbis, and WAV/PCM. It validates all declared MIME labels, including the audio/x-wav alias. The deterministic malformed-media corpus also passes. This closes the previous gap where the MIME allowlist was broader than the decoder fixture coverage.

Remaining LAB-04 blockers:
- [ ] Physical Android device SAF import across representative document providers.
- [ ] Broader adversarial cross-format corpus/fuzzing and cleanup coverage beyond the current deterministic fixtures.
- [ ] Desktop media lifecycle implementation and tests, or an explicitly approved and documented platform boundary.

Real ENOSPC and abrupt separate-worker-process-kill recovery remain VERIFIED and are not open tasks. LAB-04 remains PARTIAL; Phase 1 remains BLOCKED; Phase 2 remains LOCKED.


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


## Historical Desktop media lifecycle gap — superseded

The following implementation section supersedes the original file-picker-only gap. Desktop media lifecycle implementation is now present in source and its Chromium runtime smoke has passed on exact HEAD `5a771bfbac9903ef367136578eef51424e2d9ac1` (GitHub Actions run [#478](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50343887839), Desktop job SUCCESS). Firefox/Safari codec parity and storage quota/eviction behavior remain NOT_RUN; physical Android SAF/provider/device validation remains a separate blocker.


## Desktop project/media lifecycle implementation — exact-HEAD CI VERIFIED

- Project Format v1 documents persist in IndexedDB under stable project IDs.
- Audio bytes persist as project-scoped Blob records, separate from the portable project JSON.
- Import validates declared MIME against an allowlist, compares actual bytes read with the File byte count, and validates the actual encoded content through `AudioContext.decodeAudioData`.
- Desktop resource policy: 50 MiB encoded input, decoded duration no longer than 10 minutes, and at most 40 million decoded channel-samples. This is a Desktop-specific memory-safety policy; Android's SAF streaming policy remains separate.
- The asset Blob and updated project document are written in one IndexedDB read-write transaction. Replaced project-scoped assets no longer referenced by the new document are removed in the same transaction.
- The UI restores the latest local project on reload, retrieves the persisted Blob, and provides local audio preview with object-URL cleanup.
- Node tests cover decoder success/failure, MIME and byte budgets, decoded duration/sample limits, sanitized display names, project persistence, media replacement cleanup, and missing-project failure using an in-memory IndexedDB test double.
- Exact-HEAD GitHub Actions run #50444800131 on SHA `068d8a50976f562d4cec0a633a4689c4729517be` passed 61/61 Node tests, Chromium persistence/reload and quota rollback smoke, TypeScript build, and Vite production build. Firefox/Safari codec parity and browser eviction policy remain NOT_RUN; physical Android SAF/provider/device validation remains a separate blocker.


## Expanded Android adversarial media corpus — exact source commit pending final CI

The Android instrumentation test `exercisesBoundedDeterministicMutationsAcrossSupportedFormats` now applies 11 variants to each of the six checked-in media fixtures (AAC/ADTS, FLAC, M4A/AAC, MP3, Ogg/Vorbis, WAV/PCM): half truncation, zeroed prefix, deterministic container-header mutation, and eight seeded bit-flip variants. Total: 66 bounded decoder cases. Each fixture is limited to 1 MiB, each decoder case has a 2-second validator deadline and 5-second observed wall-clock ceiling, and the temporary mutation file must be removed. Seeded randomness is fixed for reproducibility. This is deterministic mutation-based robustness testing, not coverage-guided fuzzing.

Source SHA: `33bb98f967313cdf49c61945c58be95e90456903`. GitHub Actions Android instrumentation and CircleCI Android exact-SHA results are pending; do not mark this corpus VERIFIED until the JUnit artifact and exact-SHA status contexts are inspected.


## Android SAF DocumentsProvider boundary tests — API 36 VERIFIED on exact HEAD 068d8a5

The test-only `TestAudioDocumentsProvider` is registered in the Debug variant manifest at `android/app/src/debug/AndroidManifest.xml`, not in the instrumentation manifest. It uses the platform-required `android.permission.MANAGE_DOCUMENTS` protection and document-provider metadata. URI grant/revoke control is deliberately separated into `TestAudioDocumentsGrantProvider`, protected by the app-specific signature permission `com.cinebeat.android.permission.TEST_DOCUMENTS_PROVIDER`; the instrumentation APK requests that signature permission in `android/app/src/androidTest/AndroidManifest.xml`. Both providers and the recovery worker are Debug-only and are absent from the Release variant.

Exact-HEAD GitHub Actions run [#50444800131](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50444800131) on `068d8a50976f562d4cec0a633a4689c4729517be` passed the strict API 36 JUnit gate: 58/58 instrumentation tests, seven required suites, zero failures/errors/skips. All three `AndroidMediaAssetImporterTest` cases passed: normal document metadata and byte-for-byte copy into app-private storage; unknown-size provider stream within the configured limit; and unknown-size oversized stream rejection with partial-file cleanup. These tests exercise provider-owned URI grants and the actual `ContentResolver` importer path on the API 36 emulator. They do not launch the system `ACTION_OPEN_DOCUMENT` chooser and do not replace physical-device validation against OEM, removable-storage, and cloud providers.


## Desktop multi-project lifecycle tests

The Desktop project store now has explicit tests for multiple independently addressable projects and rejection of blank or overlong project names. The UI clears prior-project media state when creating a new project, supports selecting saved projects, and restores the latest updated project on reload. The source commit containing these two additional tests is `f6ff4584c9aa9dbc1aaa709d0c85f99f5e75f26d`; exact-HEAD CI remains pending.


## Chromium browser integration — VERIFIED on exact HEAD

The Desktop CI job runs `tests/desktop_browser_smoke_test.mjs` after the Node unit suite. On exact HEAD `5a771bfbac9903ef367136578eef51424e2d9ac1`, GitHub Actions run [#478](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50343887839) reports the Desktop job SUCCESS, including the Chromium smoke step. It launches headless Chromium against Vite, constructs a valid PCM WAV in the browser, and exercises the actual Web Audio decoder plus native IndexedDB implementation. The smoke test creates a project, imports and persists a Blob, replaces the audio and verifies old-asset cleanup, reloads the browser page, then verifies the project and replacement Blob remain readable. No IndexedDB test double is used.

Verified scope is Chromium only. Firefox/Safari codec parity and browser storage quota/eviction behavior are NOT_RUN. This result does not replace physical Android SAF/provider/device validation. Android emulator instrumentation on this same commit is still IN_PROGRESS at the latest observation; do not promote the complete LAB-04 or Phase 1 gate based on the Desktop result.


## Exact-HEAD Desktop media lifecycle verification — 2026-12-18

- Exact branch HEAD: `5a771bfbac9903ef367136578eef51424e2d9ac1` (`work/cinebeat-foundation`).
- GitHub Actions run [#478](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50343887839): Desktop typecheck, media-store Node tests, Chromium IndexedDB/Web Audio smoke, and production build all completed SUCCESS.
- The Chromium smoke uses a real browser runtime, real Web Audio decoding, and native IndexedDB; it verifies project creation, media Blob persistence, replacement cleanup, page reload, and media retrieval.
- CircleCI status contexts report 6/6 SUCCESS on the same SHA. CircleCI job logs were not independently inspected.
- GitHub Actions Android build/unit/interchange completed; API 36 Room/media instrumentation remains IN_PROGRESS at latest poll. Its JUnit artifact is not yet available for inspection.
- Physical Android SAF/provider/device validation remains open. Firefox/Safari codec parity and browser storage quota/eviction are NOT_RUN. Expanded Android mutation corpus and SAF DocumentsProvider tests must be checked in the exact-HEAD JUnit report before being called VERIFIED.
- LAB-04 remains PARTIAL; Phase 1 remains ACTIVE/BLOCKED; Phases 2–5 remain LOCKED.


## Android SAF DocumentsProvider instrumentation compile failure — 2026-12-18

GitHub Actions run [#474](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50343327992) on commit `3820c80e5c2fcb314d6dc8f8bd256c331aab17e3` completed FAILURE in `:app:compileDebugAndroidTestKotlin` before instrumentation assertions ran. The compiler reported `TestAudioDocumentsProvider.kt:42:35 Unresolved reference 'toTypedArray'`. The unsupported conversion was removed; commit `eb22cb2d69ae372afb5b6ac5b7faeb7d47a8de0c` now copies the nullable projection into an `Array<String>` with an indexed array constructor, matching the other DocumentsProvider query methods. This is a test-source compilation defect, not a product runtime or emulator assertion failure. Exact-HEAD validation of this correction is pending GitHub Actions run #478 and its Android JUnit/report artifact. Do not mark the SAF provider tests VERIFIED until that artifact is inspected.


## Exact-HEAD Android SAF DocumentsProvider instrumentation failure and fixture correction — 2026-12-18

GitHub Actions run [#478](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50343887839) on `5a771bfbac9903ef367136578eef51424e2d9ac1` completed FAILURE. Android build, JVM unit tests, and interchange passed. API 36 instrumentation executed 58 cases: 55 passed and 3 failed, all in `AndroidMediaAssetImporterTest` during test-instance setup because `AppPrivateMediaStore.<init>` threw `IllegalStateException: App-private media directory is unavailable`. The 27 Room, 10 decoder, 7 private-store, 1 process-kill, 5 coordinator, and 5 project-lifecycle cases passed. Android JUnit artifact 17249485068 was downloaded and inspected. The three failures occurred before DocumentsProvider import assertions ran.

Corrective test-only patch: `0ec97ff83c6a9f6d72745b22d80c576c2a5170fa`. Store construction is deferred to `@Before`; each test gets a unique app-private filesDir through a ContextWrapper; cleanup removes the isolated directory. Production media-store code and acceptance assertions were not weakened. Exact-HEAD validation is pending GitHub Actions run [#488](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50345428268) and its JUnit artifact. Do not promote SAF DocumentsProvider coverage until all three tests pass on the exact commit.


## Android SAF importer cache fixture correction and bounded tests — 2026-12-19

Runs [#488](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50345428268) and [#489](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50345569959) both completed FAILURE. Their inspected JUnit artifacts `17249830417` and `17248956754` each show 55/58 API 36 instrumentation cases passing; the same three `AndroidMediaAssetImporterTest` cases failed before import assertions because the instrumentation package `context.cacheDir` did not exist (`FileNotFoundException`, `ENOENT`) while writing fixture files. JVM unit tests passed 42/42.

Test-only correction `c5ec3f6c551eddcf4e4137cc139b061bf4c33247` creates and verifies `context.cacheDir` in `@Before`, while retaining the isolated app-private media `filesDir`. Follow-up `52bab9a5e04483776bc5f6b1c694fc22ad2f4daa` adds a 15-second JUnit timeout to all three provider cases. Exact-commit Actions runs [#492](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50346876983) and [#493](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50347017599) are still in progress at the latest observation; their Android jobs have not passed the assemble/interchange step, so instrumentation has not started and no new JUnit result exists. Android CircleCI contexts are also pending. Do not call the fixture correction VERIFIED until exact-HEAD JUnit is inspected. LAB-04 remains PARTIAL; Phase 1 ACTIVE/BLOCKED; Phases 2–5 LOCKED. Physical Android SAF device/provider validation, Firefox/Safari parity, and browser quota/eviction remain open.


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


## Strict Android instrumentation report gate — 2026-12-19

- The Android GitHub Actions workflow now captures emulator logcat after connected instrumentation and runs `scripts/ci/verify_android_instrumentation_results.py` even when the emulator step fails. The verifier rejects a missing/malformed JUnit report, nonzero instrumentation exit code, fewer than 58 testcases, missing/incomplete required suites (Room 27, decoder 10, importer 3, private store 7, process-kill recovery 1, import coordinator 5, project lifecycle 5), and any failure, error, or skipped testcase.
- Unit tests for the verifier are in `tests/android_instrumentation_report_test.py`. GitHub Actions run #50435401885 on SHA `9109ed5e9818a17e111463507a587cc49149269a` failed the Publishing Contract job because `test_rejects_instrumentation_process_crash_report` called `mkdir()` on the path already created by `tempfile.TemporaryDirectory()`. This is a test-fixture setup defect, not an Android product failure. Removed the redundant call in commit `7c746c781467ac5153286d6088371292b6cdd031`.
- Exact-HEAD run #50435673881 on `7c746c781467ac5153286d6088371292b6cdd031` is QUEUED. The source candidate `20f3994d4e38302e3bc1bade187d8a43cb3d7519` has GHA #50435086738 Android instrumentation IN_PROGRESS; API 36 JUnit not yet available. Do not mark the report gate or provider tests VERIFIED until the new verifier passes on exact HEAD and the JUnit artifact is inspected.
- CircleCI Publishing Contract failures were observed on commits `9109ed5e9818a17e111463507a587cc49149269a` and `9a6116abf78c1bbe82f7862d082230d6793fa4aa`; CircleCI job logs were inaccessible, so root cause is UNKNOWN there. CircleCI statuses for the corrected commit are pending.


## Android instrumentation process-crash evidence — 2026-12-19

- GitHub Actions run #50435086738 completed all five jobs SUCCESS on source SHA `20f3994d4e38302e3bc1bade187d8a43cb3d7519`. This green job conclusion is NOT sufficient evidence for connected instrumentation.
- Inspected Android artifact `android-unit-test-reports` ID `17288395707` (SHA-256 `873447569394e8c8599de74ead6fec2c9d73afa4b1fc555939b05c280d017bca`). The connected instrumentation JUnit XML contains only one synthetic testcase, `android-test.testRunFailed`, with failure `Test run failed to complete. Instrumentation run failed due to Process crashed.` No actual suite testcase ran. The report's `test-result-exit-code.txt` says `0`; therefore the exit-code file alone is not a sufficient success signal.
- Result: provider instrumentation on source SHA `20f3994d4e38302e3bc1bade187d8a43cb3d7519` is NOT_VERIFIED; actual Android instrumentation tests are NOT_RUN due to emulator/instrumentation process crash. The crash root cause is UNKNOWN pending emulator logcat.
- The new workflow captures emulator logcat and runs the strict JUnit verifier. The verifier rejects this one-test synthetic crash report because required classes/counts are absent and a failure is present. Exact-HEAD execution of this gate is pending.
- CircleCI on source SHA `20f3994d4e38302e3bc1bade187d8a43cb3d7519` reports 6/6 SUCCESS, but its Android job is build/JVM-unit scope and does not replace API 36 connected instrumentation.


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


## Android DocumentsProvider permission root cause — 2026-12-19

- GitHub Actions run [#50437010930](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50437010930) on `a3c394767174a27061a06de8494435faa7dd89ef` booted API 36 but no instrumentation testcase ran. Artifact `17289315505` was downloaded and inspected; emulator logcat reports `FATAL EXCEPTION` caused by `SecurityException: Provider must be protected by MANAGE_DOCUMENTS` from `DocumentsProvider.attachInfo`.
- Root cause: debug manifest protected `TestAudioDocumentsProvider` with `com.cinebeat.android.permission.TEST_DOCUMENTS_PROVIDER`, while Android requires `android.permission.MANAGE_DOCUMENTS` for a `DocumentsProvider` implementation.
- Patch `76ddedfdda02c0351ea14e504abb9134050dc32f`: set the platform-required permission on the DocumentsProvider; add separate `TestAudioDocumentsGrantProvider` with the existing custom signature permission for narrowly scoped grant/revoke operations; route instrumentation control calls to its distinct authority. Follow-up `55167278ec129a68a8e982a92634d2d0ccb50c41` explicitly validates the nullable Bundle argument.
- Status: IMPLEMENTED_NOT_VERIFIED. Exact-HEAD GitHub Actions #50444740456 was queued at this record. Required next proof: inspect connected JUnit XML and logcat on the exact source SHA; require at least 58 cases across all seven declared classes and zero failures/errors/skips. Physical `ACTION_OPEN_DOCUMENT` and real OEM/cloud/removable-storage providers remain NOT_RUN.


## Exact-HEAD verification — Android DocumentsProvider and cross-platform media — 2026-12-19

- Repository branch: `work/cinebeat-foundation`; source/documentation SHA at this checkpoint: `068d8a50976f562d4cec0a633a4689c4729517be`.
- GitHub Actions run [#50444800131](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50444800131) completed SUCCESS 5/5 jobs: Publishing Contract, Native DSP, Test Lab Catalog, Desktop, and Android.
- CircleCI commit contexts are 6/6 SUCCESS on the same SHA: publishing-contract, test-lab-catalog, desktop, native-audio, android, and project-interchange-verify.
- Downloaded and inspected Android report artifact [17291692978](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50444800131/artifacts/17291692978). Android JVM tests: 42/42; API 36 connected instrumentation: 58/58; zero failures, errors, or skipped tests. The strict workflow verifier logged `ANDROID INSTRUMENTATION VERIFIED` and enumerated all seven required suites: Room 27, decoder 10, DocumentsProvider importer 3, private media store 7, process-kill recovery 1, import coordinator 5, project lifecycle 5.
- The three `AndroidMediaAssetImporterTest` cases passed on this exact SHA. This verifies the Debug-only DocumentsProvider/owner-issued URI-grant path through ContentResolver on the API 36 emulator. It does not verify the system `ACTION_OPEN_DOCUMENT` chooser or physical OEM/cloud/removable-storage providers.
- Desktop exact-HEAD job passed 61/61 Node tests, Chromium IndexedDB persistence/reload smoke, real bounded-profile quota failure (42,000,044-byte WAV; `STORAGE_QUOTA`; project audio null; zero timeline tracks and zero project-scoped asset rows), TypeScript build, and Vite production build.
- Native DSP, Publishing Contract, Test Lab Catalog, and project interchange jobs completed successfully. Android and Desktop dependency SBOM artifacts were generated; this checkpoint does not claim repository-wide SBOM coverage.
- Emulator logcat includes unrelated Google Play services/system ANR and permission warnings; no CINEBEAT fatal exception or instrumentation `testRunFailed` appears. The JUnit report and strict verifier are the primary test evidence.
- LAB-04 remains PARTIAL because physical Android system-picker/provider/device validation and browser eviction plus Firefox/Safari parity remain open. Phase 1 remains ACTIVE/BLOCKED; Phases 2–5 remain LOCKED. Local Gradle remains NOT_RUN. No merge, release, force-push, or default-branch modification.


## Exact-HEAD verification — 37ef81a45e1e289913b8081f72f7977b47c4b9ce — 2026-12-19

- Exact-HEAD verification — 37ef81a45e1e289913b8081f72f7977b47c4b9ce (2026-12-19): GitHub Actions run #50450487794 completed SUCCESS (5/5 jobs). Android debug build and JVM tests passed; inspected artifact 17294651393 confirms JVM 42/42 across six suites and API 36 connected instrumentation 58/58 across seven suites, zero failures/errors/skips, instrumentation exit code 0, and strict JUnit verifier SUCCESS. AndroidMediaAssetImporterTest passed all 3 DocumentsProvider ContentResolver cases; AppPrivateMediaStoreTest passed actual bounded-filesystem ENOSPC cleanup; MediaProcessKillRecoveryTest passed actual worker-process-kill recovery; AndroidAudioDecoderValidatorTest passed 10 cases. Emulator logcat contains zero CINEBEAT FATAL EXCEPTION or CINEBEAT ANR markers. Desktop job passed 65/65 Node tests, TypeScript and Vite production build, Chromium 159.0.8154.58 IndexedDB/Blob import, replacement cleanup and reload restoration (8,864 bytes, 100 ms); real 64 MiB profile quota test returned STORAGE_QUOTA for a 42,000,044-byte WAV and preserved null project audio, zero timeline tracks, and zero project-scoped assets. Native DSP CTest 1/1 passed; Publishing Contract Python tests 44/44 passed; Test Lab Catalog passed; Android/Desktop interchange passed. Android SBOM CycloneDX 1.6 has 272 components/273 dependency records; Desktop SBOM CycloneDX 1.5 has 27 components/28 dependency records; no missing component versions. CircleCI exact-SHA contexts are 6/6 SUCCESS. This evidence does NOT close physical Android system ACTION_OPEN_DOCUMENT and OEM/cloud/removable-storage provider/device matrix, browser eviction policy, or Firefox/Safari codec/runtime parity. LAB-04 remains PARTIAL; Phase 1 ACTIVE/BLOCKED; Phases 2–5 LOCKED. Local Gradle NOT_RUN.
- The latest desktop persistence activation correction is verified on this exact SHA: `navigator.storage.persist()` is invoked synchronously from the initiating project-create/audio-import action. Chromium returned `denied` in headless CI, and the app correctly kept local import/reload functional while displaying the eviction warning. This is a denied-path verification, not proof of a persistent grant.
- Do not promote LAB-04 based solely on CI: real physical Android system-picker/provider coverage and the browser runtime/eviction matrix remain mandatory.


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
