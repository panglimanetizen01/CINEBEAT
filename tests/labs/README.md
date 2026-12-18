# CINEBEAT Testing Labs

This directory is the canonical test-lab inventory. Each lab has a dedicated README, explicit implementation status, executable entrypoints where they exist, and known gaps. Required Phase 1 labs also carry a machine-validated phase1AcceptanceStatus separate from broader lab maturity.

Validate the inventory from repository root:

```sh
python3 tests/labs/validate_manifest.py
```

- **partial**: executable test entrypoints exist, but documented product scope remains uncovered.
- **scaffolded**: scope and laboratory directory exist; executable product tests do not yet exist.

| ID | Laboratory | Broader status | Phase 1 acceptance |
|---|---|---|
| LAB-01 | [Repository build and dependency integrity](repository-build/README.md) | partial | VERIFIED |
| LAB-02 | [Contracts, schemas and project-format compatibility](contracts-and-project-format/README.md) | partial | VERIFIED |
| LAB-03 | [Database persistence and recovery](database-persistence/README.md) | partial | VERIFIED |
| LAB-04 | [Media import and file-boundary validation](media-import/README.md) | partial | PARTIAL |
| LAB-05 | [Playback lifecycle and resource management](playback-lifecycle/README.md) | scaffolded | LOCKED — Phase 2 |
| LAB-06 | [Native DSP correctness and numerical stability](native-dsp/README.md) | partial | VERIFIED |
| LAB-07 | [Timeline editing and edit-history invariants](timeline-editing/README.md) | scaffolded | LOCKED — Phase 3 |
| LAB-08 | [Lyrics timing and synchronization](lyrics-timing/README.md) | scaffolded | LOCKED — Phase 3 |
| LAB-09 | [Templates, transitions and visual-effect parameters](visual-effects/README.md) | scaffolded | LOCKED — Phase 4 |
| LAB-10 | [Render output integrity and cancellation](render-output/README.md) | scaffolded | LOCKED — Phase 4 |
| LAB-11 | [Offline operation, resource pressure and crash recovery](offline-resource-recovery/README.md) | scaffolded | LOCKED — Phase 5 |
| LAB-12 | [Security, accessibility, performance and platform compatibility](security-accessibility-performance/README.md) | scaffolded | LOCKED — Phase 5 |

A scaffolded lab is an engineering gap, not a passing test. Promote it only after adding deterministic fixtures, executable tests, CI execution, and inspected evidence. Mocks/simulators must never be represented as real provider/device integration.


The validator rejects a TUNTAS gate unless every Phase 1 required lab is VERIFIED, and rejects unlocking later phases before Phase 1 passes.
