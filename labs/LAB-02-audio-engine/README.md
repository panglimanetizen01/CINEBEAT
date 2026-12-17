# LAB-02 — Audio Engine

**Status:** DSP PRIMITIVES ADDED · **Execution:** NOT_RUN

## Scope
Local audio import/decoding, waveform/envelope, RMS, peak, zero-crossing rate, BPM, and beat candidates.

## Planned checks
- Run native CMake/CTest suite.
- Add deterministic PCM fixtures with known sample rate, channels, and duration.
- Verify empty, silent, clipped, NaN/Inf, mono, and multi-channel inputs.
- Validate BPM/beat estimators against synthetic click tracks and annotated audio.
- Benchmark representative low/mid/high-tier Android devices.

## Current limitation
Committed C++ functions are small signal primitives, not a decoder, BPM estimator, or complete audio engine.
