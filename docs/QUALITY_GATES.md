# Engineering Quality Gates

## Required workflow

Every change follows DIAGNOSIS → PATCH → TEST → VERIFY.

Never report a command as passed unless it was executed and its result inspected. Use NOT_RUN for checks that have not been executed.

## Mandatory testing-lab rule

Every required test category must have a real repository laboratory before the test is considered planned or executed. A lab consists of:
- a dedicated directory and README describing scope, prerequisites, inputs, expected outcomes, and pass/fail criteria;
- deterministic fixtures, or a documented reason why fixtures cannot yet exist;
- executable test entrypoints and a reproducible command;
- a GitHub Actions and/or CircleCI job when the environment supports automation;
- retained CI logs/artifacts or explicitly recorded NOT_RUN status;
- clear separation between unit tests, mocks/simulators, and real device/provider integration.

When the production subsystem does not exist, create the lab scaffold immediately and mark it scaffolded. Do not mark scaffolding as product test coverage or as passing. External services, paid accounts, proprietary hardware, or provider approvals must never become mandatory costs for CINEBEAT testing. Use deterministic fakes and simulators for baseline CI, and label real integration tests separately. For GitHub-hosted Linux Android emulator jobs without KVM, explicitly enable the emulator's QEMU TCG software CPU fallback (for example, `ANDROID_I_WANT_MY_TCG=yes`) and use a measured, bounded boot timeout; never assume `-accel off` alone is supported. A boot-complete signal alone is insufficient: verify ADB shell responsiveness and that Gradle detects the expected API level before treating instrumentation as started. Latest observed failure: GitHub Actions run #194 on `c7cf66c91968160e81fc33a20616bab449591a32` booted the emulator under TCG, then ADB property queries timed out and Gradle reported `Unknown API Level` / `No compatible devices connected`; Room assertions did not execute. Keep LAB-03 partial until an exact-commit run executes the instrumentation tests on a compatible device and its JUnit results pass. Inspect the exported Room schema from the same build and commit the generated schema file under `android/app/schemas`; do not hand-author generated schema output.

Canonical inventory: [tests/labs/README.md](../tests/labs/README.md) and [manifest.json](../tests/labs/manifest.json). Validate it from repository root:

```sh
python3 tests/labs/validate_manifest.py
```

## Current twelve testing labs

- Partial executable coverage: repository/build, contracts/schema, database persistence/recovery, and native DSP.
- Partial executable coverage: repository/build, contracts/schema, database persistence/recovery, Android media import, and native DSP. Media import has metadata-policy JVM tests plus Android importer/Room/decoder-probe source and instrumentation tests; the Room v2 migration and media instrumentation still require exact-commit CI evidence.
- Scaffolded product coverage: playback lifecycle, timeline editing, lyrics timing, visual effects, render output, offline/resource recovery, and security/accessibility/performance/platform compatibility.

A scaffolded lab is an explicit gap, not a successful test.

## CI provider coverage boundaries

The two CI providers do not execute identical Android scopes. Read the checked-in workflow files before interpreting a red or green status:

- CircleCI `.circleci/config.yml`: the Android job installs the configured Android compile SDK, then runs `:app:assembleDebug :app:testDebugUnitTest`. It does not start an emulator or run Room instrumentation tests. The separate `project-interchange-verify` job runs only after the Android job succeeds.
- GitHub Actions `.github/workflows/ci.yml`: the Android job runs the same assemble/unit-test commands, verifies project interchange, and then runs `:app:connectedDebugAndroidTest` on an API 36 Google APIs emulator.

Consequences:

- A CircleCI Android failure must be diagnosed from the first failing command in that CircleCI job; it is not evidence of an emulator or Room instrumentation failure.
- A successful CircleCI Android job does not prove Room instrumentation passed.
- Room instrumentation is verified only by inspecting the GitHub Actions emulator step and its JUnit/report artifacts for the exact commit.
- Report build/unit-test, interchange, and instrumentation results separately. Never collapse these different scopes into one generic "Android tests passed" claim.

## Android instrumentation timeout policy

