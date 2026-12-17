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
