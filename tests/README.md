# Shared Tests

Shared tests hold cross-platform fixtures and contract tests.

- Keep test fixtures small, deterministic, and redistributable.
- Include metadata describing format, sample rate, channels, duration, expected values, and provenance.
- Never use private user media as a committed fixture.
- Project Format v1 golden vectors live in `tests/fixtures/project-format-v1-golden.json`; Desktop parser tests run through `cd desktop && npm test`, and Android parser tests run through `cd android && ./gradlew --no-daemon :app:testDebugUnitTest`.
- Publishing Contract v1 schemas, fixtures, and dependency-free semantic tests live under `core/publishing-contract/v1` and `tests/publishing_contract_v1_test.py`. Run with `python3 -m unittest discover -s tests -p '*_test.py' -v`.
- Desktop publishing preflight runtime tests live in `tests/publishing_preflight_engine_test.mjs`; run with `cd desktop && npm test`.
- Android Room persistence/recovery instrumentation tests live in `android/app/src/androidTest/java/com/cinebeat/android/data/persistence/RoomProjectRepositoryTest.kt`; run on an Android emulator/device with `cd android && ./gradlew --no-daemon :app:connectedDebugAndroidTest`.
- All test-lab scopes and statuses are indexed in `tests/labs/README.md`; validate inventory with `python3 tests/labs/validate_manifest.py`.


## Android test diagnostics

- Android unit tests run with the committed Gradle Wrapper in both GitHub Actions and CircleCI.
- The Android Gradle test task emits full failure exceptions so assertion messages and expected/actual values are visible in CI logs.
- GitHub Actions retains the JUnit XML and HTML report directories as the `android-unit-test-reports` artifact for seven days, including failed runs.
- CircleCI stores the JUnit XML test results and HTML report directory even when the Android test command fails.
- A green compile or APK assembly does not constitute a passing Android test suite; require unit tests and applicable instrumentation tests to pass on the same commit SHA.
- GitHub Actions runs Room instrumentation tests on an API 36 Google APIs emulator and retains connected-test result/report directories in the Android test artifact.