The GitHub Actions Android job has a 60-minute job timeout, and the emulator-backed Room instrumentation step has a 40-minute step timeout. Before launching the emulator, the workflow applies the upstream-recommended udev rule to make `/dev/kvm` accessible to the runner. If KVM is absent or remains inaccessible, the step warns and the emulator may fall back to TCG through `ANDROID_I_WANT_MY_TCG=yes`. A timeout or missing compatible device is a failed/incomplete validation, never a passing test result. Preserve emulator boot diagnostics and JUnit artifacts whenever the workflow reaches its artifact-upload step. Reference: [android-emulator-runner Linux hardware acceleration guidance](https://github.com/ReactiveCircus/android-emulator-runner#running-hardware-accelerated-emulators-on-linux-runners).

Observed failure (2026-12-18): GitHub Actions run [#219](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50107541007) on `9336ccc7cac8f621392dbdd0d31460c198882182` completed FAILURE. Its assemble, JVM unit-test, and Android/Desktop interchange step passed. The emulator log reported `ProbeKVM: This user doesn't have permissions to use KVM (/dev/kvm)`, launched x86_64 with `-accel off`, and repeatedly returned `adb: device offline`; the action ended with `Timeout waiting for emulator to boot`. The connected-test JUnit artifact records `No compatible devices connected`, so Room test assertions did not execute. The uploaded JVM reports contain 31 tests across five suites with zero failures. This is a CI emulator provisioning failure, not evidence of a Room assertion failure. The workflow now explicitly applies the documented KVM permission rule before emulator startup; the next exact-commit run must verify whether the runner exposes usable KVM. If not, use a CI runner with supported hardware virtualization rather than increasing timeouts indefinitely.

## LAB-04 media metadata validation

LAB-04 currently includes deterministic JVM tests for the metadata policy and bounded copier, Android content-URI importer and app-private storage implementations, a Room-backed import state machine, startup cleanup recovery, and Android instrumentation test sources for importer lifecycle and an initial platform-decoder probe. These source/test entrypoints do not establish that the Room v1-to-v2 migration or instrumentation passed on the current commit; inspect exact-commit GitHub Actions artifacts and generated Room schema. The decoder probe requires one non-empty output buffer within a bounded budget and does not validate the complete stream. SAF picker UI is not wired into MainActivity, malformed/hostile media fixtures are not implemented, and low-storage/process-death recovery coverage remains open. The accepted Strategy B copies bytes into app-private storage and intentionally does not retain a persisted SAF URI grant.

## Security requirements

- Validate all external inputs at boundaries.
- Treat imported media and project files as untrusted.
- Prevent path traversal and archive extraction outside approved locations.
- Bound file sizes, decoded dimensions, durations, and processing queues.
- Never log private media paths, credentials, or user content unnecessarily.
- Keep secrets and signing material out of Git.
- Review third-party binaries, models, codecs, and licenses before distribution.

## Performance requirements

Establish baselines on representative low-, mid-, and high-tier devices before setting numeric performance targets. Avoid arbitrary targets without measurements. Profile CPU, memory, thermal throttling, storage I/O, and battery impact for long media operations.

## Release gate

A release candidate requires passing CI, documented manual test evidence, dependency/license review, known-issues disclosure, and verified export playback. Unsupported hardware or formats must fail safely with actionable feedback.


## Observed failure — GitHub Actions run #221

GitHub Actions run [#221](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50112196588) on commit `723ce23800adc06033bfb2377a9dd60e6f1f9c3c` completed with FAILURE. The Android assemble/unit/interchange step passed; the KVM permission step completed but emitted a warning that `/dev/kvm` remained inaccessible; the emulator used the TCG software fallback and booted; and `:app:connectedDebugAndroidTest` was invoked. The Room instrumentation runner then failed during JUnit test-class initialization, before any test assertion executed:

```text
InvalidTestClassError:
Method mismatchedDatabaseMetadataFailsClosed() should be void
```

The Kotlin test method used an expression body whose final expression was generic `assertThrows`, causing the generated JVM method to return the exception rather than `void`. The test was changed to a block-bodied method that invokes `runBlocking` internally, ensuring the JUnit 4 test method returns Unit/void. This is a test declaration defect, not a Room repository assertion failure or emulator provisioning failure.

The run #221 artifact (`android-unit-test-reports`, artifact ID `17144615433`, SHA-256 `8ca1e8bed67b93c0ec4bd64cd51ab4377ec2781a5076a53586ecb4ec0a49f3c9`) contains one instrumentation initialization error and no executed Room assertions. Its five JVM suites passed 31 tests with zero failures. CircleCI statuses on this commit reported all six contexts SUCCESS, but CircleCI does not run emulator-backed Room instrumentation; that green status does not override the GitHub Actions instrumentation failure.

The test declaration fix is included in the next commit. LAB-03 remains `partial` until a CI run on the exact patched commit executes the Room test methods and the JUnit report records passing assertions.

## Observed Android plugin-resolution failure — GitHub Actions run #237

GitHub Actions run [#237](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50123539588) on commit `9df6535255ae584e5328a8f278e329d4250283dc` completed FAILURE before Android compilation. The Gradle error at `android/build.gradle.kts:1` could not resolve the plugin marker `org.jetbrains.kotlin.plugin.compose:org.jetbrains.kotlin.plugin.compose.gradle.plugin:2.4.10` from the configured plugin repositories. This is a plugin-resolution failure, not a Kotlin source/test or Room migration failure; emulator setup and Room instrumentation were skipped. The Compose plugin version `2.4.10` is published, and the official implementation artifact is `org.jetbrains.kotlin:compose-compiler-gradle-plugin:2.4.10` (verified against Gradle Plugin Portal and Maven Central metadata). The settings plugin resolution strategy now maps this plugin ID directly to that official implementation module while retaining the existing repository order. Revalidate on the exact patched commit; only then continue to instrumentation/schema-v2 gates. CircleCI's Android check on the prior SHA also reported FAILURE; its job scope is assemble + JVM unit tests only, not emulator instrumentation.
