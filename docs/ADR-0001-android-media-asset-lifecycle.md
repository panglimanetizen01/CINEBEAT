# ADR-0001 — Android media asset lifecycle

- **Status:** ACCEPTED — strategy B (copy into app-private storage)
- **Date:** 2026-12-18
- **Scope:** Android LAB-04 media import; no Project Format v1 change is proposed.

## Context

Project Format v1 stores opaque `assetId` references in `audio.assetId` and timeline clip `assetId` fields. It does not define platform URIs, local filesystem paths, or binary payload storage. Android Room v2 stores project records, app-private media registry metadata, and project-scoped asset links. The media import path copies selected content into app-private storage and probes actual encoded media through the platform decoder.

The product architecture defines CINEBEAT as offline-first. The Android app must not serialize provider-specific URIs or binary media into the portable project document.

## Invariants

1. Project Format v1 remains unchanged; `assetId` stays opaque and platform-neutral.
2. Asset IDs are treated as project-scoped unless the contract explicitly guarantees global uniqueness. Current schema does not make that guarantee.
3. Android content URIs, permission grants, decoder state, and local storage locations stay in Android's data layer.
4. A project may contain unresolved asset references after interchange; parsing a valid project must not require that the current device already owns every referenced asset.
5. A media record or its app-private file must not be deleted while any project reference still uses it.
6. Project deletion and reference reconciliation must be transactional in Room. File deletion is an external side effect and requires durable retryable cleanup state.
7. Metadata is untrusted. Declared MIME type and provider-reported size are not proof of encoded format or safe decoder behavior.
8. No arbitrary product-wide file-size ceiling may be introduced. Any limit must be an explicit product/configuration input and enforced while streaming, not only from metadata.
9. Room schema changes require a non-destructive migration from v1, exported schema history, and migration instrumentation tests.

## Decision

Strategy B is approved: copy user-selected media into app-private internal storage. SAF is the user-authorized input boundary only; no persisted URI grant is retained after a successful copy. A file is not a usable asset until decoder validation and durable registry/link commit succeed.

## Rejected alternative

Retaining a SAF URI was rejected for the offline-first import path because it leaves playback dependent on the provider and source document remaining available.

## Selected storage strategy — B: app-private copy

- Use SAF only to obtain user-authorized input, then copy bytes to app-private storage with bounded streaming.
- Store an internal asset ID, app-private relative location, measured byte count, validated media metadata, and import state.
- Do not persist the source URI grant; close the source stream after the private copy completes.
- Advantages: predictable offline access and no long-lived dependency on the original provider URI.
- Risks: duplicates user data, consumes app storage, requires explicit storage/size policy, and requires robust cleanup/recovery for partial copies.

## Proposed data model (independent of the chosen byte-storage strategy)

- `media_assets`: internal asset record, storage locator, measured size, metadata, import/validation state, and cleanup state. The locator is platform-specific and must never enter Project Format JSON.
- `project_asset_links`: `(projectId, projectAssetId)` mapped to an internal media asset record when resolved. The composite project-scoped key avoids assuming global uniqueness of `assetId`. Unresolved references remain representable.
- Project save/replacement derives the distinct referenced IDs from `audio.assetId` and all timeline clip `assetId` values, then reconciles links in the same Room transaction as the project document write.
- Project deletion cascades its links. An asset becomes eligible for cleanup only when no link references it.
- External cleanup uses a durable pending state: mark pending in Room, perform file/grant cleanup outside the transaction, then remove the registry row. Startup recovery retries pending cleanup. Never release a grant or delete bytes based only on an in-memory reference count.

The Room v2 entity fields, foreign-key actions, and transaction APIs are implemented in `android/app/src/main/java/com/cinebeat/android/data/persistence/`. The exported schema v2 is committed, and GitHub Actions run #242 on exact HEAD `698fdcc5fdf535e8da5811099bee325265afc61a` passed `migrationFromV1PreservesProjectRowsAndCanonicalJson`; the generated schema artifact is byte-identical to the committed v2 JSON.

## Android import and validation flow

1. User explicitly selects an audio document through the Storage Access Framework.
2. Query display name, MIME type, and optional size; treat all provider metadata as untrusted. Android documentation notes that size may be unknown for remote documents.
3. Apply the existing allowlist/name/URI policy. If unknown sizes are supported, enforce the configured ceiling by counting bytes during bounded streaming; do not trust the metadata size.
4. Validate actual encoded media using a decoder/parser boundary. A successful metadata check alone must never mark an asset playable.
5. Persist the registry row as READY but unlinked. The project document and project-scoped media link are committed together afterward by `RoomProjectRepository.replaceAudioIfUnchanged`.
6. Recover incomplete local copies and pending file cleanup explicitly. Do not silently drop project asset references.

## Test requirements

