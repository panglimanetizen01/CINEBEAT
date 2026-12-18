# LAB-03 — Database persistence and recovery

**Status:** `partial` · **Product implementation:** `Room v2 and media reference lifecycle implemented; migration and exact-HEAD instrumentation verified; backup/restore and real-device recovery remain open`

## Purpose

Verify Android project metadata persistence, canonical Project Format v1 document storage, deterministic listing, upsert/delete semantics, and fail-closed handling of invalid stored records.

## Production implementation

- Room 2.8.5 with KSP 2.3.15.
- Database: `CinebeatDatabase`, schema version 2, database file `cinebeat-projects.db`; explicit non-destructive `MIGRATION_1_2` preserves v1 projects.
- Entities: `ProjectEntity` (`projects`), `MediaAssetEntity` (`media_assets`), and `ProjectAssetLinkEntity` (`project_asset_links`).
- DAOs: `ProjectDao` and `MediaAssetDao`.
- Repository: `RoomProjectRepository` validates canonical Project Format v1 and transactionally reconciles project-scoped asset links.
- Application boundary: `ProjectLifecycle` creates, lists, opens/selects, and renames projects. It persists only the active project ID in private SharedPreferences; project documents remain in Room.
- `CinebeatApplication` invokes `MediaAssetRecovery` on an IO application scope at startup; recovery preserves files that still have project references and retries pending cleanup.
- Canonical project payload: strict Project Format v1 JSON validated and serialized by `ProjectFormatV1Json`.
- Exported Room schema directory: `android/app/schemas`.

The repository rejects malformed/unsupported project documents before writes. A malformed stored document raises `CorruptProjectRecordException`; it is not silently deleted. No destructive migration fallback is configured.

## Executable entrypoint

Run from repository root on an Android emulator or connected device:

```sh
cd android
./gradlew --no-daemon :app:connectedDebugAndroidTest
```

Test sources:
- `android/app/src/androidTest/java/com/cinebeat/android/data/persistence/RoomProjectRepositoryTest.kt`
- `android/app/src/androidTest/java/com/cinebeat/android/project/ProjectLifecycleTest.kt`

Coverage:
- Save and reload preserve the decoded canonical project model.
- File-backed database data survives close/reopen.
- Upsert replaces an existing project with the same stable ID.
- List ordering is deterministic by update timestamp descending and project ID ascending.
- Delete affects only the requested project and reports absent records.
- Repeated audio/timeline references are deduplicated per project.
- Deleting one project preserves an asset still referenced by another project; deleting the final project reference marks the asset `CLEANUP_PENDING`.
- A v1-to-v2 migration instrumentation test preserves the old project row and canonical JSON.
- File-backed persistence tests use the database-aware repository constructor and verify data after close/reopen.
- Invalid input is rejected before database writes.
- Corrupt stored JSON fails closed and the row remains available for recovery.
- Project lifecycle instrumentation verifies create/name normalization/persistence/active selection, open selection, rename identity/timestamp preservation, stale active-ID cleanup, and blank-name rejection.

## CI coverage

GitHub Actions Android job runs `connectedDebugAndroidTest` on an API 36 Google APIs emulator using `reactivecircus/android-emulator-runner`. Before startup, the workflow applies the upstream-recommended udev rule for `/dev/kvm` and verifies whether the device is readable and writable. If KVM is unavailable, `ANDROID_I_WANT_MY_TCG=yes` permits the software-emulation fallback; that fallback is slower and may be unsuitable for the hosted runner. Emulator boot timeout is 900 seconds; the instrumentation step is bounded to 40 minutes and the Android job to 60 minutes. JUnit XML and HTML connected-test reports are retained with the Android test artifact.

Historical run #219 on commit `9336ccc7cac8f621392dbdd0d31460c198882182` failed during emulator provisioning before Room assertions. Run #224 on pre-v2 commit `18288a53cd7afd0971bce4fe3877d96a9d0fafcb` passed 8 Room instrumentation tests and 31 JVM tests. Run #214 on `4ae371d5c1d5157f7405a5cec193ead3a66c08f8` failed before Gradle configuration because Gradle Wrapper download of Gradle 9.6.0 hit a 10-second network timeout; this is an infrastructure/download failure, not a code compilation or test failure. LAB-03 remains `partial` until v2 migration/reference instrumentation passes on an exact current commit.

CircleCI currently runs Android assemble/unit tests, but this lab's emulator instrumentation step is configured in GitHub Actions only. Do not report this lab's CI as passing until the exact commit's GitHub Actions Android job completes successfully.

## CI timeout and evidence policy

