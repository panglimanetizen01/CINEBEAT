# Rendering Engine

**Status:** architecture scaffold; FFmpeg is not integrated or bundled yet.

## Design
- Convert the editor state into an immutable, validated render plan.
- Keep render orchestration independent of UI and timeline state.
- Use an FFmpeg adapter behind a stable interface.
- Detect encoder, codec, memory, storage, and resolution capabilities at runtime.
- Render to a temporary file, verify the result, then publish atomically.
- Support progress, cancellation, diagnostics, and cleanup after failure.

## Licensing gate
Pin the exact FFmpeg source revision and configure flags before building binaries. Do not enable GPL or nonfree components by default. Document the dynamic-linking/source/notice strategy for the chosen distribution model. No prebuilt FFmpeg binaries are included.