- Room v1-to-v2 migration preserves every project row and canonical JSON byte-for-byte (or semantically, if canonicalization is explicitly required).
- Multiple projects may use the same textual `assetId` without collision.
- Multiple clips referencing one asset create one distinct project asset link.
- Saving a project removes stale links and adds new links transactionally.
- Deleting one project does not release/delete an asset still referenced by another project.
- Last-reference deletion marks cleanup pending; simulated crashes at each cleanup boundary are recoverable and idempotent.
- Provider exceptions, unknown provider size, over-limit streaming, malformed media, truncated input, decoder resource limits, low-storage failures, and interrupted copies fail safely.
- Partial files and unregistered orphan files are recoverable and never appear as project assets.
- No media bytes, SAF URI, or Android path appear in Project Format v1 JSON.
- Desktop remains platform-neutral; its asset adapter and project handoff are separate follow-up work.

## Implementation progress

Strategy B is approved. The implementation provides bounded streaming, SAF metadata access, atomic app-private file storage, Room v2 registry/reference tables, project-save/delete reconciliation, importer orchestration, startup cleanup recovery, and the initial Compose SAF picker. The importer now produces a READY-but-unlinked media record; a compare-and-swap Room transaction writes the project document and attaches the media link together, preserving unrelated concurrent project edits and rejecting a concurrent audio replacement. Startup recovery removes READY-but-unlinked assets from a prior process while respecting a process-start cutoff. GitHub Actions #439 passed 5/5 jobs and CircleCI passed 6/6 contexts on exact documentation commit `e0f73d2b99b6a456ad9f55dc2c814f1f2aa0edcb`. The inspected Android JUnit artifact records 42/42 JVM tests and 50/50 API 36 instrumentation tests, 92/92 total with zero failures, errors, or skips. `AppPrivateMediaStoreTest.realFilesystemEnospcRemovesTemporaryAndFinalFiles` executed and passed on the bounded 2 GiB emulator filesystem. Abrupt OS process-kill recovery and physical SAF provider/device validation remain open. An unregistered or unlinked file is never a usable project asset.


## Exact-HEAD verification — LAB-04 and Phase 1 gate checkpoint — 2026-12-18

