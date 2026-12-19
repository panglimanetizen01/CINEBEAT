# LAB-04 Manual Acceptance Protocol — Physical Android and Browser Matrix

This protocol supplements automated CI. It does not mark any external acceptance gate as passed. Record one evidence row per device/browser/provider combination and retain screenshots, logs, and test artifacts without exposing private media content.

## 1. Physical Android system picker

### Preconditions

- Install the exact debug APK from the GitHub Actions artifact for the tested source SHA. The artifact is a ZIP; extract `app-debug.apk`.
- Record the APK SHA-256, source SHA, device manufacturer/model, Android version/API, security patch level, and available storage.
- Use non-sensitive test audio fixtures with known duration, sample rate, channel count, and byte size. Keep a copy of each fixture outside the device.
- Ensure the selected source is genuinely external to the app-private media directory.

### Required provider matrix

| Case | Source | Action | Required evidence |
|---|---|---|---|
| A1 | Android system DocumentsUI / local device storage | Launch the app's import action, invoke system `ACTION_OPEN_DOCUMENT`, select a supported audio file | Picker opens; import succeeds; displayed metadata matches fixture; app-private copy exists |
| A2 | OEM file provider (for example, device vendor's file manager) | Repeat import using the OEM provider | Provider identity, URI scheme/authority, result and logs |
| A3 | Cloud-backed document provider | Select a fully available test file; separately test offline/unavailable source if supported | Download/stream outcome, clear error handling, no partial asset on failure |
| A4 | Removable storage provider | Select a supported file from removable media | Successful import and app-private copy; behavior on media removal documented |
| A5 | Any provider | Open picker and press Back/Cancel | No project audio reference or partial asset is created |
| A6 | Any provider | Select a file above configured import limit or interrupt a transfer | Import fails safely; previous project audio remains unchanged; no partial final asset remains |
| A7 | Any provider | Terminate the app/process during an import, then relaunch | Startup recovery removes unreferenced partial data and preserves valid project references |

### Acceptance checks for every successful import

1. The selected item is imported through the Android system picker, not a test-only DocumentsProvider fixture.
2. The imported audio is copied into app-private storage; the app does not depend on the provider's source URI remaining available after import.
3. The app can reopen the project and read the imported asset after process restart.
4. Metadata and decoded audio are consistent with the fixture.
5. Cancellation/failure does not replace a previously valid project audio reference or leave partial files/registry rows.
6. Record the provider package/authority where available, test outcome, observed error, and evidence filenames.

Do not treat emulator ContentResolver/DocumentsProvider instrumentation as a substitute for this physical system-picker matrix.

## 2. Firefox and Safari runtime parity

Run the same test build and fixture corpus on current stable Firefox desktop and Safari on a supported macOS device. Record exact browser version, OS version, architecture, and whether the browser is in private mode.

For each browser:

- Create a project and import a supported WAV fixture.
- Reload the page and reopen the project; verify the asset bytes and metadata remain available.
- Replace the imported audio; verify the prior unreferenced asset is removed and the replacement remains after reload.
- Exercise supported and unsupported audio formats; record decoder/runtime behavior and ensure unsupported media fails with actionable feedback.
- Exercise quota exhaustion using a disposable browser profile; verify a quota error does not mutate the project audio reference, timeline, or asset registry.
- Record `navigator.storage.persisted()` and the result of the user-initiated `navigator.storage.persist()` request where the browser exposes these APIs. Verify denied/unsupported states do not block normal local operations and the UI displays the eviction warning.
- Test a fresh profile and a profile with existing site data. Do not conflate a user clearing site data/private-session cleanup with browser-managed storage eviction.

### Storage eviction evidence boundary

A persistence grant/denial check and quota-exhaustion rollback are not proof that browser-managed eviction was or was not triggered. Browser-managed eviction is policy- and environment-dependent; record the actual browser/OS conditions and any observed eviction event. If no deterministic eviction event can be produced, mark the eviction-policy scenario NOT_RUN/NOT_REPRODUCED rather than claiming success.

## 3. Evidence record template

For every test, record:

- Source commit SHA and APK/web build identity.
- Device/browser model, OS version, browser version, and storage state.
- Provider type and provider authority/package (Android), or browser profile mode (Desktop).
- Fixture filename, MIME type, byte size, expected duration, and checksum.
- Exact action sequence and result.
- Project audio reference before/after, asset registry/file cleanup result, and reload/restart result.
- Screenshot/logcat/console/test-report filenames.
- Outcome: PASS, FAIL, BLOCKED, or NOT_RUN.
- Tester and UTC timestamp.

## 4. Gate policy

LAB-04 remains PARTIAL until the physical Android system-picker/provider matrix and the Firefox/Safari runtime matrix have inspected evidence. Browser storage eviction remains a separate gate; API availability, persistence grant/denial, quota rollback, and user-cleared site data must be reported as distinct scenarios. No manual evidence means NOT_RUN. Phase 1 remains ACTIVE/BLOCKED until all mandatory Phase 1 labs are VERIFIED.

## Current candidate APK for physical-device acceptance — 2026-12-19

Use this exact build for the physical Android matrix unless a newer source SHA is explicitly selected:

- Source/test commit: `a940f0c826e826503013e7d705b098c35081cb2d`.
- GitHub Actions run: [#50475734650](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50475734650).
- APK workflow artifact: [17305400519](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50475734650/artifacts/17305400519) (contains `app-debug.apk`).
- Extracted APK size: 13,570,319 bytes.
- Extracted `app-debug.apk` SHA-256: `8a591a39362a673494ac3a7037dc8248ed2bf2bd4c73fd4c6ee78b92fee8362d`.

Record this exact source SHA and APK checksum in every physical-device evidence row. Do not treat APK generation or emulator instrumentation as physical-provider acceptance.


## Current exact-HEAD APK — 2026-12-19

- Source/test and workflow HEAD: `9386e2a3872040f4f7ee82370e232979e5c50248`.
- GitHub Actions run: [#50476914938](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50476914938).
- APK artifact: [17305931091](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50476914938/artifacts/17305931091) (ZIP contains `app-debug.apk`).
- Artifact ZIP digest: `sha256:8a6269a86c1267096fb86f8d0c419b2278e6a9a173b52fa43cc27a6f148da120`.
- Extracted APK size: 13,570,319 bytes.
- Extracted APK SHA-256: `cb18a8512686a5c49b35f5dfbb7ab0046c99c24e0951f350b4c1d23bcf5bffb4`.
- The APK archive integrity check passed. Record this exact source SHA and APK checksum in every physical-device evidence row. Installation and physical provider tests remain NOT_RUN.


## Current exact-HEAD APK for physical-device acceptance — 2026-12-19

- Source/test and workflow HEAD: `da6f8497895e56a9ae216c6bfa8ad0f83d598491` (documentation-only commit relative to tested source SHA `9386e2a3872040f4f7ee82370e232979e5c50248`).
- GitHub Actions run: [#50482280977](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50482280977).
- APK artifact: [17307084428](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50482280977/artifacts/17307084428) (ZIP contains `app-debug.apk`).
- Artifact ZIP SHA-256: `280b7218d9107f4ef5c1ed79798901f0030ad447fc18bc4e2c23639cf844b6ab`; archive integrity passed.
- Extracted APK size: 13,570,319 bytes; SHA-256: `0c4d79d8801d0d694244af12305dabedcec89e3d1808334331636a55a97de4ff`.
- Use this exact APK and record the source SHA/checksum in each physical-device evidence row. Installation and physical provider tests remain NOT_RUN until evidence is captured.


## Current physical-device candidate APK — 2026-12-19 (latest source-tested build)

- Source/test commit: `f86cddbb9d31083350bbbf6c3499d52cb3e40c1c`.
- GitHub Actions run: [#50483101089](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50483101089), SUCCESS 5/5 on that exact source SHA.
- APK artifact: [17307378657](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50483101089/artifacts/17307378657); ZIP integrity was verified.
- Extracted `app-debug.apk` size: 13,570,319 bytes.
- Extracted APK SHA-256: `556ba6e7160f1928f91dfd09484f7ef769bf64be55a3a016537805bc1e2c89b2`.
- The branch's subsequent commit `b47918061fbecdf60fde6a29353eab7080b89221` changes documentation only; it does not change APK source inputs. Use this artifact for the physical-device matrix and record source SHA plus APK checksum in every evidence row.
- Installation and physical `ACTION_OPEN_DOCUMENT`/OEM/cloud/removable-storage provider tests remain NOT_RUN until evidence is captured. Emulator DocumentsProvider instrumentation is not a substitute.


## Exact-HEAD physical-device candidate and CI evidence — 2026-12-19 — fe02fa2263033ed87c3a2b2dfba99cb66ad33321

- GitHub Actions run [#50484724189](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50484724189) completed SUCCESS 5/5 on exact source HEAD `fe02fa2263033ed87c3a2b2dfba99cb66ad33321`; CircleCI reports 6/6 exact-SHA contexts SUCCESS.
- Inspected JUnit artifact [17308746829](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50484724189/artifacts/17308746829): JVM 42/42 and API 36 emulator instrumentation 58/58, zero failures/errors/skips. Strict JUnit verification and report upload succeeded. Instrumentation breakdown: Room 27, decoder 10, importer 3, app-private store 7, process-kill recovery 1, import coordinator 5, project lifecycle 5.
- Candidate APK artifact [17308647314](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50484724189/artifacts/17308647314); Android SBOM [17308751837](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50484724189/artifacts/17308751837); Desktop SBOM [17308288431](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50484724189/artifacts/17308288431).

- Extracted APK SHA-256 (independently downloaded and hashed): `05312b516a8554ce5393cf04e86e8416195eec7838cb06665ede13e27eafa1cd`.
- APK size: 13,570,319 bytes. Artifact ZIP SHA-256: `06cc63d62cf1eb066277d400d0a1afe0dcc8331dbc78da86e511835a87667a28`; ZIP integrity check passed.
- The APK has been generated but physical-device installation and the system `ACTION_OPEN_DOCUMENT` / OEM / cloud / removable-storage matrix have not been executed in this evidence checkpoint. Firefox/Safari parity and browser-managed eviction also remain NOT_RUN. Do not treat emulator ContentResolver instrumentation, Chromium smoke tests, or successful artifact generation as substitutes for these external tests.
- Use this exact source SHA and APK artifact for the next physical-device run; record the extracted APK SHA-256 after downloading and extracting it, rather than inferring it from the artifact ZIP.


## Acceptance execution tracking — 2026-12-19

- GitHub tracking issue: [#3 — Physical Android and Firefox/Safari acceptance matrix](https://github.com/panglimanetizen01/CINEBEAT/issues/3).
- Candidate Android application ID: `com.cinebeat.android` (from `android/app/build.gradle.kts`).
- Candidate source SHA: `fe02fa2263033ed87c3a2b2dfba99cb66ad33321`; workflow run [#50484724189](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50484724189).
- Candidate APK artifact: [17308647314](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50484724189/artifacts/17308647314); extracted APK SHA-256: `05312b516a8554ce5393cf04e86e8416195eec7838cb06665ede13e27eafa1cd`.
- CI workflow trigger note: `.github/workflows/ci.yml` runs on pushes to `work/**` and pull requests targeting `main`. This documentation branch is therefore placed under `work/**` so its push receives the repository CI workflow; the PR still targets `work/cinebeat-foundation` and is not a Phase 1 product-code merge.
- These tracking changes do not change acceptance outcomes. Physical Android provider/device tests, Firefox/Safari parity, and browser-managed eviction remain NOT_RUN; LAB-04 remains PARTIAL and Phase 1 remains BLOCKED.

## New Android physical-device candidate — 2026-12-19 — source SHA 64189bf611103670225d291cb91ae6fbcbf8e28a

- GitHub Actions run [#50486045068, attempt 2](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50486045068).
- Android assemble, JVM unit-test, Android/Desktop interchange verification, APK upload, and Android CycloneDX SBOM generation/upload completed successfully in the observed attempt.
- APK artifact: [17308739604](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50486045068/artifacts/17308739604) (ZIP contains `app-debug.apk`; archive integrity verified).
- Extracted APK size: 13,570,319 bytes.
- Extracted APK SHA-256: `beba57b62162289ceab3711f18b8e97bd787dae573ff8482c12f5bd95dacb6e6`.
- Android SBOM artifact: [17308913358](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50486045068/artifacts/17308913358); CycloneDX 1.6 JSON parsed successfully (272 components, 273 dependency records).
- Historical observation at the initial poll: Room emulator instrumentation was IN_PROGRESS and no attempt-2 JUnit report had yet been inspected. This status was superseded by the follow-up verification below: run #50486045068 completed, and artifact 17309372402 was downloaded and parsed with 58/58 instrumentation tests passing.
- This APK is a candidate for physical-device acceptance. Record the exact source SHA and APK checksum for every test. Installation and the system `ACTION_OPEN_DOCUMENT` / OEM / cloud / removable-storage matrix remain NOT_RUN until evidence is captured. Firefox/Safari parity and browser-managed eviction also remain NOT_RUN.
- Tracking issue: [#3](https://github.com/panglimanetizen01/CINEBEAT/issues/3). LAB-04 remains PARTIAL and Phase 1 remains BLOCKED.


## Follow-up CI verification and refreshed APK candidate — 2026-12-19 — 64189bf611103670225d291cb91ae6fbcbf8e28a

- GitHub Actions run [#50486045068](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50486045068) completed SUCCESS with all five jobs successful on source SHA `64189bf611103670225d291cb91ae6fbcbf8e28a`.
- Downloaded and inspected Android JUnit artifact [17309372402](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50486045068/artifacts/17309372402). JVM tests: 42/42; API 36 emulator instrumentation: 58/58; total 100/100, zero failures, zero errors, zero skipped. Instrumentation suites: Room repository 27, Android decoder 10, DocumentsProvider importer 3, app-private media store 7, process-kill recovery 1, import coordinator 5, project lifecycle 5.
- Emulator logcat from the same report: zero `FATAL EXCEPTION`, zero `Fatal signal`, and zero `ANR in` markers. This remains emulator evidence, not physical-device acceptance.
- Android APK artifact [17308739604](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50486045068/artifacts/17308739604) downloaded and inspected. Artifact ZIP SHA-256: `b9f0a456b45abbc86c6e7f8b28c1b6784461a7dfd28f9bad9fd65823b0d57612`; ZIP integrity passed. Extracted `app-debug.apk` size: 13,570,319 bytes; APK SHA-256: `beba57b62162289ceab3711f18b8e97bd787dae573ff8482c12f5bd95dacb6e6`.
- Android CycloneDX 1.6 SBOM artifact [17308913358](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50486045068/artifacts/17308913358): 272 components and 273 dependency records. Desktop SBOM artifact [17308423381](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50486045068/artifacts/17308423381) was uploaded.
- The run also completed Desktop typecheck/production build, Chromium IndexedDB/audio/quota checks, Native DSP, Publishing Contract, and Test Lab Inventory jobs successfully. This does not establish Firefox/Safari parity or browser-managed eviction.
- External LAB-04 acceptance remains NOT_RUN: physical Android installation and system `ACTION_OPEN_DOCUMENT` across OEM/cloud/removable-storage providers; Firefox/Safari codec/runtime parity; and actual browser-managed eviction behavior. LAB-04 remains PARTIAL; Phase 1 remains ACTIVE/BLOCKED; Phases 2–5 remain LOCKED.