The GitHub Actions Android job is bounded to 60 minutes, with the emulator-backed instrumentation step bounded to 40 minutes. If either timeout is reached, classify instrumentation as failed/incomplete and inspect available emulator diagnostics and JUnit artifacts; never promote LAB-03 based on successful JVM tests or project interchange alone.

Historical run [#224](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50118275326) on commit `18288a53cd7afd0971bce4fe3877d96a9d0fafcb` completed SUCCESS. Its connected JUnit XML records 8 Room instrumentation tests, 0 failures, and 0 errors; its five JVM suites record 31 tests, 0 failures, and 0 errors. This validates the pre-v2 Room project repository and JUnit fix, not the new v2 migration or asset-link tests.

## Schema and migration policy

Room schema v1 was the initial production schema. Room v2 adds `media_assets` and `project_asset_links` through `MIGRATION_1_2`. The Room Gradle Plugin exports schema JSON under `android/app/schemas`; schema v2 must be committed from the official build artifact, not hand-authored. The version 1 schema generated by GitHub Actions run #194 was inspected and committed at `android/app/schemas/com.cinebeat.android.data.persistence.CinebeatDatabase/1.json` (exact generated file committed in `251563b90719ac6589bf3f8635a80d4eb317f460`). It records the `projects` table, `projectId` primary key, and `index_projects_updatedAtEpochMs`.

Every database version increment must include:
- the prior and new exported schema JSON;
- an explicit non-destructive `Migration`;
- instrumentation tests using the old schema fixture and verifying migrated rows;
- a recovery/rollback note.

Do not use `fallbackToDestructiveMigration` or silently discard user projects.

## Known gaps

- Backup/export and restore of the Room database are not implemented.
- User-facing project deletion is intentionally not exposed until a recoverable deletion/undo policy is defined; repository delete semantics remain covered separately.
- Media asset file import, Room-backed importer orchestration, and startup recovery wiring are implemented under LAB-04; end-to-end picker UI and device recovery validation remain open.
- The v1-to-v2 migration test passed on exact HEAD `698fdcc5fdf535e8da5811099bee325265afc61a` in GitHub Actions run #242. The generated schema v2 from that run is byte-identical to the committed repository file (blob SHA `d2245a98a02ab125d02a7bd189ba4c1f1b6808a1`).
- Real-device long-duration, low-storage, process-death, and database-corruption recovery validation remains open.

## Promotion criteria

The exported Room v1 schema has been inspected and committed. The exact-HEAD v1-to-v2 migration and reference-lifecycle instrumentation tests passed in run #242. Keep this lab `partial` until backup/restore and real-device process-death, low-storage, long-duration, and corruption-recovery requirements are implemented and tested.


## CI result — GitHub Actions run #221

Run [#221](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50112196588) on commit `723ce23800adc06033bfb2377a9dd60e6f1f9c3c` completed FAILURE. The Android assemble/unit/interchange step passed. The KVM permission step completed but warned that `/dev/kvm` remained inaccessible; the emulator used the TCG software fallback and booted. The connected instrumentation command ran but JUnit rejected the test class before executing assertions:

```text
InvalidTestClassError:
Method mismatchedDatabaseMetadataFailsClosed() should be void
```

Cause: `mismatchedDatabaseMetadataFailsClosed()` was expression-bodied and its final generic `assertThrows` expression caused a non-void JVM method. The method is now block-bodied and calls `runBlocking` inside the body so JUnit receives a void-returning test method. This patch addresses test discovery/initialization only; it does not establish that the Room assertions pass.

Artifact `android-unit-test-reports` (ID `17144615433`, SHA-256 `8ca1e8bed67b93c0ec4bd64cd51ab4377ec2781a5076a53586ecb4ec0a49f3c9`) confirms one instrumentation initialization error and zero executed Room assertions. The five JVM suites passed 31 tests with zero failures. CircleCI reported all six commit contexts SUCCESS, but its Android job runs assemble and JVM unit tests only; it does not run this emulator instrumentation suite.

LAB-03 remains `partial`. Promotion requires a rerun on the exact patched commit and a JUnit report proving all Room instrumentation tests executed and passed.

## CI result — GitHub Actions run #236

Run [#236](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50122150021) on commit `363c194ceaf5efd4e575194f4950921c496cb806` completed FAILURE. Android assemble, JVM unit tests, and Desktop-to-Android interchange passed. The emulator started and the instrumentation step reached `:app:compileDebugAndroidTestKotlin`, which failed before Room assertions executed. The compiler diagnostic points to the heterogeneous SQLite bind-argument `arrayOf(...)` in the v1-to-v2 migration fixture: Kotlin inferred an intersection type for the reified array element type. The fixture now supplies the explicit Java-compatible element type `Array<Any?>` via `arrayOf<Any?>(...)`. This is a test-compilation correction, not a migration or runtime pass. Re-run on the new exact commit and inspect generated schema v2 plus JUnit results before changing LAB-03 status.


## Exact-HEAD verification — GitHub Actions run #242

Run [#242](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50126084359) on `698fdcc5fdf535e8da5811099bee325265afc61a` completed SUCCESS. The Android job passed assemble, JVM unit tests, Desktop/Android interchange, and API 36 connected instrumentation. The JUnit artifact (ID `17150253765`) records 19/19 `RoomProjectRepositoryTest` cases, including `migrationFromV1PreservesProjectRowsAndCanonicalJson`, with zero failures/errors/skips. The three additional instrumentation tests also passed. The same artifact contains generated Room schema v2; its Git blob SHA matches the committed schema file exactly: `d2245a98a02ab125d02a7bd189ba4c1f1b6808a1`. CircleCI Android passed its assemble/JVM scope but does not run emulator instrumentation. LAB-03 remains `partial` for backup/restore and real-device recovery scope.


## Android project lifecycle implementation slice

The initial user-facing project lifecycle is implemented through `ProjectLifecycle` and the Compose project panel in `MainActivity`. It supports create, list, open/select, and rename. The active project ID is persisted in private SharedPreferences; project content remains canonical Room data. Five new instrumentation tests cover the application boundary. Deletion UI is intentionally excluded until an undo/recovery policy is defined. The test lab remains `partial` because database backup/restore and real-device recovery requirements remain open. Do not promote this lab based only on the project-session tests.

## Phase 1 gate status — VERIFIED

Verified on commit `95437b49cd523ee8a825b568a9ce534916e7149d`: `RoomProjectRepositoryTest` 27/27 instrumentation tests passed, including migration, CRUD/persistence, restart recovery simulation, atomic project/media link finalization, and concurrent audio-replacement conflict protection. The overall LAB-03 status remains `partial` for backup/restore and physical-device recovery assigned to Phase 5. Abrupt process-kill media-import recovery remains a separate LAB-04 gate.

## Exact-HEAD Phase 1 acceptance evidence — 2026-12-18

Exact-HEAD verification — 55d0634547aebb2e4bcf4f1b317f8a1b884a85c8 (GitHub Actions run #50318538543, 2026-12-18):
- GitHub Actions completed SUCCESS 5/5 jobs: Test Lab Catalog, Android debug build/unit tests plus API 36 instrumentation, Desktop typecheck/production build, Publishing Contract, and Native DSP.
- CircleCI commit statuses: 6/6 SUCCESS on the same SHA (test-lab-catalog, publishing-contract, desktop, native-audio, android, project-interchange-verify). CircleCI job logs were not independently inspected; its Android scope is assembleDebug + testDebugUnitTest and does not replace emulator instrumentation.
- Inspected Android JUnit artifact 17236013610: JVM 42/42; API 36 connected instrumentation 51/51; zero failures, errors, or skipped tests. Instrumentation suites: RoomProjectRepositoryTest 27, AndroidAudioDecoderValidatorTest 6, AppPrivateMediaStoreTest 7, MediaProcessKillRecoveryTest 1, ProjectAudioImportCoordinatorTest 5, ProjectLifecycleTest 5.
- Explicit passing media-import cases: realFilesystemEnospcRemovesTemporaryAndFinalFiles and recoveryRemovesImportInterruptedByActualWorkerProcessKill. The former exercises actual filesystem exhaustion on the bounded 2 GiB emulator data partition. The latter starts a debug-only worker in a separate Android process, persists an IMPORTING row and partial .part file, terminates that worker process, then verifies recovery from the surviving instrumentation process.
- Inspected Android SBOM artifact 17236236963: CycloneDX 1.6, 272 components, root CINEBEAT-Android 0.1.0, zero missing/unspecified component versions. Inspected Desktop SBOM artifact 17237115611: CycloneDX 1.5, 27 components, root desktop 0.1.0, zero missing/unspecified component versions. This verifies Android/Desktop SBOMs only, not repository-wide SBOM coverage.
- Exact evidence is bound to this SHA only. Local Gradle remains NOT_RUN. No PR, merge, release, force-push, or default-branch modification.

LAB-03 Phase 1 acceptance is VERIFIED on this exact SHA. The inspected API 36 JUnit XML records 27/27 RoomProjectRepositoryTest cases passing, including migration, CRUD/persistence, close/reopen recovery, media-link transaction consistency, and concurrent audio replacement protection. Broader LAB-03 remains PARTIAL for database backup/export/restore and physical long-duration/low-storage/corruption recovery assigned to later stabilization work. The separate abrupt worker-process-kill media-import test is recorded under LAB-04.
