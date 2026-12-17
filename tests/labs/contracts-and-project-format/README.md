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

## CI coverage

- GitHub Actions: inspect `.github/workflows/ci.yml` for the exact job.
- CircleCI: inspect `.circleci/config.yml` for the exact job.


## Known gaps

- Project Format v1 parsing, migration rules, and Android/Desktop round-trip compatibility tests are NOT_IMPLEMENTED.
- The Android and Desktop publishing-readiness panels are implemented as read-only views over the canonical provider registry and their platform preflight evaluators. They do not connect accounts, perform OAuth, dispatch jobs, or upload media.
- Live account/eligibility context, dispatch, OAuth, and provider adapters remain NOT_IMPLEMENTED.

## Promotion criteria

Add deterministic fixtures, explicit expected outcomes, reproducible commands, supported-environment notes, pass/fail criteria and inspected CI evidence before marking this lab complete. Keep mock/simulator results separate from real device/provider integration.
