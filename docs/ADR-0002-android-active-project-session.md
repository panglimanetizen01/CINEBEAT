# ADR-0002: Android active project session

- **Status:** Accepted
- **Date:** 2026-12-18
- **Scope:** Android project create/open/rename and active editing-session selection

## Context

Room stores canonical Project Format v1 documents and provides stable project identity and deterministic listing. The Android shell previously had no user-facing project lifecycle or selected-project boundary. The upcoming SAF media picker must attach imported media to an explicitly selected project rather than infer a target.

## Decision

1. Introduce `ProjectLifecycle` as the application-layer boundary for create, list, open/select, and rename operations.
2. Keep Room and `RoomProjectRepository` as the source of truth for project documents and metadata.
3. Persist only the active `projectId` in private Android SharedPreferences. Do not duplicate project documents or editor state in preferences.
4. Create new projects as valid empty Project Format v1 documents with generated IDs, UTC timestamps, zero timeline duration, and empty tracks.
5. Trim project names and enforce the existing 1–80 character Project Format v1 bound. Rename preserves ID and creation timestamp and updates `updatedAt`.
6. Clear a stale active-project preference when the referenced Room record no longer exists.
7. Do not expose project deletion in the initial UI slice. Deletion UI requires a recoverable undo/restore policy; repository deletion remains a separate lower-level capability.

## Consequences

- The Compose presentation layer calls `ProjectLifecycle` and does not own Room transactions.
- The active project survives Activity/process recreation while the project content remains in Room.
- A future SAF picker can require a non-null active project before importing and attaching a project-scoped asset reference.
- SharedPreferences contains a non-sensitive identifier only; no project document or media path is stored there.
- This decision does not define multi-window editing, concurrent project sessions, project deletion UX, backup/restore, or Desktop active-project behavior.

## Validation

Five Android instrumentation tests cover create/persist/select, opening another project, rename metadata preservation, stale selection cleanup, and invalid-name rejection. Exact-commit GitHub Actions results are required before marking these tests PASS.
