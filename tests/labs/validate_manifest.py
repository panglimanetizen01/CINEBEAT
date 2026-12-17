#!/usr/bin/env python3
"""Validate the CINEBEAT test-lab inventory and declared entrypoints."""
from __future__ import annotations
import json
from pathlib import Path
import sys

ROOT = Path(__file__).resolve().parents[2]
MANIFEST = ROOT / "tests" / "labs" / "manifest.json"

def main() -> int:
    try:
        data = json.loads(MANIFEST.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError) as exc:
        print(f"FAIL: cannot load lab manifest: {exc}", file=sys.stderr)
        return 1
    errors: list[str] = []
    if data.get("version") != 1:
        errors.append("manifest version must be 1")
    labs = data.get("labs")
    if not isinstance(labs, list) or not labs:
        errors.append("labs must be a non-empty array")
        labs = []
    seen_ids: set[str] = set()
    seen_slugs: set[str] = set()
    for lab in labs:
        if not isinstance(lab, dict):
            errors.append("lab entry must be an object")
            continue
        lab_id, slug, status = lab.get("id"), lab.get("slug"), lab.get("status")
        if not isinstance(lab_id, str) or not lab_id or lab_id in seen_ids:
            errors.append(f"invalid or duplicate lab id: {lab_id!r}")
            continue
        seen_ids.add(lab_id)
        if not isinstance(slug, str) or not slug or slug in {".", ".."} or "/" in slug or "\\" in slug or slug in seen_slugs:
            errors.append(f"{lab_id}: invalid or duplicate slug")
            continue
        seen_slugs.add(slug)
        directory = ROOT / "tests" / "labs" / slug
        if not directory.is_dir():
            errors.append(f"{lab_id}: missing lab directory tests/labs/{slug}")
        if not (directory / "README.md").is_file():
            errors.append(f"{lab_id}: missing lab README")
        entrypoints = lab.get("entrypoints")
        if not isinstance(entrypoints, list):
            errors.append(f"{lab_id}: entrypoints must be an array")
            continue
        if status not in {"partial", "scaffolded"}:
            errors.append(f"{lab_id}: invalid status {status!r}")
        if status == "partial" and not entrypoints:
            errors.append(f"{lab_id}: partial lab must declare entrypoints")
        if status == "scaffolded" and entrypoints:
            errors.append(f"{lab_id}: scaffolded lab cannot claim product test entrypoints")
        for relative in entrypoints:
            if not isinstance(relative, str) or not relative or Path(relative).is_absolute() or ".." in Path(relative).parts:
                errors.append(f"{lab_id}: unsafe entrypoint path {relative!r}")
            elif not (ROOT / relative).is_file():
                errors.append(f"{lab_id}: entrypoint missing: {relative}")
    if errors:
        for error in errors:
            print(f"FAIL: {error}", file=sys.stderr)
        return 1
    partial = sum(item["status"] == "partial" for item in labs)
    scaffolded = sum(item["status"] == "scaffolded" for item in labs)
    print(f"PASS: {len(labs)} labs validated ({partial} partial, {scaffolded} scaffolded).")
    return 0

if __name__ == "__main__":
    raise SystemExit(main())
