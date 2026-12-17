# CINEBEAT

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

Implemented scaffold:
- Android Kotlin/Compose application shell and Gradle project configuration.
- React + TypeScript + Vite Desktop workspace shell and basic service-worker cache.
- Version 1 JSON Schema and empty-project fixture.
- Native C++ peak, RMS, and zero-crossing primitives with CTest coverage.
- LAB-01 through LAB-12 test plans and initial CI workflow.

Not implemented yet:
- Android media import/playback and media-asset persistence; Room v1 project persistence is implemented with fail-closed document validation. The latest exact-commit emulator instrumentation attempt (GitHub Actions run #194 on `c7cf66c91968160e81fc33a20616bab449591a32`) failed before Room assertions could execute: QEMU TCG boot was extremely slow, ADB property queries became unresponsive, and Gradle reported `Unknown API Level` / `No compatible devices connected`. Room instrumentation therefore remains unverified; this is evidence of an emulator/device-detection failure, not a Room assertion failure. The same run's Android JVM unit-test reports contain 23 tests with 0 failures, 0 errors, and 0 skipped. The generated Room v1 schema was inspected and committed at `android/app/schemas/com.cinebeat.android.data.persistence.CinebeatDatabase/1.json` in commit `5d9f5e066ce3bfcb0fa84f9b20d76763a98680bb`; it defines the `projects` table, `projectId` primary key, and `index_projects_updatedAtEpochMs`. On the same commit, CircleCI reported four successful contexts (Test Lab Catalog, Publishing Contract, Native Audio, Desktop) and an Android failure; `project-interchange-verify` has no terminal status because it depends on Android. CircleCI's failing command/log remains unavailable in this session.
- Audio decoding, BPM/beat/section analysis, and Android JNI integration.
- Whisper.cpp native integration and model management.
- Functional timeline, template rendering, transitions, and effects.
- FFmpeg integration, MP4 rendering, and Desktop/Android project editing parity.

The scaffold is not a release-ready application. Build and runtime verification must pass before any feature is marked complete.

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

Latest verified CI commit: [`48ac1e60b5beb1de9a80b1fe6b86a07e5794d408`](https://github.com/panglimanetizen01/CINEBEAT/commit/48ac1e60b5beb1de9a80b1fe6b86a07e5794d408). GitHub Actions [run #161](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50063662352) completed SUCCESS across all five jobs. CircleCI reported SUCCESS for six contexts: Android, Desktop, Native Audio, Publishing Contract, Test Lab Catalog, and Project Interchange Verify. Android JUnit report: 22 tests, 0 failures, 0 errors, 0 skipped (including the cross-platform Project Format v1 test). The interchange harness also confirmed Desktop parses Android-generated JSON with structural equality. These results apply to this exact commit only; later commits require fresh CI evidence.

LAB-01 remains partial. The Gradle Wrapper and npm lockfile are now committed at [`9431fb156038ec7e657d2ead93929062f6dfb1e4`](https://github.com/panglimanetizen01/CINEBEAT/commit/9431fb156038ec7e657d2ead93929062f6dfb1e4). Both CI configurations have been migrated to consume them (`./gradlew` and `npm ci`); the migration is not VERIFIED_COMPLETE until both CI providers pass on the exact final commit. Clean-room reproducibility, dependency provenance/SBOM, vulnerability audit policy, and supply-chain attestation remain open.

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
