# CINEBEAT Supply-Chain Controls

**Status:** policy baseline documented; reproducibility, attestation, and exception automation are not yet verified.

This document defines evidence required before CINEBEAT can claim reproducible builds or complete dependency provenance. It does not imply that the controls below are already implemented.

## 1. Container image identity

The CircleCI Docker executors currently reference:

- `cimg/python:3.12`
- `cimg/node:22.12.0`
- `cimg/base:current`

These tags are mutable. For each corresponding CircleCI job, capture the full resolved image digest from that job's **Spin up environment** output. Record the exact tag, full `sha256:` digest, platform/architecture when shown, job URL, observation date, and source commit.

Only then replace the tag-only image reference with the exact digest reference, retaining the human-readable tag in a YAML comment. Do not copy a digest from a newer tag, another architecture, a public image listing, or another job. Validate every affected executor after pinning.

The Android job uses CircleCI's managed machine executor image `android:default`, not a Docker executor image. It is a reviewed machine-image exception and cannot be pinned with a Docker registry digest. Keep its Java/SDK diagnostic steps, review the CircleCI Android machine-image release notes quarterly and on relevant security advisories, and reassess compatibility before any Gen1/Gen2 migration.

## 2. Clean-room reproducibility

**Current status: NOT_IMPLEMENTED / NOT_RUN.**

A reproducibility check must use two independent, fresh CI workers for the same exact source SHA. Disable dependency/build caches for both attempts. Record OS image identity, architecture, JDK, Android SDK package revisions, Gradle distribution checksum, Node/npm versions, CMake/compiler versions, environment variables, and build commands.

For Android, build the same debug or release variant in both clean workers and compare the resulting APK SHA-256. Retain both APKs and build metadata as short-lived CI artifacts. If hashes differ, compare archive entry lists, file contents, timestamps, generated metadata, and signing state; do not normalize or ignore differences without a documented deterministic-build policy.

For Desktop and Native DSP, compare the distributable/build outputs separately. A successful build on one runner is not reproducibility evidence. Caches, matching version strings, and repeated builds in the same workspace do not establish clean-room reproducibility.

Acceptance requires:
1. exact source SHA match across attempts;
2. independently provisioned workers and no restored build/dependency cache;
3. identical artifact hashes, or an explicitly reviewed and narrowly scoped normalization rule;
4. retained logs, environment manifest, artifact hashes, and inspected comparison output;
5. CI execution on the same commit whose reproducibility is being claimed.

## 3. SBOM and provenance

Android/Gradle and Desktop SBOM generation currently exists in GitHub Actions; the CircleCI workflow does not currently produce the Android/Gradle SBOM. Treat each SBOM as exact-commit evidence and inspect its format, component identities, versions, dependency edges, and artifact hash. Do not claim repository-wide coverage from one ecosystem's SBOM.

GitHub artifact attestations are intended for binaries/packages that are released or distributed, not every transient test build. For a release-candidate or release artifact, generate a signed provenance attestation after the artifact is built, with least-privilege job permissions (`contents: read`, `id-token: write`, `attestations: write`) and the official GitHub attest action pinned to a verified full 40-character commit SHA. If an SBOM is attached, use the documented SBOM attestation input and attest the exact SBOM file describing the subject artifact.

Consumers must verify the attestation, not merely observe that one exists. The release verification record must include the artifact SHA-256, attestation verification output, repository, workflow identity, source SHA, and SBOM association. Do not issue an attestation for an artifact whose source/workflow provenance cannot be independently tied to the same commit.

References:
- https://docs.github.com/en/actions/concepts/security/artifact-attestations
- https://docs.github.com/en/actions/how-tos/secure-your-work/use-artifact-attestations/use-artifact-attestations
- https://docs.github.com/en/actions/reference/workflows-and-actions/workflow-syntax

## 4. Dependency advisory exception lifecycle

**Current status: PARTIAL.** The Desktop CI gate runs `npm audit --audit-level=high`: high/critical findings fail the gate; low/moderate findings remain report-only and require review. CI does not automatically run `npm audit fix`. There is no verified automated exception-waiver mechanism in the current repository.

Any future exception must be a temporary, auditable risk acceptance, not a suppression hidden in a lockfile. The record must include:
- ecosystem and exact package name;
- advisory identifier and affected version/range;
- severity and upstream advisory URL;
- affected product surface and reachability assessment;
- technical justification and compensating controls;
- accountable owner and independent reviewer;
- linked issue/remediation plan;
- creation/review date and explicit UTC expiry date (maximum 30 days);
- status: proposed, approved, expired, or revoked.