- Verified branch: `work/cinebeat-foundation`; exact HEAD: `1f12470d6501296fbbeb61c6bb968e5015207d56`.
- GitHub Actions run [#50336987972](https://github.com/panglimanetizen01/CINEBEAT/actions/runs/50336987972) completed SUCCESS, 5/5 jobs: Android debug build/unit tests, test-lab inventory, Desktop typecheck/production build, Publishing Contract v1, and Native DSP.
- CircleCI status contexts reported through GitHub: 6/6 SUCCESS on the same exact SHA (publishing-contract, test-lab-catalog, desktop, native-audio, android, project-interchange-verify). CircleCI job logs were not independently inspected.
- Downloaded and inspected Android JUnit artifact 17245347282: JVM unit tests 42/42 and API 36 connected instrumentation tests 54/54; zero failures, errors, or skipped tests. Instrumentation includes Room project/media lifecycle, full-track decoder fixtures, six-format malformed/truncated/zeroed media checks, bounded storage, cleanup, cancellation, and actual worker-process-kill recovery cases.
- The Android and Desktop build/test jobs passed on this SHA. This checkpoint does not add evidence of physical Android hardware/SAF-provider behavior. The inspected JUnit archive is the Android report artifact; no claim is made here that the latest SBOM artifact contents were re-inspected.
- Local Gradle remains NOT_RUN. No PR, merge, release, force-push, or default-branch modification.

Phase 1 remains ACTIVE / BLOCKED; LAB-04 remains PARTIAL. The remaining mandatory blockers are physical Android SAF/provider/device validation and broader adversarial cross-format fuzzing plus cleanup/resource-boundary coverage. Desktop media import/decoding is not part of the currently implemented Desktop companion scope described by the architecture; do not silently treat the current file-picker shell as a completed media lifecycle or start Phase 2. Phases 2–5 remain LOCKED.


## Desktop companion implementation

The Desktop companion now persists Project Format v1 documents and project-scoped media Blobs in IndexedDB. The browser Web Audio decoder validates the selected file before persistence. The Blob and project document update commit in one IndexedDB read-write transaction; replaced unreferenced assets are deleted in the same transaction. The UI restores the latest project after reload and creates/revokes an object URL for audio preview.

Desktop resource policy is explicit and separate from Android: 50 MiB maximum encoded file size, 10-minute maximum decoded duration, and 40 million decoded channel-samples. The browser decoder must successfully decode the file; MIME and file-name declarations alone are not accepted as proof. This is not a guarantee of codec parity across browsers. Browser runtime matrix, IndexedDB quota/eviction behavior, and physical Android SAF/provider/device validation remain open. The Desktop tests include decoder-policy cases and an IndexedDB lifecycle test double; exact-HEAD CI evidence is pending.


## Desktop media lifecycle — current implementation status

The previous file-picker-only Desktop gap is resolved in source: IndexedDB project documents, Blob-backed project-scoped media, full-file Web Audio decode validation, atomic project/asset persistence, replaced-asset cleanup, saved-project selection, reload restoration, and local audio preview are implemented. Desktop CI on source SHA `33bb98f967313cdf49c61945c58be95e90456903` passed 58/58 Node tests, TypeScript build, and Vite production build. The Node persistence suite uses an in-memory IndexedDB test double; it does not replace real-browser IndexedDB quota/eviction and codec-matrix testing. Desktop-specific policy remains 50 MiB encoded, 10 minutes decoded duration, and 40 million decoded channel-samples.


## Android SAF DocumentsProvider boundary tests — IMPLEMENTED, exact-HEAD validation pending

A test-only Android `DocumentsProvider` is registered in the `androidTest` manifest with the platform-required `android.permission.MANAGE_DOCUMENTS` provider protection and document-provider metadata. Instrumentation tests grant narrow read access to a generated document URI and exercise the actual `ContentResolver` path consumed by `AndroidMediaAssetImporter`.

The tests cover: normal document metadata and byte-for-byte copy into app-private storage; provider-reported unknown size with a stream exactly at the configured byte ceiling; and an oversized provider stream that must fail while leaving neither a temporary `.part` file nor a final `.media` file. This validates a DocumentsProvider implementation and the import boundary on the API 36 emulator. It does not automate the system `ACTION_OPEN_DOCUMENT` chooser, nor does it replace physical-device validation against OEM, removable-storage, and cloud providers. Exact-HEAD CI is pending.


## Desktop multi-project lifecycle tests

The Desktop project store now has explicit tests for multiple independently addressable projects and rejection of blank or overlong project names. The UI clears prior-project media state when creating a new project, supports selecting saved projects, and restores the latest updated project on reload. The source commit containing these two additional tests is `f6ff4584c9aa9dbc1aaa709d0c85f99f5e75f26d`; exact-HEAD CI remains pending.


## Chromium browser integration — IMPLEMENTED, exact-HEAD CI pending

The Desktop CI job now runs `tests/desktop_browser_smoke_test.mjs` after the Node unit suite. It launches headless Chromium against the Vite development server, constructs a valid PCM WAV in the browser, and exercises the actual Web Audio decoder plus native IndexedDB implementation. The smoke test creates a project, imports and persists a Blob, replaces the audio and verifies old-asset cleanup, reloads the browser page, then verifies the project and replacement Blob remain readable. No IndexedDB test double is used in this browser smoke test.

This establishes a Chromium runtime smoke only. It does not yet establish Firefox/Safari codec parity, browser storage quota/eviction behavior, or physical Android SAF compatibility. Exact-HEAD CI is pending.


## Exact-HEAD verification — 37ef81a45e1e289913b8081f72f7977b47c4b9ce — 2026-12-19

- Exact-HEAD verification — 37ef81a45e1e289913b8081f72f7977b47c4b9ce (2026-12-19): GitHub Actions run #50450487794 completed SUCCESS (5/5 jobs). Android debug build and JVM tests passed; inspected artifact 17294651393 confirms JVM 42/42 across six suites and API 36 connected instrumentation 58/58 across seven suites, zero failures/errors/skips, instrumentation exit code 0, and strict JUnit verifier SUCCESS. AndroidMediaAssetImporterTest passed all 3 DocumentsProvider ContentResolver cases; AppPrivateMediaStoreTest passed actual bounded-filesystem ENOSPC cleanup; MediaProcessKillRecoveryTest passed actual worker-process-kill recovery; AndroidAudioDecoderValidatorTest passed 10 cases. Emulator logcat contains zero CINEBEAT FATAL EXCEPTION or CINEBEAT ANR markers. Desktop job passed 65/65 Node tests, TypeScript and Vite production build, Chromium 159.0.8154.58 IndexedDB/Blob import, replacement cleanup and reload restoration (8,864 bytes, 100 ms); real 64 MiB profile quota test returned STORAGE_QUOTA for a 42,000,044-byte WAV and preserved null project audio, zero timeline tracks, and zero project-scoped assets. Native DSP CTest 1/1 passed; Publishing Contract Python tests 44/44 passed; Test Lab Catalog passed; Android/Desktop interchange passed. Android SBOM CycloneDX 1.6 has 272 components/273 dependency records; Desktop SBOM CycloneDX 1.5 has 27 components/28 dependency records; no missing component versions. CircleCI exact-SHA contexts are 6/6 SUCCESS. This evidence does NOT close physical Android system ACTION_OPEN_DOCUMENT and OEM/cloud/removable-storage provider/device matrix, browser eviction policy, or Firefox/Safari codec/runtime parity. LAB-04 remains PARTIAL; Phase 1 ACTIVE/BLOCKED; Phases 2–5 LOCKED. Local Gradle NOT_RUN.
- The latest desktop persistence activation correction is verified on this exact SHA: `navigator.storage.persist()` is invoked synchronously from the initiating project-create/audio-import action. Chromium returned `denied` in headless CI, and the app correctly kept local import/reload functional while displaying the eviction warning. This is a denied-path verification, not proof of a persistent grant.
- Do not promote LAB-04 based solely on CI: real physical Android system-picker/provider coverage and the browser runtime/eviction matrix remain mandatory.
