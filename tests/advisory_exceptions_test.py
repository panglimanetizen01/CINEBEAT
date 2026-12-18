"""Tests for the dependency advisory exception registry validator."""
from __future__ import annotations
import unittest
from datetime import date
from scripts.ci.validate_advisory_exceptions import validate_registry

TODAY = date(2026, 12, 18)


def approved_record(**overrides):
    record = {
        "id": "ADV-0001", "ecosystem": "npm", "package": "example-package",
        "advisory_id": "GHSA-aaaa-bbbb-cccc", "severity": "high", "status": "approved",
        "justification": "Temporary compatibility hold while upstream fix is evaluated.",
        "owner": "maintainer-a", "reviewer": "maintainer-b",
        "issue_url": "https://github.com/panglimanetizen01/CINEBEAT/issues/123",
        "compensating_controls": "Package is not exposed to untrusted input in the affected code path.",
        "created_at": "2026-12-01", "reviewed_at": "2026-12-10", "expires_at": "2026-12-25",
    }
    record.update(overrides)
    return record


class AdvisoryExceptionRegistryTest(unittest.TestCase):
    def test_empty_registry_is_valid(self):
        self.assertEqual([], validate_registry({"version": 1, "exceptions": []}, TODAY))

    def test_valid_approved_record_is_valid(self):
        self.assertEqual([], validate_registry({"version": 1, "exceptions": [approved_record()]}, TODAY))

    def test_proposed_record_does_not_require_approval_fields(self):
        record = approved_record(status="proposed")
        for field in ("reviewer", "reviewed_at", "expires_at"):
            record.pop(field)
        self.assertEqual([], validate_registry({"version": 1, "exceptions": [record]}, TODAY))

    def test_boolean_version_is_rejected(self):
        errors = validate_registry({"version": True, "exceptions": []}, TODAY)
        self.assertTrue(any("version must be 1" in error for error in errors))

    def test_created_at_is_required(self):
        record = approved_record()
        record.pop("created_at")
        errors = validate_registry({"version": 1, "exceptions": [record]}, TODAY)
        self.assertTrue(any("created_at is required" in error for error in errors))

    def test_expiry_must_follow_review_date(self):
        errors = validate_registry(
            {"version": 1, "exceptions": [approved_record(expires_at="2026-12-10")]},
            TODAY,
        )
        self.assertTrue(any("later than reviewed_at" in error for error in errors))

    def test_proposed_record_rejects_empty_approval_fields(self):
        record = approved_record(status="proposed")
        for field in ("reviewed_at", "expires_at"):
            record.pop(field)
        record["reviewer"] = ""
        errors = validate_registry({"version": 1, "exceptions": [record]}, TODAY)
        self.assertTrue(any("cannot contain approval" in error for error in errors))

    def test_approval_cannot_exceed_thirty_days(self):
        errors = validate_registry({"version": 1, "exceptions": [approved_record(expires_at="2027-01-15")]}, TODAY)
        self.assertTrue(any("cannot exceed 30 days" in error for error in errors))

    def test_expired_approval_must_be_marked_expired(self):
        errors = validate_registry({"version": 1, "exceptions": [approved_record(expires_at="2026-12-17")]}, TODAY)
        self.assertTrue(any("change status to expired" in error for error in errors))

    def test_expired_record_requires_expiry_on_or_before_today(self):
        errors = validate_registry({"version": 1, "exceptions": [approved_record(status="expired")]}, TODAY)
        self.assertTrue(any("on or before today" in error for error in errors))

    def test_reviewer_must_be_independent(self):
        errors = validate_registry({"version": 1, "exceptions": [approved_record(reviewer="maintainer-a")]}, TODAY)
        self.assertTrue(any("independent from owner" in error for error in errors))

    def test_duplicate_exception_ids_are_rejected(self):
        record = approved_record()
        errors = validate_registry({"version": 1, "exceptions": [record, dict(record)]}, TODAY)
        self.assertTrue(any("duplicate id" in error for error in errors))

    def test_non_https_issue_links_are_rejected(self):
        errors = validate_registry({"version": 1, "exceptions": [approved_record(issue_url="http://example.com/issue")]}, TODAY)
        self.assertTrue(any("absolute HTTPS URL" in error for error in errors))

    def test_revoked_record_requires_valid_revocation_date(self):
        record = approved_record(status="revoked", expires_at="2026-12-25", revoked_at="2026-12-17")
        self.assertEqual([], validate_registry({"version": 1, "exceptions": [record]}, TODAY))


if __name__ == "__main__":
    unittest.main()
