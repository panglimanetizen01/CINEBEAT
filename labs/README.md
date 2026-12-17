# CINEBEAT Verification Labs

> **Inventory authority:** the current, canonical verification-lab catalog is [tests/labs/README.md](../tests/labs/README.md), backed by [tests/labs/manifest.json](../tests/labs/manifest.json). Use that catalog for LAB-01 through LAB-12 identifiers, implementation status, executable entrypoints, and CI mapping.

This directory preserves the original subsystem-oriented lab notes (Android Core, Audio Engine, Lyrics, Templates, Rendering, and related areas). Its historical LAB numbering and initial-state table predate the canonical test-lab catalog and must not be used as current status or CI evidence.

A lab is PASS only when its inputs, environment, expected results, actual command output, and reviewer are recorded. A planned or scaffolded lab is not product test coverage. Mocks/simulators must remain distinct from real device/provider integration.

For current verification status and the inventory validation command, see [the canonical test-lab catalog](../tests/labs/README.md).
