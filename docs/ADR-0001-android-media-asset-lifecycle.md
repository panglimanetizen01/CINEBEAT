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
5. Persist registry state and the chosen storage locator; reconcile the project-scoped asset reference.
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

Strategy B is approved. The implementation provides bounded streaming, SAF metadata access, atomic app-private file storage, Room v2 registry/reference tables, project-save/delete reconciliation, importer orchestration, startup cleanup recovery, and the initial Compose SAF picker. Room v2 media records and project-scoped links, a non-destructive v1-to-v2 migration, transactional reference reconciliation, and retryable cleanup are implemented in source. The importer now decodes the selected audio track through output EOS, requires input EOS plus non-empty decoded payload, and fails closed after a five-minute wall-clock deadline. `ProjectAudioImportCoordinator` stages/restores the project audio reference and persists decoded metadata. Historical GitHub Actions run #242 validates the earlier Room/importer baseline only. Run #249 attempt 2 on its earlier SHA booted the emulator but failed during JUnit test-class initialization because `successfulImportCreatesProjectReferenceAndPersistsDecodedMetadata()` returned a Boolean rather than `void`; the test method was corrected to return Unit in commit `f60e89fa4d9d64d3cb0f9725de64355f3c7067f1`. Exact-commit CI for the corrected test and full-stream decoder remains pending. Instrumentation source now includes valid AAC/M4A decode-through-EOS, truncated-container rejection, and injected timeout cases. Exact-commit execution, hostile-media corpus, manual provider/device validation, and low-storage/process-death recovery remain open. An unregistered file is never a usable project asset.
