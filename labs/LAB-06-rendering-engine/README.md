# LAB-06 — Rendering Engine

**Status:** PLANNED · **Execution:** NOT_RUN

## Scope
FFmpeg integration, render plans, MP4 output, codec discovery, progress, cancellation, and resolution capability checks.

## Planned checks
- Review exact FFmpeg source revision, configure flags, binary provenance, licenses, and redistribution obligations.
- Test MP4 output with independent metadata inspection and playback.
- Test low storage, cancellation, encoder unavailable, corrupt input, and partial-output cleanup.
- Verify 4K is offered only when device/encoder/memory checks pass.

## Licensing gate
No GPL/nonfree FFmpeg configuration or third-party codec is allowed by default. See docs/THIRD_PARTY_LICENSES.md.
