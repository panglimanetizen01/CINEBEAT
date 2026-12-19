# CINEBEAT — Master Execution Plan

## Desktop browser storage durability policy — implementation candidate

- Desktop IndexedDB project/media storage now reads the browser's current persistence state and requests `navigator.storage.persist()` only from explicit project-create or audio-import user actions. The request is cached once per store instance; denied, unsupported, or throwing APIs do not block normal local project operations.
- The UI reports whether persistent storage is granted, denied, or unavailable. Denied/unavailable states warn that browser-managed eviction may occur and advise maintaining an independent backup. A grant does not protect against users clearing site data or private-browsing session cleanup.
- QuotaExceededError remains a separate storage-capacity failure and must continue to roll back the IndexedDB transaction without changing project references or leaving partial assets.
- API reference: https://developer.mozilla.org/en-US/docs/Web/API/StorageManager/persist and https://developer.mozilla.org/en-US/docs/Web/API/Storage_API/Storage_quotas_and_eviction_criteria.
- Unit and Chromium smoke coverage is implemented and exact-HEAD CI is now VERIFIED on da6f8497895e56a9ae216c6bfa8ad0f83d598491. Firefox/Safari codec/runtime and eviction behavior plus physical Android system picker/provider matrix remain unverified. LAB-04 stays PARTIAL until all external acceptance criteria pass.

## Exact-HEAD verification — 2026-12-19 — 75da41430a8729a7352fc119a306aad808c0c3e0

