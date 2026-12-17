# LAB-03 — Database persistence and recovery

**Status:** `partial` · **Product implementation:** `implemented; emulator instrumentation failed before test execution`

## Purpose

Verify Android project metadata persistence, canonical Project Format v1 document storage, deterministic listing, upsert/delete semantics, and fail-closed handling of invalid stored records.

## Production implementation

- Room 2.8.5 with KSP 2.3.15.
- Database: `CinebeatDatabase`, schema version 1, database file `cinebeat-projects.db`.
- Entity: `ProjectEntity`, table `projects`, primary key `projectId`.
- DAO: `ProjectDao`.
- Repository: `RoomProjectRepository`.
- Canonical project payload: strict Project Format v1 JSON validated and serialized by `ProjectFormatV1Json`.
- Exported Room schema directory: `android/app/schemas`.

The repository rejects malformed/unsupported project documents before writes. A malformed stored document raises `CorruptProjectRecordException`; it is not silently deleted. No destructive migration fallback is configured.

## Executable entrypoint

Run from repository root on an Android emulator or connected device:

```sh
cd android
./gradlew --no-daemon :app:connectedDebugAndroidTest
```

Test source:
`android/app/src/androidTest/java/com/cinebeat/android/data/persistence/RoomProjectRepositoryTest.kt`

Coverage:
- Save and reload preserve the decoded canonical project model.
- File-backed database data survives close/reopen.
- Upsert replaces an existing project with the same stable ID.
- List ordering is deterministic by update timestamp descending and project ID ascending.
- Delete affects only the requested project and reports absent records.
- Invalid input is rejected before database writes.
- Corrupt stored JSON fails closed and the row remains available for recovery.

## CI coverage

GitHub Actions Android job runs `connectedDebugAndroidTest` on an API 36 Google APIs emulator using `reactivecircus/android-emulator-runner`. GitHub-hosted Linux runners may lack KVM; the step explicitly sets `ANDROID_I_WANT_MY_TCG=yes` to allow QEMU software CPU emulation and raises emulator boot timeout to 900 seconds. This is slower than hardware acceleration and remains subject to runner capacity. JUnit XML and HTML connected-test reports are retained with the Android test artifact.

CircleCI currently runs Android assemble/unit tests, but this lab's emulator instrumentation step is configured in GitHub Actions only. Do not report this lab's CI as passing until the exact commit's GitHub Actions Android job completes successfully.

## Schema and migration policy

Room schema version 1 is the initial production database schema; no prior Room schema exists, so no migration is applicable yet. The Room Gradle Plugin exports schema JSON under `android/app/schemas`; generated schema files must be committed from the official build output, not hand-authored.

Every future database version increment must include:
- the prior and new exported schema JSON;
- an explicit non-destructive `Migration`;
- instrumentation tests using the old schema fixture and verifying migrated rows;
- a recovery/rollback note.

Do not use `fallbackToDestructiveMigration` or silently discard user projects.

## Known gaps

- Backup/export and restore of the Room database are not implemented.
- Media asset bytes and URI permission persistence are outside this lab's current scope.
- Migration tests are not applicable until a prior released Room schema exists.
- Real-device long-duration, low-storage, process-death, and database-corruption recovery validation remains open.

## Promotion criteria

Keep this lab `partial` until the emulator tests and exported schema artifact are inspected on the same exact commit. Promote further only after backup/restore, migration, and device recovery requirements are implemented and tested.
