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

- The official Gradle 9.6.0 wrapper scripts/JAR and npm lockfile were generated and committed in `9431fb156038ec7e657d2ead93929062f6dfb1e4`.
- GitHub Actions and CircleCI configurations now use `./gradlew` and `npm ci`; exact-final-commit CI verification is still required before calling the migration complete.
- GitHub Actions in both workflows are pinned to full 40-character commit SHAs; exact-commit CI verification is pending.
- Gradle 9.6.0 distribution SHA-256 is configured from the official Gradle checksum listing. The setup-gradle v4+ action performs Wrapper JAR validation; independent manual checksum comparison remains open.
- Desktop CI runs `npm audit --audit-level=high` and generates a CycloneDX SBOM retained as a CI artifact in both providers. Execution is NOT_VERIFIED until exact-commit CI completes and artifacts are inspected.
- The audit gate fails on high/critical advisories; low/moderate advisories remain report-only and require review. No automatic `npm audit fix` is run.
- SBOM coverage is currently Desktop/npm only. Android/Gradle SBOM, CircleCI image immutability, clean-room reproducibility, full dependency provenance, advisory exception lifecycle, and supply-chain attestation remain open.
- Do not mark LAB-01 complete until both CI providers pass the committed wrapper and lockfile on the same final branch commit.

## Promotion criteria

Add deterministic fixtures, explicit expected outcomes, reproducible commands, supported-environment notes, pass/fail criteria and inspected CI evidence before marking this lab complete. Keep mock/simulator results separate from real device/provider integration.


## Observed plugin-resolution failure — GitHub Actions run #237

Run [#237](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50123539588) failed while resolving the Compose Compiler Gradle plugin marker `org.jetbrains.kotlin.plugin.compose.gradle.plugin:2.4.10`, before Android compilation or tests. The requested plugin version is published. To avoid relying on the separate marker lookup, `android/settings.gradle.kts` now maps the Compose plugin ID to the official implementation module `org.jetbrains.kotlin:compose-compiler-gradle-plugin:<requested version>` using Gradle's documented `pluginManagement.resolutionStrategy.eachPlugin/useModule` mechanism. This is a resolution-path adjustment, not a Kotlin version upgrade. Exact-commit Android build, JVM tests, and emulator instrumentation remain NOT_RUN pending the next CI run.


## Immutable GitHub Actions reference guard

- scripts/ci/validate_action_pins.py scans all top-level GitHub Actions workflow files and rejects external uses references that are not pinned to a full 40-character lowercase commit SHA. Local repository actions (./...) are excluded.
- The guard runs in both GitHub Actions and CircleCI Test Lab Catalog jobs. This prevents later workflow edits from silently reintroducing mutable action tags.
- The validator is newly added; execution on the current branch HEAD is pending CI. Static inspection found 19 external action references across both workflows; all 19 use full SHAs.
