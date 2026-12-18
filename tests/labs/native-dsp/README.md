# LAB-06 — Native DSP correctness and numerical stability

**Status:** `partial`

## Purpose

This laboratory covers native dsp correctness and numerical stability for CINEBEAT.

## Executable entrypoints

- `audio-engine/native/CMakeLists.txt`
- `audio-engine/native/tests/audio_dsp_test.cpp`

## CI coverage

- GitHub Actions: inspect `.github/workflows/ci.yml` for the exact job.
- CircleCI: inspect `.circleci/config.yml` for the exact job.


## Known gaps

- Native DSP CTest exists. BPM/beat/section golden corpus, fuzzing and ARM performance/tolerance coverage remain incomplete.

## Promotion criteria

Add deterministic fixtures, explicit expected outcomes, reproducible commands, supported-environment notes, pass/fail criteria and inspected CI evidence before marking this lab complete. Keep mock/simulator results separate from real device/provider integration.

## Phase 1 gate status — VERIFIED

Verified on commit `95437b49cd523ee8a825b568a9ce534916e7149d`: GitHub Actions Native DSP tests and CircleCI Native Audio both passed on the same SHA. C++ tests include null pointer/count handling, signed-zero crossing behavior, all-non-finite inputs, extreme finite float values, and a deterministic 512 × 256 numerical property sweep. BPM/beat/section algorithms and golden corpora belong to Phase 2; ARM performance/tolerance and fuzzing remain Phase 5. The broader LAB-06 status remains `partial` for those later-phase scopes.
