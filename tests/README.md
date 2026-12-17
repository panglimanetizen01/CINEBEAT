# Shared Tests

Shared tests hold cross-platform fixtures and contract tests.

- Keep test fixtures small, deterministic, and redistributable.
- Include metadata describing format, sample rate, channels, duration, expected values, and provenance.
- Never use private user media as a committed fixture.
- Add golden project-format fixtures here as Android and Desktop parsers are implemented.
