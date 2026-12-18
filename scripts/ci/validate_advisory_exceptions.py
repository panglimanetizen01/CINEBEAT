#!/usr/bin/env python3
"""Validate temporary dependency-advisory exception records.

This validator checks record integrity and expiry only. It never suppresses or
waives npm audit or any other dependency scanner.
"""
from __future__ import annotations
import json
import sys
from datetime import date, timedelta
from pathlib import Path
from urllib.parse import urlsplit

ROOT = Path(__file__).resolve().parents[2]
REGISTRY = ROOT / "security" / "advisory-exceptions.json"
ALLOWED_TOP_LEVEL = {"version", "exceptions"}
ALLOWED_FIELDS = {
    "id", "ecosystem", "package", "advisory_id", "severity", "status",
    "justification", "owner", "reviewer", "issue_url",
    "compensating_controls", "created_at", "reviewed_at", "expires_at",
    "revoked_at",
}
ECOSYSTEMS = {"npm", "gradle", "maven", "github-actions", "cmake", "other"}
SEVERITIES = {"critical", "high", "moderate", "low"}
STATUSES = {"proposed", "approved", "expired", "revoked"}
MAX_APPROVAL_DAYS = 30


def _required_text(record: dict, field: str, label: str, errors: list[str]) -> str | None:
    value = record.get(field)
    if not isinstance(value, str) or not value.strip():
        errors.append(f"{label}: {field} must be a non-empty string")
        return None
    return value.strip()


def _optional_date(record: dict, field: str, label: str, errors: list[str]) -> date | None:
    value = record.get(field)
    if value is None:
        return None
    if not isinstance(value, str):
        errors.append(f"{label}: {field} must be an ISO date string")
        return None
    try:
        parsed = date.fromisoformat(value)
    except ValueError:
        errors.append(f"{label}: {field} must use YYYY-MM-DD")
        return None
    if parsed.isoformat() != value:
        errors.append(f"{label}: {field} must use canonical YYYY-MM-DD")
        return None
    return parsed


def validate_registry(data: object, today: date | None = None) -> list[str]:
    """Return validation errors; an empty registry is valid."""
    current_date = today or date.today()
    errors: list[str] = []
    if not isinstance(data, dict):
        return ["registry must be a JSON object"]
    unknown_top = set(data) - ALLOWED_TOP_LEVEL
    if unknown_top:
        errors.append(f"registry contains unknown fields: {', '.join(sorted(unknown_top))}")
    if type(data.get("version")) is not int or data.get("version") != 1:
        errors.append("registry version must be 1")
    entries = data.get("exceptions")
    if not isinstance(entries, list):
        errors.append("exceptions must be an array")
        return errors

    seen_ids: set[str] = set()
    for index, record in enumerate(entries):
        label = f"exceptions[{index}]"
        if not isinstance(record, dict):
            errors.append(f"{label} must be an object")
            continue
        unknown = set(record) - ALLOWED_FIELDS
        if unknown:
            errors.append(f"{label} contains unknown fields: {', '.join(sorted(unknown))}")

        exception_id = _required_text(record, "id", label, errors)
        if exception_id:
            if exception_id in seen_ids:
                errors.append(f"{label}: duplicate id {exception_id!r}")
            seen_ids.add(exception_id)

        ecosystem = _required_text(record, "ecosystem", label, errors)
        if ecosystem and ecosystem not in ECOSYSTEMS:
            errors.append(f"{label}: unsupported ecosystem {ecosystem!r}")
        for field in ("package", "advisory_id", "justification", "owner", "compensating_controls"):
            _required_text(record, field, label, errors)

        severity = _required_text(record, "severity", label, errors)
        if severity and severity not in SEVERITIES:
            errors.append(f"{label}: unsupported severity {severity!r}")
        status = _required_text(record, "status", label, errors)
        if status and status not in STATUSES:
            errors.append(f"{label}: unsupported status {status!r}")

        issue_url = _required_text(record, "issue_url", label, errors)
        if issue_url:
            parsed_url = urlsplit(issue_url)
            if parsed_url.scheme != "https" or not parsed_url.netloc:
                errors.append(f"{label}: issue_url must be an absolute HTTPS URL")

        if "created_at" not in record:
            errors.append(f"{label}: created_at is required")
        created_at = _optional_date(record, "created_at", label, errors)
        if created_at and created_at > current_date:
            errors.append(f"{label}: created_at cannot be in the future")
        reviewer = record.get("reviewer")
        reviewed_at = _optional_date(record, "reviewed_at", label, errors)
        expires_at = _optional_date(record, "expires_at", label, errors)
        revoked_at = _optional_date(record, "revoked_at", label, errors)
        owner = record.get("owner")

        if status == "proposed":
            if any(field in record for field in ("reviewer", "reviewed_at", "expires_at", "revoked_at")):
                errors.append(f"{label}: proposed records cannot contain approval or revocation fields")
            continue

        if status in {"approved", "expired", "revoked"}:
            if not isinstance(reviewer, str) or not reviewer.strip():
                errors.append(f"{label}: {status} records require reviewer")
            elif isinstance(owner, str) and reviewer.strip().casefold() == owner.strip().casefold():
                errors.append(f"{label}: reviewer must be independent from owner")
            if reviewed_at is None:
                errors.append(f"{label}: {status} records require reviewed_at")
            if expires_at is None:
                errors.append(f"{label}: {status} records require expires_at")
            if created_at and reviewed_at and reviewed_at < created_at:
                errors.append(f"{label}: reviewed_at cannot precede created_at")
            if reviewed_at and reviewed_at > current_date:
                errors.append(f"{label}: reviewed_at cannot be in the future")
            if reviewed_at and expires_at and expires_at <= reviewed_at:
                errors.append(f"{label}: expires_at must be later than reviewed_at")
            if reviewed_at and expires_at and expires_at > reviewed_at + timedelta(days=MAX_APPROVAL_DAYS):
                errors.append(f"{label}: approval expiry cannot exceed {MAX_APPROVAL_DAYS} days")

        if status == "approved" and expires_at and expires_at <= current_date:
            errors.append(f"{label}: approved exception is expired; change status to expired")
        if status == "expired":
            if expires_at and expires_at > current_date:
                errors.append(f"{label}: expired status requires expires_at on or before today")
            if revoked_at:
                errors.append(f"{label}: expired records cannot contain revoked_at")
        if status == "revoked":
            if revoked_at is None:
                errors.append(f"{label}: revoked records require revoked_at")
            elif reviewed_at and revoked_at < reviewed_at:
                errors.append(f"{label}: revoked_at cannot precede reviewed_at")
            elif revoked_at > current_date:
                errors.append(f"{label}: revoked_at cannot be in the future")
    return errors


def main() -> int:
    try:
        data = json.loads(REGISTRY.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError) as exc:
        print(f"FAIL: cannot load advisory exception registry: {exc}", file=sys.stderr)
        return 1
    errors = validate_registry(data)
    if errors:
        for error in errors:
            print(f"FAIL: {error}", file=sys.stderr)
        return 1
    print(f"PASS: validated {len(data['exceptions'])} advisory exception record(s); no audit findings are waived.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
