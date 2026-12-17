# LAB-04 — Media import and file-boundary validation

**Status:** `partial`

## Purpose

Validate untrusted audio asset metadata before an asset is registered or opened. The initial executable scope is a platform-independent metadata policy used by Android code.

## Executable entrypoints

- `android/app/src/main/java/com/cinebeat/android/media/MediaImportPolicy.kt`
- `android/app/src/test/java/com/cinebeat/android/media/MediaImportPolicyTest.kt`

## Validated boundaries

- Only `content://` URIs with a non-empty authority and no embedded user information are accepted.
- Display names must be non-empty, at most 255 characters, and contain no control characters or path separators.
- Accepted declared MIME types: `audio/aac`, `audio/flac`, `audio/mp4`, `audio/mpeg`, `audio/ogg`, `audio/wav`, and `audio/x-wav`.
- Size must be known, positive, and no larger than the caller-supplied maximum. No product-wide maximum is hard-coded in this policy.

The MIME type and size are provider-supplied metadata. They are not proof of the actual file format or safe decoder behavior. A later decoder boundary must validate the bytes and enforce resource limits while streaming.

## CI coverage

- GitHub Actions and CircleCI Android jobs run `:app:testDebugUnitTest`.
- The LAB-04 tests are deterministic JVM unit tests and do not require an emulator or real document provider.

## Known gaps

- Android Storage Access Framework picker integration and persisted URI read grants are NOT_IMPLEMENTED.
- Durable media asset registry and project-to-asset resolution are NOT_IMPLEMENTED.
- Decoder-level format validation, malformed/hostile media fixtures, and bounded streaming are NOT_IMPLEMENTED.
- Desktop media import/decoding and cross-platform asset lifecycle are NOT_IMPLEMENTED.

## Promotion criteria

Add SAF/provider integration tests, persisted-grant recovery tests, decoder-backed format validation, hostile-file fixtures, reproducible commands, and inspected CI evidence before marking this lab complete. Keep metadata-only tests separate from actual media decoding and real-device/provider integration.


## Architecture checkpoint — ADR-0001 (2026-12-18)

The source audit confirmed that Project Format v1 uses opaque, project-scoped asset references in audio and timeline clips, while Room v1 currently stores only project records. No SAF picker, persisted URI grants, media registry, project-to-asset mapping, or decoder validation exists.

A proposed lifecycle and Room data model are documented in [ADR-0001](../../docs/ADR-0001-android-media-asset-lifecycle.md). Implementation is intentionally gated on one product decision: retain SAF-backed URIs (lower storage duplication, but dependent on provider/source availability) or copy media into app-private storage (stronger offline behavior, but consumes device storage and requires explicit size policy). Project Format v1 remains unchanged. No runtime code or database schema was changed in this checkpoint.
