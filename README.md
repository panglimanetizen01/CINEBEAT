# CINEBEAT

## Current engineering checkpoint — 2026-12-19

- Active branch: `work/cinebeat-foundation`; current repository/documentation HEAD: `c272087f42475cab34dc3fed37068d06d66232fe`. No merge or release has been performed.
- Active phase: **Phase 1 — Engineering Foundation**. Gate: **BLOCKED**. Phases 2–5 remain LOCKED.
- LAB-04 validation candidate: `4609a1ade877290d66760dfcdcb37633766fa5e7`. The three provider-import tests use the instrumentation ContentResolver, matching the package receiving the provider-owner URI grant. Production importer/storage code is unchanged.
- Prior GitHub Actions run #50435086738 completed 5/5 jobs SUCCESS on source SHA `20f3994d4e38302e3bc1bade187d8a43cb3d7519`, but JUnit artifact `17288395707` contains only one synthetic `testRunFailed` testcase: `Instrumentation run failed due to Process crashed`. Zero actual instrumentation tests ran. The artifact exit-code file says 0, which is insufficient evidence. Provider tests remain NOT_VERIFIED; crash root cause UNKNOWN pending logcat.
- Prior CircleCI on source SHA `20f3994d4e38302e3bc1bade187d8a43cb3d7519` reported 6/6 SUCCESS, but its Android build/JVM-unit scope does not replace API 36 connected instrumentation.
- Current exact-HEAD GitHub Actions run #50436283295 is QUEUED. CircleCI on HEAD: Test Lab Catalog, Publishing Contract, and Desktop SUCCESS; Native Audio and Android PENDING; Project Interchange has not reported.
- Strict JUnit verification and emulator logcat capture are wired into GitHub Actions. The verifier requires at least 58 tests across all seven expected instrumentation classes, with zero failures/errors/skips. Its nine Python tests cover complete, crashed, failed, errored, skipped, incomplete, malformed, nonzero-exit, and missing-report cases. The report-fixture `FileExistsError` was corrected in `7c746c781467ac5153286d6088371292b6cdd031`.
- Physical Android `ACTION_OPEN_DOCUMENT` with OEM/cloud/removable-storage providers, real browser eviction policy, and Firefox/Safari codec parity remain NOT_RUN. Chromium quota exhaustion and atomic rollback have prior source-specific evidence; this does not prove eviction or cross-browser parity.
- LAB-01, LAB-02, LAB-03, LAB-06 remain governed by their current manifest evidence. No Phase 2 work starts until LAB-01, LAB-02, LAB-03, LAB-04, and LAB-06 plus both CI pipelines pass on the same exact commit.

Free, offline-first cinematic music video creator for Android and Desktop.

CINEBEAT is an Android-first editor with a React Desktop PWA companion. It is designed to transform user-selected music and media into editable, beat-synchronized music videos through local processing and explicit user control.

## Product scope

- Local audio analysis: waveform, peak/RMS, BPM, beat candidates, sections, and dynamics.
- Editable timeline and storyboard with manual correction.
- Manual lyrics plus optional on-device transcription using Whisper.cpp.
- Cinematic presets: Romantic, Sad, Fantasy, Dark, and Modern Pop.
- Transitions, effects, and color grading.
- MP4 export at 720p/1080p; 4K only when device and encoder capabilities permit.
- Local project persistence and offline-first workflows.
- No paid APIs, mandatory cloud services, or CINEBEAT watermark.

## Repository structure

```text
.
├── android/              # Kotlin + Jetpack Compose application
├── desktop/              # React + TypeScript + Vite PWA
├── core/project-format/  # Versioned portable project schema
├── core/publishing-contract/ # Versioned publishing job/result contracts
├── audio-engine/native/  # C++ DSP primitives and native tests
├── lyrics-engine/        # Whisper.cpp integration boundary
├── template-engine/      # Preset and storyboard rules
├── transition-engine/    # Transition/effect timing rules
├── rendering-engine/     # FFmpeg adapter boundary
├── models/               # Model manifests; no model weights
├── assets/               # Licensed project assets only
├── labs/                 # Twelve verification laboratories
├── tests/                # Shared fixtures and contracts
├── benchmarks/           # Reproducible performance measurements
├── docs/                 # Architecture, quality and license policy
└── .github/workflows/    # CI workflows
```

