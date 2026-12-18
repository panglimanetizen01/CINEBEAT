# LAB-11 — Security

**Status:** PLANNED · **Execution:** NOT_RUN

## Scope
Local privacy, media/document permissions, imported project validation, path traversal, resource exhaustion, dependencies, and native boundary safety.

## Planned checks
- Fuzz project JSON, metadata parsers, archive import, and file names.
- Test oversized dimensions, duration, sample counts, and malformed media.
- Inspect permissions and verify no silent network transfer of media.
- Run dependency and secret scans; review native memory safety.
- Verify logs omit private file paths and user content.
