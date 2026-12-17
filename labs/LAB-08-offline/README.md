# LAB-08 — Offline Mode

**Status:** SCAFFOLD · **Execution:** NOT_RUN

## Scope
Project creation, local media selection, editing, DSP, lyrics, templates, rendering, and recovery without network access.

## Planned checks
- Run Android and Desktop after clean install with network disabled.
- Verify no analytics, telemetry, remote fonts, or API requests are required for core flows.
- Confirm cached Desktop app shell opens offline after one successful online load.
- Verify optional model acquisition is separate from offline inference.

## Known scaffold note
The Desktop shell currently references no remote font. The offline cache and runtime behavior still require validation.
