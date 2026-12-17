# Shared Tests

Shared tests hold cross-platform fixtures and contract tests.

- Keep test fixtures small, deterministic, and redistributable.
- Include metadata describing format, sample rate, channels, duration, expected values, and provenance.
- Never use private user media as a committed fixture.
- Project Format v1 golden vectors live in `tests/fixtures/project-format-v1-golden.json`; Desktop parser tests run through `cd desktop && npm test`, and Android parser tests run through `cd android && ./gradlew --no-daemon :app:testDebugUnitTest`.
- Publishing Contract v1 schemas, fixtures, and dependency-free semantic tests live under `core/publishing-contract/v1` and `tests/publishing_contract_v1_test.py`. Run with `python3 -m unittest discover -s tests -p '*_test.py' -v`.
- Desktop publishing preflight runtime tests live in `tests/publishing_preflight_engine_test.mjs`; run with `cd desktop && npm test`.
- All test-lab scopes and statuses are indexed in `tests/labs/README.md`; validate inventory with `python3 tests/labs/validate_manifest.py`.
