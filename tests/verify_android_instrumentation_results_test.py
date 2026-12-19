from __future__ import annotations

import tempfile
import unittest
import xml.etree.ElementTree as ET
from pathlib import Path

from scripts.ci.verify_android_instrumentation_results import (
    InstrumentationValidationError,
    MINIMUM_CLASS_COUNTS,
    MINIMUM_TEST_COUNT,
    validate_results,
)


class VerifyAndroidInstrumentationResultsTest(unittest.TestCase):
    def write_report(self, directory: Path, *, failure: bool = False, error: bool = False, skipped: bool = False) -> None:
        root = ET.Element("testsuites")
        suite = ET.SubElement(root, "testsuite", name="connectedDebugAndroidTest")
        for classname, count in MINIMUM_CLASS_COUNTS.items():
            for index in range(count):
                testcase = ET.SubElement(
                    suite,
                    "testcase",
                    classname=classname,
                    name=f"test_{index}",
                )
                if failure and index == 0 and classname == next(iter(MINIMUM_CLASS_COUNTS)):
                    ET.SubElement(testcase, "failure", message="assertion failed")
                if error and index == 0 and classname == next(iter(MINIMUM_CLASS_COUNTS)):
                    ET.SubElement(testcase, "error", message="runtime error")
                if skipped and index == 0 and classname == next(iter(MINIMUM_CLASS_COUNTS)):
                    ET.SubElement(testcase, "skipped", message="not executed")
        ET.ElementTree(root).write(directory / "TEST-connected.xml", encoding="utf-8", xml_declaration=True)

    def test_accepts_complete_zero_failure_instrumentation_report(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            directory = Path(temporary)
            self.write_report(directory)
            result = validate_results(directory)

        self.assertEqual(MINIMUM_TEST_COUNT, result["tests"])
        self.assertEqual(0, result["failures"])
        self.assertEqual(0, result["errors"])
        self.assertEqual(0, result["skipped"])

    def test_rejects_missing_instrumentation_report(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            with self.assertRaisesRegex(InstrumentationValidationError, "No Android instrumentation JUnit XML"):
                validate_results(Path(temporary))

    def test_rejects_incomplete_required_test_class(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            directory = Path(temporary)
            self.write_report(directory)
            report = directory / "TEST-connected.xml"
            content = report.read_text(encoding="utf-8")
            content = content.replace('classname="com.cinebeat.android.media.AndroidMediaAssetImporterTest"', 'classname="removed.AndroidMediaAssetImporterTest"')
            report.write_text(content, encoding="utf-8")

            with self.assertRaisesRegex(InstrumentationValidationError, "Required test classes"):
                validate_results(directory)

    def test_rejects_failure_error_and_skipped_cases(self) -> None:
        for kind in ("failure", "error", "skipped"):
            with self.subTest(kind=kind), tempfile.TemporaryDirectory() as temporary:
                directory = Path(temporary)
                self.write_report(
                    directory,
                    failure=kind == "failure",
                    error=kind == "error",
                    skipped=kind == "skipped",
                )
                with self.assertRaises(InstrumentationValidationError):
                    validate_results(directory)

    def test_rejects_nonzero_instrumentation_exit_code(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            directory = Path(temporary)
            (directory / "test-result-exit-code.txt").write_text("1\n", encoding="utf-8")
            with self.assertRaisesRegex(InstrumentationValidationError, "exit code 1"):
                validate_results(directory)

    def test_rejects_malformed_junit_xml(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            directory = Path(temporary)
            (directory / "TEST-broken.xml").write_text("<testsuites>", encoding="utf-8")
            with self.assertRaisesRegex(InstrumentationValidationError, "Malformed Android instrumentation report"):
                validate_results(directory)


if __name__ == "__main__":
    unittest.main()