Rules:
1. proposed records do not waive CI failures;
2. only an explicit reviewer approval can authorize a temporary exception;
3. high/critical exceptions require a documented mitigation and remediation issue;
4. expired, revoked, malformed, or mismatched records must fail validation;
5. renewals require a new review and expiry, not silent date extension;
6. all exceptions must be removed after remediation and the removal recorded.

Until a schema-backed registry, validator, and CI enforcement are implemented and tested, the existing high/critical audit failure remains authoritative and no exception is considered active.

## 5. LAB-01 exit criteria

LAB-01 remains PARTIAL until:
- all three CircleCI Docker executor digests are captured from the exact jobs, pinned, and revalidated;
- the Android machine-image exception is reviewed and dated;
- clean-room reproducibility is implemented and passes on the exact commit;
- Android/Gradle and Desktop SBOMs are inspected and their scope documented;
- release-candidate provenance attestations are generated and verified for the exact artifacts;
- the advisory exception registry/lifecycle is implemented and enforced, or the project formally retains a no-waiver policy;
- CircleCI Android's first failing command/root cause is diagnosed, corrected with a minimal patch, and all six CircleCI jobs pass on one exact final HEAD.

A CI status from an earlier commit does not satisfy the exit criteria for a later commit.


## CircleCI Android SDK toolchain alignment patch — 2026-12-18

- CI patch commits: `420b15e5045b700e77d0e9e74fde789e8cf138bb` (install verified command-line tools archive) and `76f7d6fdb3c207e0cc0c6cd1e4e6c719025b612f` (preserve `yes | sdkmanager --licenses` pipefail handling).
- CircleCI now downloads official Android command-line tools build `15859902`, validates SHA-256 `4e4c464f145a7512b57d088ac6c278c03c9eea610886b35a5e0804e74eedf583`, installs it under `$ANDROID_HOME/cmdline-tools/22.0`, and uses that explicit sdkmanager for licenses plus `platforms;android-37.2` and `platform-tools` installation. The checksum is published on the official Android Developers download page: https://developer.android.com/studio/.
- Rationale: GitHub Actions #352 logs show its setup action replaced preinstalled Command-line Tools 20.0 with build 15859902 / directory 22.0, after which Android build, JVM tests, interchange, SBOM, and Room instrumentation passed. This CircleCI patch aligns the toolchain with that verified path. It is a controlled hypothesis, not a proven historical root cause; CircleCI first-failure logs remain unavailable.
- Validation pending: CircleCI must complete Android and Project Interchange Verify on the exact post-patch HEAD; GitHub Actions must complete its exact-HEAD workflow. No PASS claim until the relevant job status is final. Local build/test NOT_RUN.


## Advisory exception registry validator — implementation checkpoint

The repository now has an empty canonical registry at `security/advisory-exceptions.json`, a standard-library validator at `scripts/ci/validate_advisory_exceptions.py`, and unit tests at `tests/advisory_exceptions_test.py`. GitHub Actions and CircleCI Test Lab Catalog run the validator; the existing Python unit-test discovery job runs the tests. It enforces required record fields, allowed ecosystem/severity/status values, HTTPS issue links, unique IDs, independent reviewers, and a maximum 30-day approval window. The registry is empty. **This is metadata/lifecycle validation only; it does not create an npm audit waiver.** Existing high/critical npm audit failures remain authoritative.


## CircleCI Android toolchain alignment result — 2026-12-18

- The controlled command-line-tools parity experiment did not clear the CircleCI Android failure. Commit `420b15e5045b700e77d0e9e74fde789e8cf138bb` (first version) reports Android FAILURE at job `97070f1c-bc8a-4af4-a7e1-57d7341a3bdc`. Corrected commit `76f7d6fdb3c207e0cc0c6cd1e4e6c719025b612f` (including the `yes | sdkmanager --licenses` pipefail correction) also reports Android FAILURE at job `e6654148-2662-4933-8c54-79bb9e135ef2`. The later commit `8608dbfa4069c05f691e17e6905039c19df4ce58` also reports CircleCI Android FAILURE at job `5f9587a7-d20d-484d-93a0-57f2065b7755` while the four other contexts passed.
- Therefore aligning command-line tools to build `15859902` / version 22.0 is not sufficient to clear the blocker. It remains a diagnostic parity control, not a root-cause fix. Do not add further speculative Android changes; inspect the first failing CircleCI step before another patch.
- CircleCI job logs remain inaccessible through the current connectors; no CircleCI API token or dedicated connector is available. Android root cause remains BLOCKED / NOT_VERIFIED. Project Interchange Verify is withheld by the Android dependency.
- Current Android/Gradle build remains passing on GitHub Actions exact commits previously recorded; CircleCI uses a different managed machine executor and SDK provisioning path. The Android SDK 37.2 declaration itself is consistent with compileSdk release(37), minorApiLevel 2.
