#!/usr/bin/env python3
"""Reject mutable third-party GitHub Actions references in repository workflows."""

from __future__ import annotations

import re
import sys
from pathlib import Path

USES_PATTERN = re.compile(r"^\s*(?:-\s*)?uses:\s*([^\s#]+)")
FULL_SHA_PATTERN = re.compile(r"^.+@([0-9a-f]{40})$")


def validate_workflows(workflow_dir: Path) -> list[str]:
    errors: list[str] = []
    workflows = sorted((*workflow_dir.glob("*.yml"), *workflow_dir.glob("*.yaml")))
    if not workflows:
        return [f"{workflow_dir}: no workflow files found"]

    for workflow in workflows:
        for line_number, line in enumerate(
            workflow.read_text(encoding="utf-8").splitlines(), start=1
        ):
            match = USES_PATTERN.match(line)
            if match is None:
                continue

            reference = match.group(1)
            if reference.startswith("./"):
                continue
            if FULL_SHA_PATTERN.fullmatch(reference) is None:
                errors.append(
                    f"{workflow}:{line_number}: external action must use a full "
                    f"40-character lowercase commit SHA, found {reference!r}"
                )

    return errors


def main() -> int:
    workflow_dir = Path(__file__).resolve().parents[2] / ".github" / "workflows"
    errors = validate_workflows(workflow_dir)
    if errors:
        print("\n".join(errors), file=sys.stderr)
        return 1

    print(f"Validated immutable action references in {workflow_dir}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