## Current implementation status

**Foundation branch:** `work/cinebeat-foundation`

Implemented and CI-verified on the exact checkpoint below:
- Android Kotlin/Compose application shell, Room project persistence, project create/open/rename lifecycle, and project-scoped media registry.
- SAF audio selection and project audio import orchestration; app-private bounded copy, provider metadata policy, full-track decoder validation, and startup cleanup recovery.
- React + TypeScript + Vite Desktop workspace shell and basic service-worker cache.
- Project Format v1 strict decoders/serializers and CI-level Android/Desktop interchange.
- Native C++ peak, RMS, and zero-crossing primitives with CTest coverage.
- Publishing Contract v1 semantic tests and shared provider capability registry/preflight checks.
- Twelve test-lab inventory and CI validation.

Current exact-HEAD validation: GitHub Actions run [#50435848535](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50435848535) is QUEUED on `d5da02f1dd68b16ac16380b88df6e7b10e743208`. CircleCI has four SUCCESS contexts on this SHA; Android is PENDING and Project Interchange has not reported. The source candidate run [#50435086738](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50435086738) completed 5/5 jobs, but its inspected JUnit artifact `17288395707` contains only a synthetic process-crash failure and zero actual instrumentation testcases. The strict JUnit verifier must run on exact HEAD before instrumentation can be trusted. Historical exact-commit evidence remains recorded in [Quality Gates](docs/QUALITY_GATES.md).

Still not implemented or not fully validated:
- Production audio playback, BPM/beat/section analysis, and Android JNI integration.
- Whisper.cpp native integration and model management.
- Functional timeline, template rendering, transitions, and effects.
- FFmpeg integration and MP4 rendering.
- Physical Android-device SAF picker/provider validation, including OEM/cloud/removable-storage providers and real-device file handoff.
- Browser eviction-policy validation and Firefox/Safari codec parity; Chromium quota-exhaustion/atomic rollback is verified only on its recorded exact source commit.
- Any remaining adversarial cross-format fuzzing and cleanup/resource-boundary coverage beyond the verified six-format decode fixtures, 12 corrupt-payload cases, and 66 seeded mutation cases. User-visible import progress/cancellation, actual bounded-filesystem ENOSPC, and abrupt worker-process-kill recovery have prior exact-commit test evidence; they are not current implementation gaps.
- Release license selection, Android/Gradle and repository-wide SBOM coverage, CircleCI image immutability, clean-room reproducibility, dependency provenance, and supply-chain attestation.

The repository is not release-ready. Feature completion requires implementation, automated tests, relevant manual validation, error-state coverage, and current documentation.

## Toolchain baseline

Versions are pinned in build files and should be upgraded only after compatibility validation:

- Android Gradle Plugin 9.5.3, Gradle 9.6.0, Kotlin 2.4.10, Compose BOM 2026.12.00.
- Android compile SDK 37.2 (Android 17 QPR2), target SDK 36; minimum SDK 26.
- Desktop React 19.3.0, Vite 8.4.4, TypeScript 5.9.3, Node.js 22.12+.
- Native DSP: C++17 and CMake 3.20+.

The official Gradle 9.6.0 Wrapper launcher scripts/JAR and the npm lockfile are committed. Android CI uses the committed Wrapper; Desktop CI uses `npm ci`. The Wrapper distribution is pinned in `android/gradle/wrapper/gradle-wrapper.properties`.

## Build and test

Desktop:
```sh
cd desktop
npm ci
npm run build
npm test
```

Native DSP:
```sh
cmake -S audio-engine/native -B build/audio -DCMAKE_BUILD_TYPE=Release
cmake --build build/audio --parallel
ctest --test-dir build/audio --output-on-failure
```

Publishing contract semantic tests:
```sh
python3 -m unittest discover -s tests -p '*_test.py' -v
```

Android (with JDK 17 and Android SDK installed):
```sh
cd android
./gradlew --no-daemon :app:assembleDebug :app:testDebugUnitTest
```

## CI verification

Current CI state: no all-green exact-HEAD result is established. Current repository HEAD `d5da02f1dd68b16ac16380b88df6e7b10e743208` has GHA #50435848535 QUEUED and CircleCI four SUCCESS contexts with Android PENDING and Project Interchange not reported. Source SHA `20f3994d4e38302e3bc1bade187d8a43cb3d7519` has GHA #50435086738 5/5 jobs SUCCESS, but its inspected JUnit artifact `17288395707` reports an instrumentation process crash with zero real tests executed. Do not infer instrumentation success from the job conclusion or exit-code file. The strict JUnit verifier must pass and its artifact must be inspected before provider tests are promoted. Historical CI and artifact evidence is retained below and in [Quality Gates](docs/QUALITY_GATES.md).

## Non-negotiable product cost policy

CINEBEAT core functionality must not require paid subscriptions, paid API plans/keys, paid cloud compute/storage/transcoding, or paid distributors. Editing, processing, rendering, project storage, and export are local-first. Wi-Fi or mobile data is used for optional online/provider actions; the user's own connectivity charges remain external. Official platforms may impose free developer registration, OAuth, audits, account eligibility, or partner approval. Where no official no-cost route exists, CINEBEAT must disclose the limitation and provide local export/handoff where possible rather than promise unsupported automation. See [Free-only publishing policy](docs/MULTI_PLATFORM_PUBLISHING.md#non-negotiable-cost-and-connectivity-policy--approved-2026-12-17).

Publishing contract schemas and deterministic examples are maintained separately from Project Format v1 under [core/publishing-contract/v1](core/publishing-contract/v1), including Publishing Contract v1 and the Provider Capability Registry/Preflight v1 contracts; see [publishing architecture and contract](docs/MULTI_PLATFORM_PUBLISHING.md). The Desktop and Android clients consume the same canonical provider capability registry JSON. Android packages the registry as an app asset and decodes it through a strict Gson-backed JVM-testable loader; Desktop imports the same JSON directly. Both evaluators are checked against shared golden vectors in `tests/fixtures/preflight-golden-v1.json`, executed by GitHub Actions and CircleCI. Android and Desktop now both have read-only publishing readiness panels backed by their platform evaluator and the canonical registry; all six routes remain `unverified/deny`. These panels do not connect accounts, perform OAuth, dispatch jobs, or upload media. These panels do not connect accounts or upload. Live account/eligibility context, dispatch queue, OAuth, and provider adapters remain NOT_IMPLEMENTED. Twelve test laboratories and their honest coverage status are indexed in [tests/labs/README.md](tests/labs/README.md).

## Engineering rules

1. Work on a feature branch; do not push implementation commits directly to main.
2. Follow DIAGNOSIS → PATCH → TEST → VERIFY.
3. Keep user media, model weights, signing keys, and generated renders out of Git.
4. Treat imported media and project files as untrusted.
5. Keep core functionality local; model downloads are explicit and separate from inference.
6. Detect rendering capabilities at runtime; never promise unsupported resolutions/codecs.
7. Review dependency licenses and provenance before shipping third-party binaries.

See [Architecture](docs/ARCHITECTURE.md), [Roadmap](docs/ROADMAP.md), [Quality Gates](docs/QUALITY_GATES.md), and [Third-party License Policy](docs/THIRD_PARTY_LICENSES.md).

## License

The project license has not yet been selected. A root LICENSE file must be added before release. Third-party components retain their own licenses; see the license policy.


## Project Format v1 implementation

Desktop and Android now have strict Project Format v1 decoders and deterministic serializers. Shared golden vectors are stored in `tests/fixtures/project-format-v1-golden.json` and exercised by both platforms. `tests/project_interchange.mjs` drives the actual Desktop serializer → Android decoder/serializer → Desktop parser exchange using a generated project JSON file; GitHub Actions and CircleCI both pass this flow on commit `48ac1e60b5beb1de9a80b1fe6b86a07e5794d408`. Serializers validate in-memory models through the strict decoder. Unknown fields, invalid bounds, malformed timestamps, and unsupported schema versions fail closed. Version 1 migration is explicitly a no-op because no older project schema has been defined yet. CI-level interchange is VERIFIED; LAB-02 remains partial pending physical Android-device/Desktop file handoff validation.


## Exact-HEAD CI verification checkpoint — 2026-12-18

GitHub Actions run [#50204601738](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50204601738) completed SUCCESS on exact HEAD `5c68b6e34b36a92ff7e7eed244f46137457f0a73` (five of five jobs passed). CircleCI reported all six contexts SUCCESS on the same commit, including Android and Project Interchange Verify.

The Android artifact `android-unit-test-reports` (artifact ID `17185903014`) was downloaded and inspected. JVM unit tests: 38/38 passed, zero failures/errors/skips. API 36 connected instrumentation: 35/35 passed, zero failures/errors/skips. The report explicitly contains and passes `recoveryRetainsCleanupPendingRowWhenFileDeletionFails` and `recoveryIsIdempotentWhenCleanupFileIsAlreadyMissing`. This exact HEAD is four commits ahead of LAB-04 test commit `d48aa5db0885fc2b08737f884ad3f0ee32e8adda`, with no intervening changes to the tested Android source/test files; the comparison shows only documentation and manifest files changed. Therefore both LAB-04 recovery regression tests are VERIFIED on this tested tree. Artifact SHA-256: `454604ca5d016844e53512fbdaba445b47cf078e53037418fad6eae5faa11fd8`.

This checkpoint verifies CI on the stated commit only. It does not close LAB-04: malformed/hostile media corpus, manual SAF/provider/device validation, low-storage/process-death recovery, and Desktop media lifecycle remain open.


CircleCI image review (2026-12-18): `android:default` is recorded as a reviewed Gen1 machine-image exception; Docker executor digest pinning remains open until exact pulled digests can be verified from CircleCI job logs. CircleCI Android failure on docs checkpoint `74393f4` remains NOT_VERIFIED because the failing job logs are inaccessible in this session. See [Quality Gates](docs/QUALITY_GATES.md).


## Android dependency SBOM

GitHub Actions generates an Android/Gradle CycloneDX SBOM with `./gradlew --no-daemon cyclonedxBom` and retains it as a workflow artifact. The Android Gradle root and subprojects use version `0.1.0`, matching the current Android application `versionName`, so generated component identity is not left at Gradle's default `unspecified`. This SBOM is currently generated by GitHub Actions; the CircleCI workflow does not yet generate an Android SBOM. Treat the artifact as verified only after inspecting the exact-commit output and confirming project/component versions and dependency coverage.


## Latest CI status — documentation HEAD e2e1add (2026-12-18)

GitHub Actions run [#352](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50238410337) remains IN_PROGRESS: four jobs passed and Android is still running. CircleCI workflow [2c28a0f3](https://app.circleci.com/workflow/2c28a0f3-83a5-4693-a92a-8d5001516b3e) has four successful contexts and Android FAILURE at [job 37b2c0d6](https://app.circleci.com/workflow/2c28a0f3-83a5-4693-a92a-8d5001516b3e/job/37b2c0d6-1b12-4be3-af44-f2a7a5b9d9df). The first failed command and root cause remain NOT_VERIFIED because authenticated CircleCI job logs are unavailable. Do not interpret GitHub Actions progress as a full pass or apply speculative Android SDK changes. See [Quality Gates](docs/QUALITY_GATES.md).


Supply-chain status and evidence requirements are maintained in [Supply-Chain Controls](docs/SUPPLY_CHAIN.md). Clean-room reproducibility, release provenance attestations, and formal advisory-exception automation are not yet verified.


## CI status correction — 2026-12-18

GitHub Actions #352 completed SUCCESS (5/5) on exact SHA `e2e1add556a4eec9b78bf49e141dd9b18b1592fc`. CircleCI Android remained FAILURE on that same SHA. GitHub Actions Android logs show its setup action replaced preinstalled Command-line Tools 20.0 with 22.0 before installing SDK 37.2 and successfully completing all Android checks. This is a comparison lead only; CircleCI first-failure logs are still required to prove the root cause. Current HEAD `11e9495abd6344fd193ece6da903c208787eafe9` has GitHub Actions #354 IN_PROGRESS and CircleCI Android PENDING at latest observation. See [Quality Gates](docs/QUALITY_GATES.md).
