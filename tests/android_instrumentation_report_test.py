from __future__ import annotations

import sys
import tempfile
import unittest
import xml.etree.ElementTree as ET
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "scripts" / "ci"))

from verify_android_instrumentation_results import (  # noqa: E402
    InstrumentationValidationError,
    MINIMUM_CLASS_COUNTS,
    validate_results,
)


def write_report(
    directory: Path,
    *,
    failure: bool = False,
    error: bool = False,
    skipped: bool = False,
    omit_last_case: bool = False,
    exit_code: str = "0",
) -> None:
    root = ET.Element("testsuites")
    for classname, count in MINIMUM_CLASS_COUNTS.items():
        suite = ET.SubElement(root, "testsuite", name=classname, tests=str(count))
        for index in range(count):
            if omit_last_case and classname.endswith("AndroidMediaAssetImporterTest") and index == count - 1:
                continue
            testcase = ET.SubElement(
                suite,
                "testcase",
                classname=classname,
                name=f"test_{index}",
            )
            if failure and classname.endswith("AndroidMediaAssetImporterTest") and index == 0:
                ET.SubElement(testcase, "failure", message="simulated test failure")
            if error and classname.endswith("AndroidMediaAssetImporterTest") and index == 0:
                ET.SubElement(testcase, "error", message="simulated test error")
            if skipped and classname.endswith("AndroidMediaAssetImporterTest") and index == 0:
                ET.SubElement(testcase, "skipped")
    directory.mkdir(parents=True, exist_ok=True)
    ET.ElementTree(root).write(
        directory / "TEST-connected.xml",
        encoding="utf-8",
        xml_declaration=True,
    )
    (directory / "test-result-exit-code.txt").write_text(f"{exit_code}\n", encoding="utf-8")


class AndroidInstrumentationReportTest(unittest.TestCase):
    def test_accepts_complete_instrumentation_suite(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            results_dir = Path(temporary)
            write_report(results_dir)
            summary = validate_results(results_dir)
            self.assertEqual(summary["tests"], sum(MINIMUM_CLASS_COUNTS.values()))
            self.assertEqual(summary["failures"], 0)
            self.assertEqual(summary["errors"], 0)
            self.assertEqual(summary["skipped"], 0)

    def test_rejects_instrumentation_process_crash_report(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            results_dir = Path(temporary)
            root = ET.Element("testsuites", tests="1", failures="1")
            suite = ET.SubElement(root, "testsuite", name="android-test", tests="1", failures="1")
            testcase = ET.SubElement(suite, "testcase", classname="android-test", name="testRunFailed")
            ET.SubElement(
                testcase,
                "failure",
                message="Instrumentation run failed due to Process crashed.",
            )
            ET.ElementTree(root).write(
                results_dir / "TEST-crash.xml",
                encoding="utf-8",
                xml_declaration=True,
            )
            (results_dir / "test-result-exit-code.txt").write_text("0\n", encoding="utf-8")
            with self.assertRaises(InstrumentationValidationError):
                validate_results(results_dir)

    def test_rejects_any_junit_failure(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            results_dir = Path(temporary)
            write_report(results_dir, failure=True)
            with self.assertRaises(InstrumentationValidationError):
                validate_results(results_dir)

    def test_rejects_junit_error(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            results_dir = Path(temporary)
            write_report(results_dir, error=True)
            with self.assertRaises(InstrumentationValidationError):
                validate_results(results_dir)

    def test_rejects_skipped_required_test(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            results_dir = Path(temporary)
            write_report(results_dir, skipped=True)
            with self.assertRaises(InstrumentationValidationError):
                validate_results(results_dir)

    def test_rejects_incomplete_required_test_class(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            results_dir = Path(temporary)
            write_report(results_dir, omit_last_case=True)
            with self.assertRaises(InstrumentationValidationError):
                validate_results(results_dir)

    def test_rejects_malformed_junit_xml(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            results_dir = Path(temporary)
            (results_dir / "TEST-malformed.xml").write_text("<testsuites>", encoding="utf-8")
            with self.assertRaises(InstrumentationValidationError):
                validate_results(results_dir)

    def test_rejects_nonzero_instrumentation_exit_code(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            results_dir = Path(temporary)
            write_report(results_dir, exit_code="1")
            with self.assertRaises(InstrumentationValidationError):
                validate_results(results_dir)

    def test_rejects_missing_report(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            with self.assertRaises(InstrumentationValidationError):
                validate_results(Path(temporary))


if __name__ == "__main__":
    unittest.main()
