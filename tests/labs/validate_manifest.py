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
    plan = data.get("masterExecutionPlan")
    if not isinstance(plan, dict):
        errors.append("masterExecutionPlan must be an object")
    else:
        phases = plan.get("phases")
        if not isinstance(phases, list) or not phases:
            errors.append("masterExecutionPlan.phases must be a non-empty array")
        else:
            phase1 = next((item for item in phases if isinstance(item, dict) and item.get("id") == 1), None)
            if phase1 is None:
                errors.append("masterExecutionPlan must define Phase 1")
            else:
                required_labs = phase1.get("requiredLabs")
                if not isinstance(required_labs, list) or not required_labs:
                    errors.append("Phase 1 requiredLabs must be a non-empty array")
                else:
                    lab_by_id = {item.get("id"): item for item in labs if isinstance(item, dict) and isinstance(item.get("id"), str)}
                    allowed_acceptance = {"NOT_STARTED", "IMPLEMENTED_NOT_VERIFIED", "NOT_RUN", "BLOCKED", "PARTIAL", "VERIFIED"}
                    for required_id in required_labs:
                        required_lab = lab_by_id.get(required_id)
                        if required_lab is None:
                            errors.append(f"Phase 1 references missing lab {required_id!r}")
                        elif required_lab.get("phase1AcceptanceStatus") not in allowed_acceptance:
                            errors.append(f"{required_id}: invalid or missing phase1AcceptanceStatus")
                    gate_passed = plan.get("phase1GateStatus") == "TUNTAS"
                    all_verified = all(lab_by_id.get(required_id, {}).get("phase1AcceptanceStatus") == "VERIFIED" for required_id in required_labs)
                    if gate_passed and not all_verified:
                        errors.append("Phase 1 cannot be TUNTAS until every required lab is VERIFIED")
                    if gate_passed and phase1.get("status") != "TUNTAS":
                        errors.append("Phase 1 status must be TUNTAS when phase1GateStatus is TUNTAS")
                    if not gate_passed:
                        if phase1.get("status") != "ACTIVE":
                            errors.append("Phase 1 must remain ACTIVE until its gate is TUNTAS")
                        for later in phases:
                            if isinstance(later, dict) and later.get("id", 1) > 1 and later.get("status") != "LOCKED":
                                errors.append(f"Phase {later.get('id')} must remain LOCKED until Phase 1 gate is TUNTAS")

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