- GitHub Actions run [#50446618402](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50446618402) completed SUCCESS; all five jobs and all Android steps completed SUCCESS, including assemble/JVM tests, Android/Desktop interchange, SBOM generation/upload, API 36 Room instrumentation, strict JUnit verification, and report upload.
- Inspected Android artifact [17293196601](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50446618402/artifacts/17293196601): JVM unit tests 42/42 across six suites; API 36 connected instrumentation 58/58 across seven suites; zero failures, errors, or skips. The three DocumentsProvider importer tests passed, as did real filesystem ENOSPC cleanup, actual worker-process-kill recovery, six-format full-track decode fixtures, bounded deterministic mutation corpus, and 12 truncated/zeroed fixture variants.
- Instrumentation exit code is 0. Captured emulator logcat has zero `FATAL EXCEPTION` entries and no CINEBEAT process fatal/ANR; the single `ANR in` match belongs to `com.google.android.gms.persistent`, not CINEBEAT.
- CircleCI commit statuses on this exact SHA report 6/6 SUCCESS: Test Lab Catalog, Publishing Contract, Native Audio, Desktop, Android, and Project Interchange Verify.
- Desktop CI passed typecheck, production build, its 61-test suite, Chromium IndexedDB persistence/reload, and bounded-profile quota rollback smoke. Android and Desktop dependency SBOM artifacts were generated/uploaded.
- This verifies emulator-backed DocumentsProvider ContentResolver integration and Chromium CI behavior, not physical Android system `ACTION_OPEN_DOCUMENT` interoperability or OEM/cloud/removable-storage providers, browser storage eviction policy, or Firefox/Safari parity. LAB-04 remains PARTIAL; Phase 1 ACTIVE/BLOCKED; Phases 2–5 LOCKED. No merge, release, force-push, or default-branch change.

Status: **PHASE 1 ACTIVE — ENGINEERING FOUNDATION**  
Execution policy: **STRICT SEQUENTIAL — PHASE 1 → 2 → 3 → 4 → 5**  
Last roadmap decision: 2026-12-19

## Latest exact-HEAD CI checkpoint — 2026-12-19

- Branch/source HEAD: `715dc9f86c59ad553be91faad2edd019bf03ea3d` on `work/cinebeat-foundation`.
- GitHub Actions [run #50445817785](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50445817785) completed SUCCESS 5/5 jobs; CircleCI reports 6/6 SUCCESS contexts on this same exact SHA.
- Inspected Android report artifact [17292732171](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50445817785/artifacts/17292732171): JVM unit tests 42/42 across six suites; API 36 connected instrumentation 58/58 across seven suites; zero failures, errors, or skips. Strict JUnit verification and report upload succeeded. All three DocumentsProvider importer tests passed.
- Emulator logcat has no CINEBEAT FATAL EXCEPTION or ANR markers; instrumentation exit code is 0.
- Android CycloneDX 1.6 SBOM [17292970481](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50445817785/artifacts/17292970481): 272 components and 273 dependency records. Desktop SBOM [17292756099](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50445817785/artifacts/17292756099) uploaded successfully.
- Desktop job passed typecheck, production build, 61-test suite, Chromium IndexedDB persistence/reload, and bounded-profile quota rollback smoke. Native DSP, Publishing Contract, Test Lab Catalog, and project interchange jobs passed.
- Remaining LAB-04 blockers: physical Android system `ACTION_OPEN_DOCUMENT` and OEM/cloud/removable-storage providers; browser eviction policy; Firefox/Safari codec/runtime parity. LAB-04 PARTIAL; Phase 1 ACTIVE/BLOCKED; Phases 2–5 LOCKED.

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

**Current known restriction:** LAB-04 is PARTIAL. Exact-HEAD evidence now verifies actual bounded-filesystem ENOSPC, abrupt worker-process-kill recovery, six-format decode, the 66-case deterministic mutation corpus, Android API 36 ContentResolver DocumentsProvider integration, Desktop media lifecycle, Chromium persistence/reload, and bounded-profile quota rollback. Physical Android system ACTION_OPEN_DOCUMENT/provider/device behavior, browser eviction policy, and Firefox/Safari parity remain unverified. Do not enter Phase 2.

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

## Exact-HEAD status update — 2026-12-18

Exact-HEAD verification — 2c134121dc46d8b183178a5b61480f73f87a9e2b (GitHub Actions run #50329151539, 2026-12-18):
- GitHub Actions completed SUCCESS 5/5 jobs.
- CircleCI commit statuses: 6/6 SUCCESS on the same SHA. CircleCI logs were not independently inspected; its Android job is assembleDebug + JVM unit tests, not emulator instrumentation.
- Inspected Android JUnit artifact 17241613772: JVM 42/42; API 36 instrumentation 52/52; zero failures, errors, or skipped tests. Suites: Room 27, decoder 7, private media store 7, process-kill recovery 1, import coordinator 5, project lifecycle 5.
- New rejectsDeterministicMalformedMediaCorpus passed, covering ten deterministic malformed inputs.
- Actual bounded-filesystem ENOSPC and abrupt separate-worker-process-kill recovery tests also passed.
- Android SBOM 17241607959: CycloneDX 1.6, 272 components, root 0.1.0, no missing versions. Desktop SBOM 17240709060: CycloneDX 1.5, 27 components, root 0.1.0, no missing versions. Android/Desktop only, not repository-wide SBOM.
- Local Gradle remains NOT_RUN. No PR, merge, release, force-push, or default-branch modification.

LAB-01, LAB-02, LAB-03, and LAB-06 Phase 1 acceptance are VERIFIED; their broader lab maturity remains PARTIAL for later-phase scope. LAB-04 remains PARTIAL: real ENOSPC, abrupt worker-process-kill recovery, and the initial deterministic malformed-media corpus are VERIFIED. Remaining blockers are physical Android SAF/provider/device validation, broader cross-format hostile-media corpus, and the Desktop media lifecycle decision/implementation. Phase 1 remains ACTIVE; Phases 2–5 remain LOCKED.

## Latest exact-HEAD checkpoint — 2026-12-18

Exact-HEAD verification — d825dc56b24f416c03c10b793fe06e9942058ed3 (GitHub Actions run #50332122115, 2026-12-18):
- GitHub Actions SUCCESS 5/5 jobs; CircleCI SUCCESS 6/6 contexts on the same SHA.
- Inspected Android JUnit artifact 17241514667: JVM 42/42; API 36 connected instrumentation 53/53; zero failures, errors, or skipped tests. Suites: Room 27, decoder 8, private media store 7, process-kill recovery 1, import coordinator 5, project lifecycle 5.
- decodesAllDeclaredAudioMimeFixturesThroughEndOfStream passed against six generated fixtures: AAC/ADTS, FLAC, M4A/AAC, MP3, Ogg/Vorbis, and WAV/PCM. The test validates all seven declared MIME labels, including audio/x-wav alias, and decodes each fixture through EOS.
- rejectsDeterministicMalformedMediaCorpus passed ten deterministic malformed inputs. Real bounded-filesystem ENOSPC and abrupt separate-worker-process-kill recovery also passed.
- Inspected Android SBOM 17242678500: CycloneDX 1.6, 272 components, root 0.1.0, zero missing/unspecified versions. Inspected Desktop SBOM 17240519861: CycloneDX 1.5, 27 components, root 0.1.0, zero missing/unspecified versions. These are Android/Desktop SBOMs only, not repository-wide SBOM proof.
- Native DSP CTest log: 1/1 target passed. Local Gradle remains NOT_RUN. No PR, merge, release, force-push, or default-branch modification.

Phase 1 acceptance: LAB-01 VERIFIED, LAB-02 VERIFIED, LAB-03 VERIFIED, LAB-04 PARTIAL/BLOCKER, LAB-06 VERIFIED. The manifest records these independently from broader lab maturity and its validator prevents Phase 2–5 unlocking before Phase 1 is TUNTAS.

LAB-04 now has passing full-track decode fixtures for all declared Android MIME families: AAC/ADTS, FLAC, M4A/AAC, MP3, Ogg/Vorbis, and WAV/PCM. The initial ten-case malformed-media corpus, real ENOSPC, and abrupt worker-process-kill recovery also pass. Remaining blockers: physical Android SAF/provider/device validation; broader adversarial cross-format corpus/fuzzing and cleanup coverage; and Desktop media lifecycle implementation or explicit approved/documented platform boundary. Phase 1 remains ACTIVE / BLOCKED. Phases 2–5 remain LOCKED.


## Exact-HEAD verification — LAB-04 malformed-media extension — 2026-12-18

- Source/test HEAD: `c9a5576c88941399c5972733636bdd4cb1aeb126` (commit: `test: reject corrupted variants across supported audio formats`).
- GitHub Actions run [#50333953771](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50333953771): completed SUCCESS, 5/5 jobs (Android debug build/unit tests, test-lab inventory, Desktop typecheck/production build, Native DSP, Publishing Contract).
- CircleCI commit statuses: 6/6 SUCCESS on the same SHA (publishing-contract, test-lab-catalog, native-audio, desktop, android, project-interchange-verify). These are GitHub-reported status contexts; CircleCI job logs were not independently inspected.
- Downloaded and inspected Android test artifact [17243718352](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50333953771/artifacts/17243718352): JVM unit tests 42/42 and API 36 connected instrumentation 54/54; zero failures, errors, or skipped tests. Explicit testcase `AndroidAudioDecoderValidatorTest.rejectsTruncatedAndZeroedFixturesAcrossSupportedFormats` is present and passed. It validates 12 corrupt payload variants (truncated and zero-filled payloads across six fixture formats: AAC/ADTS, FLAC, M4A/AAC, MP3, Ogg/Vorbis, WAV/PCM).
- Inspected Android SBOM artifact 17244405929: CycloneDX 1.6, 272 components, root CINEBEAT-Android 0.1.0, zero missing component versions. Inspected Desktop SBOM artifact 17242472686: CycloneDX 1.5, 27 components, root desktop 0.1.0, zero missing component versions. This is Android/Desktop SBOM evidence only, not repository-wide SBOM coverage.
- Android, Desktop, Native DSP, publishing-contract and lab-inventory jobs all passed. Local Gradle remains NOT_RUN. No PR, merge, release, force-push, or default-branch modification.
- This exact-HEAD run verifies the new 12-variant deterministic corruption test. It does not complete broad adversarial fuzzing, physical Android SAF/provider/device validation, or Desktop media lifecycle.

Phase 1 remains ACTIVE / BLOCKED; LAB-04 remains PARTIAL. Remaining blockers: (1) physical Android SAF import on a supported device and representative document providers; (2) broader adversarial cross-format corpus/fuzzing and cleanup/resource-boundary coverage beyond the current deterministic cases; (3) Desktop media lifecycle implementation and tests, or an explicitly approved and documented platform boundary. Phases 2–5 remain LOCKED.


## Exact-HEAD verification — LAB-04 and Phase 1 gate checkpoint — 2026-12-18

- Verified branch: `work/cinebeat-foundation`; exact HEAD: `1f12470d6501296fbbeb61c6bb968e5015207d56`.
- GitHub Actions run [#50336987972](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50336987972) completed SUCCESS, 5/5 jobs: Android debug build/unit tests, test-lab inventory, Desktop typecheck/production build, Publishing Contract v1, and Native DSP.
- CircleCI status contexts reported through GitHub: 6/6 SUCCESS on the same exact SHA (publishing-contract, test-lab-catalog, desktop, native-audio, android, project-interchange-verify). CircleCI job logs were not independently inspected.
- Downloaded and inspected Android JUnit artifact 17245347282: JVM unit tests 42/42 and API 36 connected instrumentation tests 54/54; zero failures, errors, or skipped tests. Instrumentation includes Room project/media lifecycle, full-track decoder fixtures, six-format malformed/truncated/zeroed media checks, bounded storage, cleanup, cancellation, and actual worker-process-kill recovery cases.
- The Android and Desktop build/test jobs passed on this SHA. This checkpoint does not add evidence of physical Android hardware/SAF-provider behavior. The inspected JUnit archive is the Android report artifact; no claim is made here that the latest SBOM artifact contents were re-inspected.
- Local Gradle remains NOT_RUN. No PR, merge, release, force-push, or default-branch modification.

Phase 1 remains ACTIVE / BLOCKED; LAB-04 remains PARTIAL. The remaining mandatory blockers are physical Android SAF/provider/device validation and broader adversarial cross-format fuzzing plus cleanup/resource-boundary coverage. Desktop media import/decoding is not part of the currently implemented Desktop companion scope described by the architecture; do not silently treat the current file-picker shell as a completed media lifecycle or start Phase 2. Phases 2–5 remain LOCKED.


## Desktop media lifecycle — gate clarification

The Desktop product boundary is described as a companion for project review and editing where browser capabilities permit. The current Desktop shell only selects a local audio file; it does not import, decode, or persist that media. This architecture description is not an approval to defer the Desktop media lifecycle. For Phase 1 LAB-04, the requirement remains open until the lifecycle is implemented and tested, or the user explicitly approves a documented platform boundary.


## Desktop project/media lifecycle implementation

- Project Format v1 documents persist in IndexedDB under stable project IDs.
- Audio bytes persist as project-scoped Blob records, separate from the portable project JSON.
- Import validates declared MIME against an allowlist, compares actual bytes read with the File byte count, and validates the actual encoded content through `AudioContext.decodeAudioData`.
- Desktop resource policy: 50 MiB encoded input, decoded duration no longer than 10 minutes, and at most 40 million decoded channel-samples. This is a Desktop-specific memory-safety policy; Android's SAF streaming policy remains separate.
- The asset Blob and updated project document are written in one IndexedDB read-write transaction. Replaced project-scoped assets no longer referenced by the new document are removed in the same transaction.
- The UI restores the latest local project on reload, retrieves the persisted Blob, and provides local audio preview with object-URL cleanup.
- Node tests cover decoder success/failure, MIME and byte budgets, decoded duration/sample limits, sanitized display names, project persistence, media replacement cleanup, and missing-project failure using an in-memory IndexedDB test double.
- Exact-HEAD CI is pending for this implementation. Real-browser codec/quota/eviction matrix and physical Android SAF/provider/device validation remain open.


## Expanded Android adversarial media corpus — exact source commit pending final CI

The Android instrumentation test `exercisesBoundedDeterministicMutationsAcrossSupportedFormats` now applies 11 variants to each of the six checked-in media fixtures (AAC/ADTS, FLAC, M4A/AAC, MP3, Ogg/Vorbis, WAV/PCM): half truncation, zeroed prefix, deterministic container-header mutation, and eight seeded bit-flip variants. Total: 66 bounded decoder cases. Each fixture is limited to 1 MiB, each decoder case has a 2-second validator deadline and 5-second observed wall-clock ceiling, and the temporary mutation file must be removed. Seeded randomness is fixed for reproducibility. This is deterministic mutation-based robustness testing, not coverage-guided fuzzing.

Source SHA: `33bb98f967313cdf49c61945c58be95e90456903`. GitHub Actions Android instrumentation and CircleCI Android exact-SHA results are pending; do not mark this corpus VERIFIED until the JUnit artifact and exact-SHA status contexts are inspected.


## Android SAF DocumentsProvider boundary tests — IMPLEMENTED, exact-HEAD validation pending

A test-only Android `DocumentsProvider` is registered in the `androidTest` manifest with the platform-required `android.permission.MANAGE_DOCUMENTS` provider protection and document-provider metadata. Instrumentation tests grant narrow read access to a generated document URI and exercise the actual `ContentResolver` path consumed by `AndroidMediaAssetImporter`.

The tests cover: normal document metadata and byte-for-byte copy into app-private storage; provider-reported unknown size with a stream exactly at the configured byte ceiling; and an oversized provider stream that must fail while leaving neither a temporary `.part` file nor a final `.media` file. This validates a DocumentsProvider implementation and the import boundary on the API 36 emulator. It does not automate the system `ACTION_OPEN_DOCUMENT` chooser, nor does it replace physical-device validation against OEM, removable-storage, and cloud providers. Exact-HEAD CI is pending.


## Chromium browser integration — IMPLEMENTED, exact-HEAD CI pending

The Desktop CI job now runs `tests/desktop_browser_smoke_test.mjs` after the Node unit suite. It launches headless Chromium against the Vite development server, constructs a valid PCM WAV in the browser, and exercises the actual Web Audio decoder plus native IndexedDB implementation. The smoke test creates a project, imports and persists a Blob, replaces the audio and verifies old-asset cleanup, reloads the browser page, then verifies the project and replacement Blob remain readable. No IndexedDB test double is used in this browser smoke test.

This establishes a Chromium runtime smoke only. It does not yet establish Firefox/Safari codec parity, browser storage quota/eviction behavior, or physical Android SAF compatibility. Exact-HEAD CI is pending.


## Exact-HEAD LAB-04 checkpoint — Desktop browser lifecycle — 2026-12-18

Exact branch HEAD `5a771bfbac9903ef367136578eef51424e2d9ac1` (GitHub Actions run [#50343887839](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50343887839)):
- Desktop typecheck, media-store tests, real Chromium IndexedDB/Web Audio smoke, and production build: SUCCESS.
- CircleCI commit status contexts: 6/6 SUCCESS on the same SHA; CircleCI raw logs were not independently inspected.
- Android build/unit/interchange: completed successfully; Room/media API 36 instrumentation: IN_PROGRESS at latest observation, report not yet inspected.
- LAB-04 remains PARTIAL because physical Android SAF/provider/device validation is still open and exact-HEAD Android instrumentation evidence is pending. Firefox/Safari and browser storage quota/eviction checks are NOT_RUN. Phase 1 remains ACTIVE/BLOCKED; later phases remain LOCKED.


## Android SAF DocumentsProvider instrumentation compile failure — 2026-12-18

GitHub Actions run [#474](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50343327992) on commit `3820c80e5c2fcb314d6dc8f8bd256c331aab17e3` completed FAILURE in `:app:compileDebugAndroidTestKotlin` before instrumentation assertions ran. The compiler reported `TestAudioDocumentsProvider.kt:42:35 Unresolved reference 'toTypedArray'`. The unsupported conversion was removed; commit `eb22cb2d69ae372afb5b6ac5b7faeb7d47a8de0c` now copies the nullable projection into an `Array<String>` with an indexed array constructor, matching the other DocumentsProvider query methods. This is a test-source compilation defect, not a product runtime or emulator assertion failure. Exact-HEAD validation of this correction is pending GitHub Actions run #478 and its Android JUnit/report artifact. Do not mark the SAF provider tests VERIFIED until that artifact is inspected.


## Exact-HEAD Android SAF DocumentsProvider instrumentation failure and fixture correction — 2026-12-18

GitHub Actions run [#478](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50343887839) on `5a771bfbac9903ef367136578eef51424e2d9ac1` completed FAILURE. Android build, JVM unit tests, and interchange passed. API 36 instrumentation executed 58 cases: 55 passed and 3 failed, all in `AndroidMediaAssetImporterTest` during test-instance setup because `AppPrivateMediaStore.<init>` threw `IllegalStateException: App-private media directory is unavailable`. The 27 Room, 10 decoder, 7 private-store, 1 process-kill, 5 coordinator, and 5 project-lifecycle cases passed. Android JUnit artifact 17249485068 was downloaded and inspected. The three failures occurred before DocumentsProvider import assertions ran.

Corrective test-only patch: `0ec97ff83c6a9f6d72745b22d80c576c2a5170fa`. Store construction is deferred to `@Before`; each test gets a unique app-private filesDir through a ContextWrapper; cleanup removes the isolated directory. Production media-store code and acceptance assertions were not weakened. Exact-HEAD validation is pending GitHub Actions run [#488](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50345428268) and its JUnit artifact. Do not promote SAF DocumentsProvider coverage until all three tests pass on the exact commit.


## Android SAF importer fixture follow-up — 2026-12-19

Runs #488 and #489 both failed on Android API 36 instrumentation: their inspected JUnit artifacts report 55/58 passing, with three `AndroidMediaAssetImporterTest` setup failures caused by a missing instrumentation `context.cacheDir` (`ENOENT`) before provider-import assertions. JVM tests passed 42/42. Test-only fix `c5ec3f6c551eddcf4e4137cc139b061bf4c33247` creates/verifies the instrumentation cache directory; follow-up `52bab9a5e04483776bc5f6b1c694fc22ad2f4daa` bounds all three provider tests with a 15-second timeout. Exact-commit runs #492 and #493 remain in progress in Android assemble/interchange; instrumentation has not started. Android CircleCI status is pending. Do not promote LAB-04 until exact-HEAD JUnit passes and physical Android SAF device/provider validation is completed. Firefox/Safari codec parity and IndexedDB quota/eviction remain NOT_RUN. Phase 1 remains ACTIVE/BLOCKED; Phases 2–5 LOCKED.


## Android DocumentsProvider fixture root cause and replacement — 2026-12-19

- Exact JUnit evidence from GitHub Actions run #492 (source SHA `c5ec3f6c551eddcf4e4137cc139b061bf4c33247`, artifact `17249512218`) and run #493 (source SHA `52bab9a5e04483776bc5f6b1c694fc22ad2f4daa`, artifact `17250615089`) shows the same result: JVM unit tests 42/42 passed; API 36 instrumentation 55/58 passed; three `AndroidMediaAssetImporterTest` setup failures occurred before importer assertions.
- The actual exception was `IllegalStateException: Unable to create instrumentation cache directory: /data/user/0/com.cinebeat.android.test/cache`. The previous `mkdirs()` check did not establish a writable fixture location; adding a check around the same cache directory in commit `c5ec3f6` did not resolve it. The 15-second test timeouts in `52bab9a` are retained.
- Test-only correction on the active branch: commit `258ed8a2c6242d732d745bf38f9d3712ebb02329` moves provider fixture files to a dedicated private directory created with `Context.getDir(..., MODE_PRIVATE)`; commit `ed90e175753c34fcdc293adc4439fef3fbb134c9` makes the test DocumentsProvider resolve that same directory. The fixture is removed during test cleanup. Production importer/store code and acceptance assertions were not changed.
- Exact-HEAD GitHub Actions run #499 (`50348530848`) is running on `ed90e175753c34fcdc293adc4439fef3fbb134c9`. Desktop, Native DSP, Publishing Contract, and Test Lab Catalog jobs are SUCCESS; Android assemble/interchange is still IN_PROGRESS. CircleCI currently has 4/6 contexts SUCCESS, Android PENDING, and Project Interchange Verify not yet reported. Do not mark the three provider tests VERIFIED until the exact-HEAD JUnit artifact is inspected and both CI systems finish on the same SHA.
- LAB-04 remains PARTIAL; Phase 1 remains ACTIVE/BLOCKED; Phases 2–5 remain LOCKED. Physical Android `ACTION_OPEN_DOCUMENT` picker/provider/device validation and Firefox/Safari codec plus IndexedDB quota/eviction coverage remain open. No merge, release, force-push, or default-branch modification.


## CI follow-up — Android DocumentsProvider fixture validation — 2026-12-19

- GitHub Actions run #499 on source commit `ed90e175753c34fcdc293adc4439fef3fbb134c9` passed Android assemble, JVM unit tests, and Android/Desktop interchange. The API 36 emulator is now executing `:app:connectedDebugAndroidTest`; the job remains IN_PROGRESS and its JUnit artifact is not yet available.
- CircleCI reports 6/6 SUCCESS contexts on the same source SHA, including Android and Project Interchange Verify. CircleCI does not replace the API 36 emulator instrumentation evidence.
- Documentation HEAD `0d0d3fa0e3b93e2d54768224ca2fe83ff1e36109` also has CircleCI 6/6 SUCCESS. GitHub Actions run #500 remains IN_PROGRESS in its Android job before instrumentation.
- The three DocumentsProvider importer tests remain NOT_YET_VERIFIED until run #499's JUnit artifact is downloaded and inspected. Do not promote their acceptance status based on build/interchange or CircleCI status alone.
- Remaining LAB-04 scope includes physical `ACTION_OPEN_DOCUMENT` and OEM/cloud/removable-storage provider/device validation, Firefox/Safari codec parity, and IndexedDB quota/eviction. LAB-04 remains PARTIAL; Phase 1 ACTIVE/BLOCKED; Phases 2–5 LOCKED.


## Android SAF DocumentsProvider permission-boundary correction — 2026-12-19

- Exact source/test checkpoint before patch: `21528d87ab2ef2046b04604d71adc3ae1eb3d3e0`. GitHub Actions run #50350086044 completed FAILURE. Inspected Android JUnit artifact 17252145396 (SHA-256 `d975fad81275f611c59caec0c57f7be50a645f34d2278f21977d80bdd07c9b9a`): 58 instrumentation tests, 55 passed, 3 failed, 0 skipped. All three failures were in `AndroidMediaAssetImporterTest` before importer assertions, at `grantUriPermission`, with `SecurityException: UID 10216 does not have permission to content://com.cinebeat.android.test.audio.documents/...`.
- The preceding target-app-context-only patch moved fixture setup to the target application but also attempted to grant a test-provider URI from the target app UID. The provider is declared in the androidTest manifest and the URI grant must be issued by the instrumentation/provider-owning context. Do not describe this as an importer production defect.
- Test-only correction is now implemented in commits `f68dbd00eb29c4870c1a0502fbf674122373da02`, `49bf3f27e6959a2e5db8e9f96a4c69dac0dd33a6`, and `76b2b8f6ab37610375b56edf9f6cd485cbc35990`: keep the target application context for `ContentResolver` and isolated media storage; use `InstrumentationRegistry` context to own the provider fixture directory and issue/revoke the URI grant to the target package; make the provider resolve fixture files from its own package `filesDir`; use the target app resolver consistently in all three importer tests. The fixture directory is explicitly created and checked with `mkdirs()` rather than relying on `Context.getDir` behavior observed failing on the earlier test package path.
- Production importer, private media store, persistence logic, and acceptance assertions are unchanged. The DocumentsProvider remains declared with `MANAGE_DOCUMENTS` and URI-grant support; no production permission policy was weakened.
- Source patch HEAD: `76b2b8f6ab37610375b56edf9f6cd485cbc35990`. GitHub Actions run #50431299863 was QUEUED at the latest observation; exact-HEAD instrumentation/JUnit is NOT_RUN pending run completion. CircleCI exact-HEAD statuses have not yet been observed. Do not mark the provider tests VERIFIED until the API 36 JUnit artifact is inspected.
- LAB-04 remains PARTIAL; Phase 1 ACTIVE/BLOCKED; Phases 2–5 LOCKED. Physical Android `ACTION_OPEN_DOCUMENT` with OEM/cloud/removable-storage providers and device validation remain external acceptance requirements. Desktop Firefox/Safari codec parity and IndexedDB quota/eviction remain NOT_RUN.


## Desktop IndexedDB quota rollback coverage — 2026-12-19

- Added deterministic quota-failure coverage in `tests/desktop_media_store_test.mjs` (source commit `a382b8642c1fdbbc21561b3d563242173f8bfff1`). The fake IndexedDB can now inject a `QuotaExceededError` on asset insertion and preserves the transaction error for realistic abort propagation.
- The new test asserts the store maps quota exhaustion to `DesktopMediaStoreError.code === "STORAGE_QUOTA"`, leaves the project audio reference and timeline unchanged, and stores no partial asset. This is deterministic unit-test coverage only; it does not prove real browser quota/eviction behavior.
- Browser quota/eviction and cross-browser codec parity (Firefox/Safari) remain NOT_RUN. Chromium browser persistence smoke remains separately evidenced by its earlier exact-commit CI run.
- This test-only change does not alter production media-store code. Exact-HEAD Node/Chromium CI on the updated branch is pending; do not promote the browser quota/eviction criterion based on the fake IndexedDB test.


## Real Chromium IndexedDB quota-boundary integration test — 2026-12-19

- Added a real-browser quota failure scenario to `tests/desktop_browser_smoke_test.mjs` in source commit `6340ad11d4f07f1ea70e5b260ff0ec714809bca3`. The test uses the Chromium DevTools Protocol `Storage.getUsageAndQuota` and `Storage.overrideQuotaForOrigin` to force a one-byte origin quota, attempts a valid audio import, then verifies `STORAGE_QUOTA`, unchanged project audio/timeline, and zero project-scoped asset rows. The quota override is reset in the test cleanup path.
- This is an automated Chromium quota-exhaustion test, not proof of browser eviction policy, physical disk exhaustion, or Firefox/Safari behavior. Those remain NOT_RUN. The deterministic fake-IndexedDB quota test from commit `a382b8642c1fdbbc21561b3d563242173f8bfff1` remains in place as a separate unit-level check.
- Exact-HEAD GitHub Actions run #50431831529 on `6340ad11d4f07f1ea70e5b260ff0ec714809bca3` was QUEUED at the latest observation; this integration test is IMPLEMENTED_NOT_VERIFIED pending the browser job result. No promotion of LAB-04 is permitted until the result is inspected.


## Chromium quota test correction — constrained profile filesystem — 2026-12-19

- Prior browser run #50431831529 on source SHA `6340ad11d4f07f1ea70e5b260ff0ec714809bca3` passed all 61 Desktop Node tests but failed the browser quota scenario. The artifact/log showed `Storage.getUsageAndQuota` reporting an active one-byte DevTools quota override while the IndexedDB import still succeeded, creating the project audio reference and one asset row. This is an observed result; the reason the override did not induce an IndexedDB write failure on that runner is not established. The CDP override-based assertion has been removed rather than weakening the expected behavior.
- Replacement test is implemented in `tests/desktop_browser_smoke_test.mjs`: Chrome's user-data profile is placed on a bounded 64 MiB tmpfs in GitHub Actions or the 64 MiB `/dev/shm` volume in CircleCI. The browser attempts to import a valid 42,000,044-byte stereo PCM WAV (21,000,000 decoded samples, within the 40,000,000 sample policy) and must receive `STORAGE_QUOTA`; the project audio/timeline and project-scoped asset count must remain unchanged. The test requires the bounded profile environment and refuses to silently skip in CI.
- GitHub Actions now creates and cleans up the 64 MiB tmpfs around the browser test. CircleCI Desktop now uses the Node browsers image plus the pinned Browser Tools orb and runs the same browser test against `/dev/shm`. This also closes the prior CircleCI gap where browser smoke was not executed.
- Source/CI commits: `60baff5e5ca3900e7c881a8a3eee3c4670013a40`, `442912176b36b7e54ce717143fffa0e17ed29a2e`, `d221e85ba0b70211d0f74aef3c2a1bc58ffc0cfd`, `07f19473ffe2a56c50e77c5a2ae814bdbc8fd321`. Exact-HEAD validation is pending; the bounded-storage test remains IMPLEMENTED_NOT_VERIFIED. If the browser profile filesystem is not in the required size range, CI must fail with the observed capacity rather than silently skip.
- Real eviction policy, cross-browser Firefox/Safari behavior, and physical Android ACTION_OPEN_DOCUMENT/OEM/cloud/removable-storage validation remain NOT_RUN. LAB-04 and Phase 1 remain PARTIAL/BLOCKED.


## CI reconciliation after bounded Chromium quota test — 2026-12-19

- GitHub Actions run #50432235795 on source SHA `07f19473ffe2a56c50e77c5a2ae814bdbc8fd321`: Desktop job SUCCESS, including Node unit tests, Chromium browser smoke, bounded-profile quota exhaustion, cleanup, and production build. Browser evidence from the job log: Chrome `159.0.8154.58`; quota WAV `42,000,044` bytes; `STORAGE_QUOTA`; project audio reference `null`; timeline tracks `0`; project-scoped asset rows `0`. This verifies quota failure mapping and atomic rollback on the GitHub Actions runner.
- The CircleCI attempt to add the same browser smoke to the Docker Desktop job (Node browsers image + Browser Tools orb + `/dev/shm`) produced a FAILURE context on source SHA `07f19473ffe2a56c50e77c5a2ae814bdbc8fd321`. The available GitHub status connector exposes only the failure state and job URL; CircleCI job logs are not accessible through the connected tools, so the failure cause is UNKNOWN and must not be guessed.
- To restore the last known passing CircleCI scope without weakening the product test, the CircleCI-only browser additions were reverted in commit `4dc223a0d7e8f3de85ded635b5477dc15f4588e4`: the original `cimg/node:22.12.0` desktop unit/build pipeline is restored. GitHub Actions remains responsible for the real Chromium quota integration. CircleCI exact-HEAD status on `4dc223a0d7e8f3de85ded635b5477dc15f4588e4` is pending.
- The real browser quota test is VERIFIED only on GitHub Actions source SHA `07f19473ffe2a56c50e77c5a2ae814bdbc8fd321`. The latest branch HEAD is now `4dc223a0d7e8f3de85ded635b5477dc15f4588e4`; exact-HEAD GitHub Actions and CircleCI must still be checked before the Phase 1 gate can use this evidence.
- CircleCI does not currently run the browser quota integration test. Do not claim browser parity between pipelines. Firefox/Safari and browser eviction policy remain NOT_RUN. Physical Android ACTION_OPEN_DOCUMENT/OEM/cloud/removable-storage validation remains NOT_RUN.


## Android DocumentsProvider fixture moved to pipe streaming — 2026-12-19

- Android instrumentation run #50431299863 on source SHA `76b2b8f6ab37610375b56edf9f6cd485cbc35990` completed FAILURE. Inspected artifact `android-unit-test-reports` (artifact ID 17286546313): the two provider tests failed in `@Before` because the test APK could not create `/data/user/0/com.cinebeat.android.test/files/cinebeat-documents-provider-fixtures`. The earlier `getDir` and explicit `filesDir/mkdirs` approaches are both rejected; this is test fixture storage, not production importer behavior.
- Replaced filesystem-backed provider fixtures with deterministic in-memory payload generation streamed through `ParcelFileDescriptor.createPipe()`. Document IDs select payload size, byte pattern, display name, and whether `COLUMN_SIZE` is reported. The provider writer runs on a daemon thread and tolerates early reader close when the importer enforces its byte limit.
- Test class no longer creates or cleans a provider fixture directory. It still uses the instrumentation context to grant/revoke the URI to the target app, the target app ContentResolver for import, and the app-private isolated media store for copied files. Production importer and storage code are unchanged.
- The unknown-size overflow case now explicitly returns no `COLUMN_SIZE` and sends a payload larger than `maximumBytes`, so the test exercises streaming enforcement rather than preflight size rejection. The known-size fixture and exact-byte successful imports remain covered.
- Source commits: `887c1515da03975e5e0f97dcd97bec60946b5dbd`, `561e43199fbea9f770275f349520eafc86dd14ad`, `9bb3e5fb334c3d9de7e86a78e0d0ebf32c64dead`, `394106bb4a7264cd98472c45808a23115bf28fd1`. Exact-HEAD GitHub Actions run #50432851587 was QUEUED at latest observation; CircleCI contexts were PENDING. The pipe-based provider tests remain IMPLEMENTED_NOT_VERIFIED until API 36 JUnit is inspected.
- LAB-04 remains PARTIAL; Phase 1 ACTIVE/BLOCKED; Phases 2–5 LOCKED. Physical Android ACTION_OPEN_DOCUMENT/OEM/cloud/removable-storage validation remains NOT_RUN.


## Android DocumentsProvider URI-grant ownership correction — 2026-12-19

- API 36 instrumentation run #50432851587 on source SHA `394106bb4a7264cd98472c45808a23115bf28fd1` compiled and executed the pipe-backed provider tests, but all three importer tests failed at `Context.grantUriPermission` with `SecurityException`: instrumentation UID `10216` was not authorized to grant the provider URI. JUnit artifact `android-unit-test-reports` ID `17286124845` records the failure at `AndroidMediaAssetImporterTest.grantReadPermission`; this is a URI-grant ownership issue, not a pipe read or importer-copy failure.
- The test provider is now registered only in the Debug app variant (`android/app/src/debug/AndroidManifest.xml`) and implemented in `src/debug/java`; it is absent from the Release variant. The test APK requests grant/revoke through the exported debug provider's narrow `ContentProvider.call` interface. The provider executes `grantUriPermission`/revoke in its owning process, grants only to the expected instrumentation package, and validates the URI authority. The provider is test-only and does not change production importer behavior.
- The instrumentation test now verifies the instrumentation package identity, asks the provider owner to grant the URI to that package, imports through the target app ContentResolver, and revokes through the same owner endpoint during cleanup. The pipe-streamed deterministic payloads remain; the unknown-size overflow case still omits `COLUMN_SIZE` and must fail at the streaming byte limit.
- Source commits for this correction: `b08067f62abc89b15f98f99b11d8ec851f4ed8ca`, `25a5dc206aa5b4d98690e876cd85c9942c3aaedf`, `f5a75648a6c2ee553a15b4fc8e481993a1ab8193`, `504eba0d86180c8b9a47570045e1dea28c9ad39f`, `714b54732e8037790deb6b6927de6a39ca55f476`, `6caefb22507aac3429b061d836ee9c0f79be4172`, `d193b8eabac3563ad96448b1e519ba97cbdfb4ac`, `0232ccc06751227b868ec424af1b30d3ce647afd`, `aadad7c9d81fcb7719ad8c1774779d59ce35b070`, `291913c9d6ca2e41bd3174f7001691c8e547a22d`, `da510b6ae55e471ecd7192b68f07ea80edea7933`, `8a1f5b30497136635c76b55cdb6a53e24e088a05`, `a437bbd5c29d19dbd3a745550da2b639dd26d406`.
- Exact-HEAD GitHub Actions run #50433910949 was QUEUED at latest observation; CircleCI contexts were pending. The owner-issued URI-grant tests remain IMPLEMENTED_NOT_VERIFIED until API 36 JUnit is inspected. LAB-04 remains PARTIAL and Phase 1 BLOCKED.
- This provider fixture does not exercise the Android system picker. Physical ACTION_OPEN_DOCUMENT and OEM/cloud/removable-storage provider validation remain NOT_RUN.


## Debug provider access hardening — signature permission — 2026-12-19

- The Debug-only DocumentsProvider now declares app-specific signature permission `com.cinebeat.android.permission.TEST_DOCUMENTS_PROVIDER`; the instrumentation APK requests that permission in `android/app/src/androidTest/AndroidManifest.xml`. The provider is therefore not anonymously callable by arbitrary apps in Debug builds. Release variant remains unaffected because the provider class/registration live only under `src/debug`.
- The provider's restricted `ContentProvider.call` interface grants/revokes URI read access from the provider owner process to the expected instrumentation package only. The importer still opens the URI through ContentResolver, and the provider streams deterministic payloads through a pipe. This is a test fixture, not production SAF picker implementation.
- Signature permission wiring was added in source commits `151f3b83ed409b6d73c566a5fbbd7a42401af73b` and `3421a706ae9cb9f9ecd9a1d4101c62b2929be508`. Exact-HEAD API 36 instrumentation and signature-permission installation are pending; do not mark provider tests VERIFIED until the JUnit artifact is inspected.


## URI grant test caller identity alignment — 2026-12-19

- The provider-owner grant endpoint issues the read grant to the instrumentation package. The importer test now uses `InstrumentationRegistry.getInstrumentation().context.contentResolver` for both the provider call and the importer, so the Binder caller identity matches the package receiving the URI grant. The private media store remains rooted in the target app's isolated files directory; production importer code remains unchanged.
- Candidate source commit: `e01c9d0d6c6a05e882882245a4ea8c3dae38120c`. Exact-HEAD GitHub Actions/CircleCI validation and API 36 JUnit are pending. The test provider is Debug-only and signature-permission protected.


## CINEBEAT — instrumentation URI caller consistency correction — 2026-12-19

- Source patch commit: `20f3994d4e38302e3bc1bade187d8a43cb3d7519` on `work/cinebeat-foundation`.
- Forensic inspection of the current Android test source found a remaining inconsistency after the provider-owner URI-grant patch: `copiesAudioFromDocumentsProviderIntoPrivateStorage` used the instrumentation ContentResolver, but the unknown-size success and over-limit cleanup tests still used the target-app ContentResolver. The provider explicitly grants URI read permission to `com.cinebeat.android.test` (the instrumentation package), so those two calls did not use the UID/package receiving the grant.
- Corrected both remaining importer invocations to use `instrumentationContext.contentResolver`. The isolated media store remains rooted in the target app's private files directory; only the ContentResolver caller was aligned. Provider grant/revoke still executes in the Debug provider's owner process through its signature-protected call endpoint. No production importer/storage code or acceptance assertion was changed.
- This is a source-level diagnosis/correction, not a test result. The preceding exact-HEAD workflow #50434840566 was still running against ancestor SHA `d9b8e7ba39abe6c20a3b901950f933315f5aed5e` when inspected; its validator had passed, but Android instrumentation had not yet completed. New patch SHA `20f3994d4e38302e3bc1bade187d8a43cb3d7519` requires its own GitHub Actions, CircleCI, and API 36 JUnit verification.
- LAB-04 remains PARTIAL; Phase 1 remains ACTIVE/BLOCKED; Phases 2–5 remain LOCKED. Physical `ACTION_OPEN_DOCUMENT`/OEM/cloud/removable-storage validation, browser eviction policy, Firefox/Safari codec parity, and other declared adversarial/resource-boundary gaps remain NOT_RUN or open as previously recorded.


## Android instrumentation false-green guard and logcat capture — 2026-12-19

- JUnit artifact `android-unit-test-reports` ID `17287697826` from GitHub Actions run #50434053343 on source SHA `c14b54421a461bf37bf96b52d4496376fadc281d` contains only one test case: `testRunFailed`, with `Instrumentation run failed due to Process crashed.` The Gradle step nevertheless returned exit code 0 and the job was marked SUCCESS. This is a verified CI false-green condition; no instrumentation testcases actually ran in that artifact.
- The same process-crash report recurred in run #50434446938 on source SHA `d87c3b31427aed6c0b60a900e126a71799377d6a`. The current JUnit report contains no fatal stack/logcat details, so the crash root cause remains UNKNOWN.
- Added `scripts/ci/verify_android_instrumentation_results.py`: it requires at least 58 testcases, all seven expected instrumentation test classes, zero failures/errors/skips, and valid JUnit XML. It explicitly rejects the one-test `testRunFailed` report even when Gradle exits 0. Added Python unit tests in `tests/android_instrumentation_report_test.py` for complete, crashed, failed, skipped, and missing-report cases.
- Updated GitHub Actions emulator script to capture `adb logcat -d -v threadtime` into the Android test artifact before emulator teardown, and added an `if: always()` JUnit verification step before artifact upload. This makes missing/crashed/incomplete instrumentation a hard CI failure and preserves logs for diagnosis.
- CI/test commits: `c3dd49ed40e9a77452181f2cd9f3aa68ddccd0fc`, `c2ca1b09e315c85df3048559925a1b4c03185e87`, `9109ed5e9818a17e111463507a587cc49149269a`. Exact-HEAD GHA/CircleCI validation is pending. LAB-04 remains PARTIAL; Phase 1 BLOCKED.


## Instrumentation report validator unit tests — 2026-12-19

- Added `tests/android_instrumentation_report_test.py` to verify the JUnit gate accepts a complete 58-test/seven-class suite and rejects process-crash, failure, skip, and missing-report cases. The test file is discovered by the repository's existing `*_test.py` Python test pattern.
- Exact CI candidate now includes the validator, its unit tests, logcat capture, and always-run JUnit gate at commit `9a6116abf78c1bbe82f7862d082230d6793fa4aa`. GitHub Actions run #50435493839 was QUEUED at the last observation; exact-HEAD CircleCI contexts were pending.
- The current emulator crash remains UNKNOWN pending logcat from the next instrumentation run. LAB-04 PARTIAL; Phase 1 BLOCKED.


## Android instrumentation report gate test coverage and Python suite recovery — 2026-12-19

- The earlier Publishing Contract test failure was reproduced from GitHub Actions run #50435493839: the test fixture called `results_dir.mkdir()` even though `TemporaryDirectory` had already created it. The actual fix was committed in `7c746c781467ac5153286d6088371292b6cdd031`; current repository test no longer makes the redundant call.
- CircleCI Publishing Contract is SUCCESS on current candidate branch HEAD `4609a1ade877290d66760dfcdcb37633766fa5e7`; Test Lab Catalog and Desktop are also SUCCESS, Native Audio/Android still pending. The prior GHA log showed the remaining publishing-contract tests passed, with only the fixture setup error.
- Expanded `tests/android_instrumentation_report_test.py` to nine cases: complete suite, process crash, JUnit failure, JUnit error, skipped test, incomplete required class, malformed XML, nonzero Gradle exit code, and missing report. Local Python validation of the advisory and instrumentation report tests: 23 tests PASS; exact-HEAD CircleCI Publishing Contract is the authoritative full-suite CI evidence.
- Exact-HEAD GitHub Actions run #50436211342 was QUEUED at latest observation. Android instrumentation false-green guard remains NOT_VERIFIED until this run captures logcat and the JUnit report passes the strict validator. LAB-04 PARTIAL; Phase 1 BLOCKED.


## JUnit false-green fixture replay — validator behavior confirmed — 2026-12-19

- Replayed the previously uploaded Android JUnit artifact `17287697826` from run #50434053343 through the repository's `verify_android_instrumentation_results.py` validator in the working container. The validator exited `1` as intended and reported: only 1 instrumentation testcase versus minimum 58; all seven required test classes missing; and `testRunFailed` with `Instrumentation run failed due to Process crashed`.
- This confirms the strict validator rejects the exact false-green artifact that earlier CI marked SUCCESS. It does not identify the emulator crash root cause. The current API 36 rerun must still capture logcat and pass the full suite before LAB-04 can advance.
- Exact-HEAD GitHub Actions #50436283295 was still running at latest observation; CircleCI on current documentation HEAD had Test Lab Catalog, Publishing Contract, Desktop, Native Audio SUCCESS and Android PENDING.


## Emulator script shell-scope correction — 2026-12-19

- GitHub Actions run #50436283295 on SHA `c272087f42475cab34dc3fed37068d06d66232fe` booted API 36 successfully, then failed before instrumentation because the `android-emulator-runner` action executed each line of the multiline `script` input in a separate `sh -c`. The standalone `cd android` therefore did not persist; `./gradlew` ran from repository root and failed with `/usr/bin/sh: 1: ./gradlew: not found`. The JUnit validator correctly failed because no connected-test result directory existed.
- Corrected the runner script in `.github/workflows/ci.yml` to execute the complete sequence in one persistent `bash -euo pipefail -c` shell: change to `android`, run `:app:connectedDebugAndroidTest`, capture the Gradle exit code, save emulator logcat, and return the original Gradle status. The independent JUnit validator remains an always-run hard gate.
- This failure was a CI shell-scope defect, not an Android app crash. The prior synthetic `testRunFailed` artifact remains separate historical evidence; the actual API 36 test run has still not completed on the corrected script.
- Workflow fix commit: `e063258b39dcc129ea5424cf2acfeab355acc1d3`. Exact-HEAD rerun pending. LAB-04 PARTIAL; Phase 1 BLOCKED.


## LAB-04 Android DocumentsProvider permission root cause and correction — 2026-12-19

- Exact-HEAD GitHub Actions run [#50437010930](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50437010930) on `a3c394767174a27061a06de8494435faa7dd89ef` booted API 36 and launched connected instrumentation, but the app process crashed while Android installed the debug test DocumentsProvider. The captured artifact `17289315505` contains `emulator-logcat.txt`; the fatal exception is `SecurityException: Provider must be protected by MANAGE_DOCUMENTS` from `DocumentsProvider.attachInfo`. No actual instrumentation testcases executed; the strict JUnit validator correctly failed.
- Root cause: `TestAudioDocumentsProvider` was declared with the custom CINEBEAT signature permission instead of the Android-required `android.permission.MANAGE_DOCUMENTS` provider permission.
- Source patch `76ddedfdda02c0351ea14e504abb9134050dc32f` assigns `MANAGE_DOCUMENTS` to the DocumentsProvider and moves URI grant/revoke operations into a separate debug-only `TestAudioDocumentsGrantProvider` protected by the existing custom signature permission. Instrumentation tests now call the control provider's separate authority; the actual document URI continues to target the DocumentsProvider.
- Follow-up source commit `55167278ec129a68a8e982a92634d2d0ccb50c41` makes the grant endpoint's nullable Bundle handling explicit.
- Exact-HEAD GitHub Actions run [#50444740456](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50444740456) was QUEUED at this documentation checkpoint. The patch is IMPLEMENTED_NOT_VERIFIED; inspect the exact-SHA JUnit artifact and logcat before changing LAB-04 status. Physical `ACTION_OPEN_DOCUMENT` and OEM/cloud/removable-storage device validation remain NOT_RUN. Phase 1 remains ACTIVE/BLOCKED; Phases 2–5 remain LOCKED.


## Exact-HEAD verification — 37ef81a45e1e289913b8081f72f7977b47c4b9ce — 2026-12-19

- Exact-HEAD verification — 37ef81a45e1e289913b8081f72f7977b47c4b9ce (2026-12-19): GitHub Actions run #50450487794 completed SUCCESS (5/5 jobs). Android debug build and JVM tests passed; inspected artifact 17294651393 confirms JVM 42/42 across six suites and API 36 connected instrumentation 58/58 across seven suites, zero failures/errors/skips, instrumentation exit code 0, and strict JUnit verifier SUCCESS. AndroidMediaAssetImporterTest passed all 3 DocumentsProvider ContentResolver cases; AppPrivateMediaStoreTest passed actual bounded-filesystem ENOSPC cleanup; MediaProcessKillRecoveryTest passed actual worker-process-kill recovery; AndroidAudioDecoderValidatorTest passed 10 cases. Emulator logcat contains zero CINEBEAT FATAL EXCEPTION or CINEBEAT ANR markers. Desktop job passed 65/65 Node tests, TypeScript and Vite production build, Chromium 159.0.8154.58 IndexedDB/Blob import, replacement cleanup and reload restoration (8,864 bytes, 100 ms); real 64 MiB profile quota test returned STORAGE_QUOTA for a 42,000,044-byte WAV and preserved null project audio, zero timeline tracks, and zero project-scoped assets. Native DSP CTest 1/1 passed; Publishing Contract Python tests 44/44 passed; Test Lab Catalog passed; Android/Desktop interchange passed. Android SBOM CycloneDX 1.6 has 272 components/273 dependency records; Desktop SBOM CycloneDX 1.5 has 27 components/28 dependency records; no missing component versions. CircleCI exact-SHA contexts are 6/6 SUCCESS. This evidence does NOT close physical Android system ACTION_OPEN_DOCUMENT and OEM/cloud/removable-storage provider/device matrix, browser eviction policy, or Firefox/Safari codec/runtime parity. LAB-04 remains PARTIAL; Phase 1 ACTIVE/BLOCKED; Phases 2–5 LOCKED. Local Gradle NOT_RUN.
- The latest desktop persistence activation correction is verified on this exact SHA: `navigator.storage.persist()` is invoked synchronously from the initiating project-create/audio-import action. Chromium returned `denied` in headless CI, and the app correctly kept local import/reload functional while displaying the eviction warning. This is a denied-path verification, not proof of a persistent grant.
- Do not promote LAB-04 based solely on CI: real physical Android system-picker/provider coverage and the browser runtime/eviction matrix remain mandatory.


## Exact-HEAD verification — 81aab7ae088d25ad4f8d7e20dcc8ecbd225b23cc — 2026-12-19

- Working branch HEAD: `81aab7ae088d25ad4f8d7e20dcc8ecbd225b23cc` (`work/cinebeat-foundation`). This supersedes earlier statements that the same source checkpoint was still running.
- GitHub Actions run [#50452585136](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50452585136) completed SUCCESS 5/5 jobs on this exact SHA: Publishing Contract, Native DSP, Android debug build/unit/instrumentation, Test Lab Catalog, and Desktop typecheck/production build.
- CircleCI commit statuses are 6/6 SUCCESS on the same SHA: publishing-contract, desktop, native-audio, test-lab-catalog, android, and project-interchange-verify.
- Inspected the Desktop job log (job 155673876040): Node test suite 66/66 passed, including the regression proving `StorageManager.persist()` is invoked synchronously in the initiating call stack before awaiting and memoized thereafter. TypeScript and Vite production build passed.
- Chromium 159.0.8154.58 smoke passed IndexedDB/Blob import, replacement cleanup, reload restoration (8,864 bytes; 100 ms), and bounded-profile quota rollback. The 42,000,044-byte WAV returned `STORAGE_QUOTA`; project audio remained null, timeline track count 0, and asset count 0. Browser persistence request returned `denied`; normal local storage remained functional. This is denied-path evidence, not proof of a persistence grant or browser-managed eviction behavior.
- Android job and Native DSP job completed SUCCESS. Android JUnit report details are recorded only where separately inspected; this checkpoint does not add new test counts beyond the verified artifact evidence.
- LAB-04 remains PARTIAL; Phase 1 ACTIVE/BLOCKED; Phases 2–5 LOCKED. Remaining external acceptance: physical Android system `ACTION_OPEN_DOCUMENT` and OEM/cloud/removable-storage provider/device matrix; browser-managed eviction behavior; Firefox/Safari codec/runtime parity. No merge, release, force-push, or default-branch change.


## Test-artifact inspection addendum — source SHA 81aab7ae088d25ad4f8d7e20dcc8ecbd225b23cc — 2026-12-19

- Downloaded and inspected Android artifact [17295746499](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50452585136/artifacts/17295746499): JVM unit tests 42/42 across six suites; API 36 connected instrumentation 58/58 across seven required suites; zero failures, errors, or skipped tests. Strict JUnit verifier logged `ANDROID INSTRUMENTATION VERIFIED`; instrumentation task and job succeeded. Captured emulator logcat contains zero CINEBEAT FATAL EXCEPTION and zero CINEBEAT ANR markers.
- Publishing Contract job log: Python unittest discovery ran 44 tests; all passed.
- Native DSP job log: CTest 1/1 passed (100%).
- Test Lab Catalog job log: manifest validator reported 12 labs validated (5 partial, 7 scaffolded); immutable action pins and advisory-exception registry validators passed.
- Desktop job log: Node test suite 66/66 passed; TypeScript/Vite production build passed; Chromium import/reload/replacement and quota rollback smoke passed.
- These are results for source/test SHA `81aab7ae088d25ad4f8d7e20dcc8ecbd225b23cc`, not the later documentation-only HEAD. The manifest validator's reported lab counts describe the manifest at that source/test SHA; the later manifest evidence addendum preserves LAB-04 as PARTIAL.


## Exact-HEAD CI and artifact verification — 2026-12-19 — 8c525f4ec11d576ef04d2d157f27bc295b04ab0d

- GitHub Actions [run #50471508174](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50471508174) completed SUCCESS 5/5 jobs on exact source SHA `8c525f4ec11d576ef04d2d157f27bc295b04ab0d`.
- CircleCI commit statuses completed SUCCESS 6/6 on the same exact SHA: publishing-contract, test-lab-catalog, desktop, native-audio, android, and project-interchange-verify.
- Android build/interchange step succeeded; API 36 emulator instrumentation succeeded; strict verifier logged `ANDROID INSTRUMENTATION VERIFIED` and `tests=58`. Downloaded JUnit artifact [17303173756](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50471508174/artifacts/17303173756) was inspected: JVM unit tests 42/42 across six suites; instrumentation 58/58 across seven suites; zero failures, errors, or skips. Instrumentation suite counts: Room repository 27, decoder 10, DocumentsProvider importer 3, app-private store 7, process-kill recovery 1, import coordinator 5, project lifecycle 5.
- Instrumentation covers actual worker-process-kill recovery, real filesystem ENOSPC cleanup, full-track decode of declared audio fixtures, malformed/truncated media corpus, provider ContentResolver imports including unknown-size bounded streams, and Room persistence/migration/recovery. This is API 36 emulator evidence; it is not physical system picker/OEM/cloud/removable-storage validation.
- Captured emulator logcat has no CINEBEAT fatal exception or ANR marker. One ANR line belongs to `com.google.android.gms.persistent`, not CINEBEAT.
- Desktop CI passed npm audit, Node suite 66/66, TypeScript/Vite production build, Chromium IndexedDB import/reload/replacement and constrained-profile quota rollback smoke. Native DSP CTest 1/1; Publishing Contract 44/44; Test Lab Catalog and project interchange validators passed.
- APK artifact [17302909399](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50471508174/artifacts/17302909399), Android SBOM [17302574059](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50471508174/artifacts/17302574059), and Desktop SBOM [17302659495](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50471508174/artifacts/17302659495) were uploaded. APK SHA-256 (artifact ZIP digest): `311402ef8c72d4f476c2e5c8dc1356769b4c747d6c5aff75c1bcddc739d8cc9c`.
- LAB-04 remains PARTIAL: physical Android `ACTION_OPEN_DOCUMENT`/provider matrix; browser-managed eviction; Firefox/Safari codec/runtime parity remain unverified. Phase 1 remains ACTIVE/BLOCKED; Phases 2–5 LOCKED.
- Non-blocking warnings observed: Android test references deprecated `MediaCodec.INFO_OUTPUT_BUFFERS_CHANGED`; GitHub Actions reports upstream Node 20 deprecation for pinned actions. Track as maintenance follow-up; no test failure.

## Exact-HEAD verification — a940f0c826e826503013e7d705b098c35081cb2d — 2026-12-19

- GitHub Actions run [#50475734650](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50475734650) completed SUCCESS (5/5 jobs); CircleCI reported 6/6 SUCCESS contexts on the same exact SHA.
- Downloaded and inspected Android JUnit artifact [17305117120](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50475734650/artifacts/17305117120): JVM 42/42 across six suites and API 36 instrumentation 58/58 across seven suites; zero failures, errors, or skipped tests. Suite counts: Room 27, decoder 10, DocumentsProvider importer 3, app-private store 7, process-kill recovery 1, import coordinator 5, project lifecycle 5. Strict instrumentation verifier passed.
- The exact-HEAD Android evidence includes actual worker-process-kill recovery, bounded-filesystem ENOSPC cleanup, full-track decoding of six declared audio formats (AAC, FLAC, M4A, MP3, Ogg, WAV), 66 deterministic cross-format mutations, and 12 truncated/zeroed fixture variants. Emulator logcat contains zero FATAL EXCEPTION and zero Fatal signal matches; its single ANR marker belongs to com.google.android.gms.persistent, not CINEBEAT.
- Desktop CI passed 66/66 Node tests, TypeScript and Vite production build, and Chromium 159.0.8154.58 IndexedDB/Blob import, replacement cleanup, and reload restoration. The 42,000,044-byte WAV quota scenario returned STORAGE_QUOTA while preserving null project audio, zero timeline tracks, and zero project-scoped assets. Chromium's persistence request returned denied; normal local operation remained functional. This is not proof of browser-managed eviction behavior.
- Publishing Contract passed 44/44 tests; Native DSP CTest passed 1/1; Test Lab Catalog validated 12 labs, immutable action pins, and advisory-exception records. Artifacts: [Android Debug APK 17305400519](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50475734650/artifacts/17305400519), [Android SBOM 17304936840](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50475734650/artifacts/17304936840), and [Desktop SBOM 17304479938](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50475734650/artifacts/17304479938).
- Remaining mandatory external LAB-04 evidence: physical Android system ACTION_OPEN_DOCUMENT and OEM/cloud/removable-storage provider matrix; Firefox/Safari codec/runtime parity; and browser-managed eviction behavior. These remain NOT_RUN. Emulator DocumentsProvider tests and Chromium quota rollback do not substitute for those external scenarios. LAB-04 remains PARTIAL; Phase 1 ACTIVE/BLOCKED; Phases 2–5 LOCKED.


## Exact-HEAD verification — 2026-12-19 — 9386e2a3872040f4f7ee82370e232979e5c50248

- GitHub Actions run [#50476914938](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50476914938) completed SUCCESS, 5/5 jobs, on this exact HEAD. CircleCI commit statuses report 6/6 SUCCESS on the same SHA: publishing-contract, test-lab-catalog, native-audio, desktop, android, and project-interchange-verify.
- Downloaded and inspected Android JUnit artifact [17305428597](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50476914938/artifacts/17305428597): JVM unit tests 42/42 across six suites; API 36 connected instrumentation 58/58 across seven suites; zero failures, errors, or skipped tests. Instrumentation suite counts: Room repository 27, Android decoder 10, DocumentsProvider importer 3, app-private media store 7, worker-process-kill recovery 1, import coordinator 5, project lifecycle 5.
- Captured emulator logcat scan: zero FATAL EXCEPTION and zero Fatal signal matches. Three ANR markers are for com.google.android.gms.persistent, com.google.android.gms, and com.google.android.dialer; none identify CINEBEAT. This is bounded emulator log evidence only.
- Desktop CI completed the Node suite (66/66), TypeScript/Vite production build, Chromium IndexedDB/Blob import, replacement cleanup and reload restoration, and bounded-profile quota rollback. The 42,000,044-byte WAV quota scenario returned STORAGE_QUOTA without mutating project audio, timeline tracks, or project asset rows. Chromium persistence request was denied while local operations remained functional; this does not prove browser-managed eviction behavior.
- Publishing Contract 44/44; Native DSP CTest 1/1; Test Lab Catalog, immutable action-pin, advisory-exception, and Android/Desktop interchange validations passed.
- Exact-HEAD Android Debug APK artifact [17305931091](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50476914938/artifacts/17305931091) was downloaded and inspected. ZIP digest: sha256:8a6269a86c1267096fb86f8d0c419b2278e6a9a173b52fa43cc27a6f148da120. Extracted app-debug.apk: 13,570,319 bytes; SHA-256 cb18a8512686a5c49b35f5dfbb7ab0046c99c24e0951f350b4c1d23bcf5bffb4; APK ZIP integrity check passed. APK creation/integrity does not substitute for physical installation or runtime acceptance.
- Remaining external LAB-04 scenarios remain NOT_RUN: physical Android system ACTION_OPEN_DOCUMENT and OEM/cloud/removable-storage provider/device matrix; Firefox/Safari codec/runtime parity; and browser-managed eviction behavior. LAB-04 remains PARTIAL; Phase 1 ACTIVE/BLOCKED; Phases 2–5 LOCKED. No Phase 2 work, merge, release, force-push, or default-branch change.


## Exact-HEAD verification — 2026-12-19 — `da6f8497895e56a9ae216c6bfa8ad0f83d598491`

- GitHub Actions [run #50482280977](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50482280977) completed SUCCESS, 5/5 jobs. CircleCI exact-SHA statuses are 6/6 SUCCESS: publishing-contract, test-lab-catalog, native-audio, desktop, android, and project-interchange-verify.
- Inspected Android JUnit artifact [17308195274](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50482280977/artifacts/17308195274): JVM 42/42 across six suites and API 36 connected instrumentation 58/58 across seven suites; 100 total tests, zero failures/errors/skips. Strict JUnit verification and report upload passed.
- Instrumentation suite counts: Room repository 27; Android decoder 10; DocumentsProvider importer 3; app-private media store 7; worker-process-kill recovery 1; import coordinator 5; project lifecycle 5.
- Emulator logcat: zero FATAL EXCEPTION and zero Fatal signal. One ANR marker is for com.google.android.gms.persistent, not CINEBEAT. Emulator evidence does not replace physical-device acceptance.
- Desktop CI passed 66/66 Node tests, TypeScript checks, Vite production build, Chromium IndexedDB/Blob import, replacement cleanup/reload restoration, and bounded-profile quota rollback. The 42,000,044-byte WAV returned STORAGE_QUOTA without mutating project audio, timeline tracks, or project-scoped asset rows. Chromium persistent-storage request was denied; this does not prove browser-managed eviction behavior.
- Publishing Contract 44/44; Native DSP CTest 1/1; Test Lab Catalog and Android/Desktop interchange validations passed.
- Android Debug APK artifact [17307084428](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50482280977/artifacts/17307084428): ZIP SHA-256 `280b7218d9107f4ef5c1ed79798901f0030ad447fc18bc4e2c23639cf844b6ab`; extracted app-debug.apk size 13,570,319 bytes; APK SHA-256 `0c4d79d8801d0d694244af12305dabedcec89e3d1808334331636a55a97de4ff`; ZIP integrity check passed. Android SBOM [17307731928](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50482280977/artifacts/17307731928) and Desktop SBOM [17307572147](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50482280977/artifacts/17307572147) were uploaded.
- Automated exact-HEAD CI gate is now VERIFIED. External LAB-04 acceptance remains open: physical Android system ACTION_OPEN_DOCUMENT across OEM/cloud/removable-storage providers; Firefox/Safari codec/runtime parity; browser-managed eviction behavior. These remain NOT_RUN. LAB-04 PARTIAL; Phase 1 ACTIVE/BLOCKED; Phases 2–5 LOCKED. Do not start Phase 2.


## Exact-HEAD evidence reconciliation — 2026-12-19 — `f86cddbb9d31083350bbbf6c3499d52cb3e40c1c`

- Active branch: `work/cinebeat-foundation`; exact branch HEAD at verification: `f86cddbb9d31083350bbbf6c3499d52cb3e40c1c`.
- GitHub Actions [run #50483101089](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50483101089) completed SUCCESS, 5/5 jobs on this exact SHA. Android build/interchange, API 36 instrumentation, strict JUnit verifier and report upload all succeeded.
- CircleCI commit statuses on the same exact SHA: 6/6 SUCCESS (test-lab-catalog, publishing-contract, desktop, native-audio, android, project-interchange-verify). Status records were inspected; CircleCI job logs/artifacts were not independently inspected.
- Android JUnit artifact [17308340611](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50483101089/artifacts/17308340611) downloaded and inspected. JVM unit tests: 42/42 across six suites; API 36 instrumentation: 58/58 across seven suites; zero failures, errors, or skipped tests. Instrumentation exit code was 0. Captured emulator logcat contained zero CINEBEAT FATAL EXCEPTION, Fatal signal, or ANR markers.
- Desktop job passed 66/66 Node tests, TypeScript checks, Vite production build, Chromium IndexedDB/Blob import, replacement cleanup, reload restoration, and constrained-filesystem quota rollback. The 42,000,044-byte WAV returned `STORAGE_QUOTA` without mutating project audio, timeline tracks, or project-scoped asset rows. Chromium persistence request returned denied; this is not proof of browser-managed eviction behavior.
- Publishing Contract: 44/44 tests. Native DSP: CTest 1/1. Test Lab Catalog and Android/Desktop interchange validation passed.
- Android Debug APK artifact [17307378657](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50483101089/artifacts/17307378657) downloaded and inspected. ZIP SHA-256: `0f8987efd6c8ebf9dabdc9ccd44f4d34d1d0de62116a17588c838c0f97b9d3a2`; extracted APK size: 13,570,319 bytes; APK SHA-256: `556ba6e7160f1928f91dfd09484f7ef769bf64be55a3a016537805bc1e2c89b2`; archive integrity passed. Artifact integrity is not physical installation/runtime acceptance.
- LAB-01, LAB-02, LAB-03, and LAB-06 Phase 1 acceptance remain VERIFIED. LAB-04 remains PARTIAL. External scenarios remain NOT_RUN: physical Android system `ACTION_OPEN_DOCUMENT` with OEM/cloud/removable-storage providers; Firefox/Safari codec/runtime parity; and browser-managed eviction behavior.
- Phase 1 remains ACTIVE/BLOCKED. Phases 2–5 remain LOCKED. No source code changed; no merge, release, force-push, or default-branch change was performed.
