# CINEBEAT — Master Execution Plan

Status: **PHASE 1 ACTIVE — ENGINEERING FOUNDATION**  
Execution policy: **STRICT SEQUENTIAL — PHASE 1 → 2 → 3 → 4 → 5**  
Last roadmap decision: 2026-12-18

This is the canonical product-development roadmap. It supersedes the former Phase 0–8 sequencing. Historical notes elsewhere in this repository remain evidence snapshots, not current phase authorization.

## Non-negotiable execution rules

1. A phase may start only after every mandatory acceptance criterion for the preceding phase is verified.
2. A scaffold, interface, placeholder, mock, or partial implementation is not a completed product feature.
3. `NOT_STARTED`, `IMPLEMENTED_NOT_VERIFIED`, `NOT_RUN`, `BLOCKED`, `PARTIAL`, and `VERIFIED` must remain distinct. Never promote status without evidence.
4. CI evidence is bound to an exact commit SHA. Evidence from an ancestor commit does not automatically validate a descendant.
5. Diagnose root causes; do not hide failures, skip tests, weaken assertions, or relabel infrastructure failures as source passes.
6. After every significant patch, run relevant unit, integration, instrumentation, contract, and regression checks.
7. Update Markdown documentation, lab READMEs, the lab manifest, artifact contracts, and the Notion CINEBEAT Skill whenever implementation or verified status changes.
8. No merge, release, force-push, or default-branch modification without explicit authorization.
9. External hardware/provider tests must be reported separately from deterministic CI. If unavailable, record `BLOCKED` with evidence and the required environment; do not claim the gate passed.
10. Local commands not actually run are `NOT_RUN`.

## Phase 1 — Engineering Foundation (ACTIVE)

Objective: establish stable repository, architecture, data, persistence, import, native, and build/test foundations before product-engine execution.

### Required work

**1. Repository & architecture**
- Audit the complete repository and module boundaries.
- Verify Android, Desktop, Native, and shared-module responsibilities and contracts.
- Resolve dependency/version/configuration conflicts and contradictory build settings.
- Document architecture decisions and supported platform boundaries.

**2. Build & CI/CD**
- GitHub Actions and CircleCI must pass on the same exact commit.
- Android and Desktop builds must pass.
- Native DSP tests must pass.
- Publishing contract and project interchange checks must pass.
- Resolve every deterministic pipeline failure; classify external infrastructure failures with evidence.

**3. Project format & data contracts**
- Specify and validate project format and compatibility rules.
- Verify serialization/deserialization and cross-platform golden fixtures.
- Define safe, non-destructive migrations and unknown-version behavior.
- Prove no data loss across supported upgrades.

**4. Database & persistence**
- Stabilize schema and migration history.
- Verify CRUD for all core entities.
- Test transactions, rollback, consistency, and failure boundaries.
- Verify restart/recovery without project corruption.

**5. Media import (LAB-04)**
- SAF import and provider behavior.
- MIME/type and metadata policy plus actual decoder validation.
- Bounded copy and file-size policy.
- Temporary/partial file cleanup and retry.
- Database/file synchronization and persistence-failure handling.
- Real ENOSPC/full-storage behavior, process-kill recovery, and physical-device/provider validation.
- Desktop media lifecycle boundary must be implemented or explicitly accepted as a documented platform limitation before this phase gate can pass.

**6. Native DSP foundation**
- Validate native build/test integration and platform contracts.
- Verify error handling, resource ownership, and lifecycle boundaries.

**7. Documentation**
- Keep all Markdown docs, artifact contracts, lab READMEs, manifest, and Notion Skill aligned with the actual implementation and evidence.

### Required Phase 1 labs

- LAB-01 Repository/build/dependency integrity — must be complete and verified.
- LAB-02 Project format/data contracts/interchange — must be complete and verified.
- LAB-03 Database/persistence/recovery — must be complete and verified.
- LAB-04 Media import — must be complete and verified.
- LAB-06 Native DSP foundation — must be complete and verified.

### Phase 1 exit gate — ALL mandatory

- All critical architecture blockers closed.
- LAB-01, LAB-02, LAB-03, LAB-04, and LAB-06 are VERIFIED with complete lab evidence.
- No unresolved test failure or known data-corruption defect.
- GitHub Actions and CircleCI are green on the same exact commit.
- Android and Desktop builds pass.
- Native DSP, publishing contract, and project interchange pass.
- Required regression suites pass.
- Real-device/provider, ENOSPC, and process-kill requirements have evidence; an unavailable environment remains BLOCKED and prevents gate passage.
- All documentation and Notion Skill are synchronized to the verified commit/state.

**Current known restriction:** LAB-04 is PARTIAL. Prior evidence covers deterministic cleanup/retry/sync failures and database close/reopen recovery, but does not establish real ENOSPC/full-disk, abrupt OS process kill/power loss, physical SAF provider/device behavior, expanded hostile-media coverage, or Desktop media lifecycle. Do not enter Phase 2.

## Phase 2 — Core Engine & Playback (LOCKED)

Objective: make CINEBEAT reliably load, play, control, and recover audio.

Required work:
- LAB-05 Playback Lifecycle.
- Audio playback engine and track loading/unloading.
- Play, pause, resume, stop, seek, and accurate position tracking.
- Audio-session lifecycle, routing, and output-device handling.
- Native DSP integration.
- Decoder/device failure handling and playback recovery.
- UI/engine state synchronization.
- Android/Desktop playback consistency.

Exit gate:
- LAB-05 VERIFIED.
- Playback lifecycle and all transport operations pass acceptance tests.
- No known audio resource leak or normal-lifecycle crash.
- Seek/position accuracy meets defined criteria.
- Engine recovery and Android/Desktop integration are verified.
- CI and regression suites pass.

