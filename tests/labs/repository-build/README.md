# LAB-01 — Repository build and dependency integrity

**Status:** `partial`

## Purpose

This laboratory covers repository build and dependency integrity for CINEBEAT.

## Executable entrypoints

- `.github/workflows/ci.yml`
- `.circleci/config.yml`

## CI coverage

- GitHub Actions: inspect `.github/workflows/ci.yml` for the exact job.
- CircleCI: inspect `.circleci/config.yml` for the exact job.


## Known gaps

- GitHub Actions and CircleCI build Desktop, Android and Native DSP. Desktop dependency lockfile/reproducibility audit, clean-room reproducibility and supply-chain attestation remain incomplete.

## Promotion criteria

Add deterministic fixtures, explicit expected outcomes, reproducible commands, supported-environment notes, pass/fail criteria and inspected CI evidence before marking this lab complete. Keep mock/simulator results separate from real device/provider integration.
