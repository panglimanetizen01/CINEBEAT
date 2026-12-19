#!/usr/bin/env python3
"""Fail CI when Android instrumentation reports a crash, failure, skip, or incomplete suite."""

from __future__ import annotations

import argparse
import sys
import xml.etree.ElementTree as ET
from collections import Counter
from pathlib import Path


MINIMUM_CLASS_COUNTS = {
    "com.cinebeat.android.data.persistence.RoomProjectRepositoryTest": 27,
    "com.cinebeat.android.media.AndroidAudioDecoderValidatorTest": 10,
    "com.cinebeat.android.media.AndroidMediaAssetImporterTest": 3,
    "com.cinebeat.android.media.AppPrivateMediaStoreTest": 7,
    "com.cinebeat.android.media.MediaProcessKillRecoveryTest": 1,
    "com.cinebeat.android.media.ProjectAudioImportCoordinatorTest": 5,
    "com.cinebeat.android.project.ProjectLifecycleTest": 5,
}
MINIMUM_TEST_COUNT = sum(MINIMUM_CLASS_COUNTS.values())


class InstrumentationValidationError(RuntimeError):
    """Raised when connected Android instrumentation evidence is incomplete or failing."""


def validate_results(results_dir: Path) -> dict[str, object]:
    results_dir = Path(results_dir)
    if not results_dir.is_dir():
        raise InstrumentationValidationError(
            f"Android instrumentation result directory is missing: {results_dir}"
        )

    exit_code_file = results_dir / "test-result-exit-code.txt"
    if exit_code_file.is_file():
        exit_code = exit_code_file.read_text(encoding="utf-8").strip()
        if exit_code and exit_code != "0":
            raise InstrumentationValidationError(
                f"connectedDebugAndroidTest reported exit code {exit_code}"
            )

    reports = sorted(results_dir.rglob("TEST*.xml"))
    if not reports:
        raise InstrumentationValidationError(
            f"No Android instrumentation JUnit XML reports found under {results_dir}"
        )

    class_counts: Counter[str] = Counter()
    failures: list[str] = []
    errors: list[str] = []
    skipped: list[str] = []
    total = 0

    for report in reports:
        try:
            root = ET.parse(report).getroot()
        except ET.ParseError as error:
            raise InstrumentationValidationError(
                f"Malformed Android instrumentation report {report}: {error}"
            ) from error

        for testcase in root.iter("testcase"):
            total += 1
            classname = testcase.attrib.get("classname", "")
            name = testcase.attrib.get("name", "<unnamed>")
            if classname:
                class_counts[classname] += 1

            failure = testcase.find("failure")
            if failure is not None:
                detail = (failure.attrib.get("message") or failure.text or "").strip()
                failures.append(f"{classname}.{name}: {detail}")

            error = testcase.find("error")
            if error is not None:
                detail = (error.attrib.get("message") or error.text or "").strip()
                errors.append(f"{classname}.{name}: {detail}")

            if testcase.find("skipped") is not None:
                skipped.append(f"{classname}.{name}")

    missing = sorted(
        name for name, minimum in MINIMUM_CLASS_COUNTS.items()
        if class_counts[name] < minimum
    )
    short = sorted(
        f"{name}: expected at least {minimum}, got {class_counts[name]}"
        for name, minimum in MINIMUM_CLASS_COUNTS.items()
        if class_counts[name] < minimum
    )

    problems: list[str] = []
    if total < MINIMUM_TEST_COUNT:
        problems.append(
            f"Only {total} instrumentation tests executed; expected at least {MINIMUM_TEST_COUNT}"
        )
    if missing:
        problems.append("Required test classes are missing or incomplete: " + "; ".join(short))
    if failures:
        problems.append("JUnit failures: " + " | ".join(failures))
    if errors:
        problems.append("JUnit errors: " + " | ".join(errors))
    if skipped:
        problems.append("Skipped instrumentation tests are not accepted: " + ", ".join(skipped))

    if problems:
        raise InstrumentationValidationError("\n".join(problems))

    summary: dict[str, object] = {
        "report_files": [str(report) for report in reports],
        "tests": total,
        "class_counts": dict(sorted(class_counts.items())),
        "failures": 0,
        "errors": 0,
        "skipped": 0,
    }
    return summary


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "results_dir",
        nargs="?",
        type=Path,
        default=Path("android/app/build/outputs/androidTest-results/connected/debug"),
    )
    args = parser.parse_args(argv)

    try:
        summary = validate_results(args.results_dir)
    except InstrumentationValidationError as error:
        print(f"ANDROID INSTRUMENTATION NOT VERIFIED: {error}", file=sys.stderr)
        return 1

    print("ANDROID INSTRUMENTATION VERIFIED")
    print(f"tests={summary['tests']}")
    for classname, count in summary["class_counts"].items():
        print(f"{classname}: {count}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