## Phase 3 — Creative Editing (LOCKED)

Objective: enable real project editing with durable, recoverable changes.

Required work:
- LAB-07 Timeline Editing.
- Track and audio-clip management.
- Split, trim, move, delete, zoom, and navigation.
- Editing state, undo/redo, autosave, and recovery.
- LAB-08 Lyrics Timing.
- Lyrics import/editing and line/word timing.
- Lyrics/playback synchronization.
- Durable editing persistence and project reopening.

Exit gate:
- LAB-07 and LAB-08 VERIFIED.
- All editing operations and undo/redo are consistent.
- Lyrics timing synchronizes with playback.
- Autosave/recovery succeeds and no accepted edit is lost.
- Android/Desktop behavior and CI are verified.

## Phase 4 — Visual Effects & Rendering (LOCKED)

Objective: produce validated audio-visual output from an edited project.

Required work:
- LAB-09 Visual Effects and visualizer.
- Audio-reactive effects and visual/timeline synchronization.
- Effect configuration and deterministic render inputs.
- LAB-10 Render Output.
- Rendering pipeline, audio/video encoding, and export configuration.
- Progress, cancellation, retry, and temporary-output cleanup.
- Output integrity and playback validation.

Exit gate:
- LAB-09 and LAB-10 VERIFIED.
- Effects meet their specification.
- Supported output formats render and play correctly.
- Audio/visual synchronization is verified.
- Interruption, cancellation, retry, and cleanup are tested.
- No known render resource leak; CI and regression suites pass.

## Phase 5 — Stabilization, Security & Release Readiness (LOCKED)

Objective: validate the complete product for real users and release.

Required work:
- LAB-11 Offline Resource Recovery.
- LAB-12 Security, Accessibility, Performance, and Platform Compatibility.
- Security, permission, and file-access audits.
- Malformed/untrusted media and project testing.
- Stress, memory-leak, CPU, and rendering performance tests.
- Accessibility acceptance testing.
- Android physical-device and Desktop compatibility matrix.
- Full end-to-end and regression testing.
- Backup/recovery and crash handling.
- Release build, checksums, changelog, known issues, and release documentation.

Exit gate:
- LAB-11 and LAB-12 VERIFIED.
- No critical security, data-corruption, or crash blocker.
- Performance and accessibility meet documented acceptance criteria.
- Full end-to-end workflows and regression suite pass.
- Android physical-device and Desktop compatibility are verified.
- Release build and release documentation are complete.
- All product acceptance criteria are satisfied.

## Status vocabulary

| Status | Meaning |
|---|---|
| NOT_STARTED | Work has not begun. |
| IMPLEMENTED_NOT_VERIFIED | Code exists; required validation is incomplete. |
| NOT_RUN | A specific test/check has not been executed. |
| BLOCKED | External dependency/environment prevents validation; evidence and unblock condition are recorded. |
| PARTIAL | Some lab scope is executable/verified, but mandatory scope remains open. |
| VERIFIED | Acceptance criteria passed with reproducible evidence on the stated commit/environment. |
| TUNTAS / GATE PASSED | Every mandatory exit criterion for the phase is VERIFIED. |

## Required workflow

**DIAGNOSIS → PATCH → TEST → VERIFY → GATE PASSED**

Do not calculate progress from commit count. Report completion only from verified acceptance criteria. The next authorized work remains Phase 1 only.

## Current execution snapshot — 2026-12-18 (supersedes earlier snapshots)

Phase 1 remains ACTIVE. Phases 2–5 remain LOCKED.

| Lab | Phase 1 acceptance | Broader lab status |
|---|---|---|
| LAB-01 Repository/build/dependency integrity | VERIFIED | PARTIAL — repository-wide SBOM/provenance and CircleCI Docker digest hardening remain later-phase work |
| LAB-02 Project format/interchange | VERIFIED | PARTIAL — future legacy policy and physical handoff remain outside v1 Phase 1 acceptance |
| LAB-03 Database/persistence | VERIFIED | PARTIAL — backup/restore and physical long-duration/corruption recovery remain open |
| LAB-04 Media import | PARTIAL / BLOCKER | PARTIAL — physical SAF/provider/device, expanded hostile-media corpus, Desktop lifecycle boundary |
| LAB-06 Native DSP foundation | VERIFIED | PARTIAL — BPM/beat/section algorithms, fuzzing and ARM performance belong to later phases |

Exact evidence commit: 55d0634547aebb2e4bcf4f1b317f8a1b884a85c8. GitHub Actions run #50318538543 SUCCESS 5/5 and CircleCI 6/6 contexts SUCCESS on the same SHA. Inspected Android JUnit artifact 17236013610: 42/42 JVM and 51/51 API 36 instrumentation tests passed, zero failures/errors/skips. The actual bounded-filesystem ENOSPC test and abrupt separate-worker-process termination/recovery test both passed. Android SBOM artifact 17236236963: CycloneDX 1.6, 272 components, no missing versions. Desktop SBOM artifact 17237115611: CycloneDX 1.5, 27 components, no missing versions.

**Gate decision: NOT PASSED / BLOCKED.** The only currently identified Phase 1 lab blocker is LAB-04's physical Android SAF/provider/device validation, expanded malformed/hostile-media corpus, and Desktop media lifecycle implementation or explicit approved/documented platform boundary. ENOSPC and abrupt worker process-kill recovery are now VERIFIED and must not be repeated without a regression reason. Local Gradle is NOT_RUN. No Phase 2 work is authorized.
