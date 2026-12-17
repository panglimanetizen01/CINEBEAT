# Engineering Quality Gates

## Required workflow

Every change follows:

1. **DIAGNOSIS** — inspect current code, dependencies, platform constraints, and failure modes.
2. **PATCH** — make the smallest coherent change with explicit boundaries.
3. **TEST** — run focused unit/integration checks and relevant static analysis.
4. **VERIFY** — inspect the final diff, confirm behavior, and report exact evidence.

Never report a command as passed unless it was executed and its result inspected. Use **NOT_RUN** for checks that have not been executed.

## Twelve testing labs

The detailed test matrix and fixtures will be added as the corresponding subsystems become executable. The intended coverage is:

1. Repository/build reproducibility and dependency integrity.
2. Project schema validation, migration, and round-trip compatibility.
3. Database persistence, transaction behavior, and recovery.
4. Media import, permissions, malformed metadata, and unsupported formats.
5. Playback lifecycle, interruptions, and resource cleanup.
6. DSP correctness: waveform, BPM, beats, sections, and dynamics.
7. Timeline editing, ordering, trim boundaries, and undo/redo.
8. Lyrics timing, manual correction, and optional ASR behavior.
9. Template, transition, effect, and color parameter validation.
10. Render output integrity, codec/resolution capability, and cancellation.
11. Offline operation, low-storage behavior, memory pressure, and crash recovery.
12. Security, accessibility, performance, and cross-platform project compatibility.

Each lab must define test inputs, expected outcomes, supported environments, pass/fail criteria, and retained evidence before being marked complete.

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
