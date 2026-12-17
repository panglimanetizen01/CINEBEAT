# Lyrics Engine

**Status:** architecture scaffold; Whisper.cpp is not integrated yet.

## Requirements
- Manual lyrics editing and timing must work without AI or network access.
- Whisper.cpp inference runs locally on the device; audio is never uploaded.
- Model acquisition is explicit, checksum-verified, and separate from inference.
- Model files are not committed to Git.
- Transcription must support cancellation, progress, and user correction.

## Integration sequence
1. Pin an upstream Whisper.cpp commit and record its license/provenance.
2. Build a minimal Android NDK/CMake adapter for supported ABIs.
3. Define a JNI boundary with explicit ownership and lifetime rules.
4. Benchmark model variants for RAM, CPU, latency, and thermal behavior.
5. Add deterministic adapter tests and annotated transcription fixtures.

No third-party native source or model weights are vendored in this scaffold.
