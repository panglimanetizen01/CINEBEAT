# Shared Tests

Shared tests hold cross-platform fixtures and contract tests.

- Keep test fixtures small, deterministic, and redistributable.
- Include metadata describing format, sample rate, channels, duration, expected values, and provenance.
- Never use private user media as a committed fixture.
- Add golden project-format fixtures as Android and Desktop parsers are implemented.
- Publishing Contract v1 schemas, fixtures, and dependency-free semantic tests live under `core/publishing-contract/v1` and `tests/publishing_contract_v1_test.py`. Run with `python3 -m unittest discover -s tests -p '*_test.py' -v`.
