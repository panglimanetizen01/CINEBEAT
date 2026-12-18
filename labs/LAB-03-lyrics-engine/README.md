# LAB-03 — Lyrics Engine

**Status:** PLANNED · **Execution:** NOT_RUN

## Scope
Manual lyric entry, timestamp editing, local Whisper.cpp transcription, correction workflow, and synchronization.

## Planned checks
- Verify manual lyric editing without model files or network access.
- Test timestamp ordering, overlaps, empty lines, Unicode, and long text.
- Evaluate Whisper.cpp model licenses, checksums, sizes, supported ABIs, RAM, CPU, thermal behavior, and latency.
- Verify transcription is opt-in, cancellable, and never uploads audio.
- Compare generated timestamps with manually annotated fixtures.

## Guardrail
Do not commit model weights. Model acquisition must be explicit and include checksum/license metadata.
