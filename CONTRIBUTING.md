# Contributing to CINEBEAT

## Before changing code

- Read [Architecture](docs/ARCHITECTURE.md), [Roadmap](docs/ROADMAP.md), and [Quality Gates](docs/QUALITY_GATES.md).
- Confirm the target module and its supported platform.
- Check dependency versions and licenses before adding packages or binaries.
- Keep changes scoped; do not mix unrelated refactors with feature work.

## Engineering workflow

Use **DIAGNOSIS → PATCH → TEST → VERIFY**.

- Explain the root cause before applying a fix.
- Add or update tests for behavior changes.
- Run the narrowest relevant checks, then broader checks when practical.
- Report commands and outcomes accurately. Unrun checks must be marked NOT_RUN.

## Pull requests

Include:
- problem and expected behavior;
- implementation summary and architectural impact;
- tests run, with exact outcomes;
- platform/device coverage;
- screenshots or recordings for UI changes where useful;
- dependency, license, and security implications;
- known limitations and follow-up work.

Do not commit personal media, generated renders, model weights, signing keys, credentials, or local environment files.
