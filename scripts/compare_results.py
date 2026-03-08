#!/usr/bin/env python3
"""Compare TestSmellDetector v2.2 and v3 CSV outputs and categorize divergences."""

from __future__ import annotations

import argparse
import csv
import json
import re
import sys
from datetime import datetime, timezone
from pathlib import Path
from typing import Any


NON_SMELL_COLUMNS = {
    "app",
    "appname",
    "project",
    "projectname",
    "testclass",
    "class",
    "classname",
    "testfilepath",
    "file",
    "filepath",
    "productionfilepath",
    "relativefilepath",
    "relativetestfilepath",
    "relativeproductionfilepath",
    "method",
    "methodname",
    "testmethod",
    "numberofmethods",
}

SMELL_ALIASES = {
    "assertionroulette": "AssertionRoulette",
    "assertionroullette": "AssertionRoulette",
    "conditionaltestlogic": "ConditionalTestLogic",
    "constructorinitialization": "ConstructorInitialization",
    "defaulttest": "DefaultTest",
    "emptytest": "EmptyTest",
    "exceptioncatchingthrowing": "ExceptionHandling",
    "exceptionhandling": "ExceptionHandling",
    "generalfixture": "GeneralFixture",
    "mysteryguest": "MysteryGuest",
    "printstatement": "PrintStatement",
    "redundantassertion": "RedundantAssertion",
    "sensitiveequality": "SensitiveEquality",
    "verbosetest": "VerboseTest",
    "sleepytest": "SleepyTest",
    "eagertest": "EagerTest",
    "lazytest": "LazyTest",
    "duplicateassert": "DuplicateAssert",
    "unknowntest": "UnknownTest",
    "ignoredtest": "IgnoredTest",
    "resourceoptimism": "ResourceOptimism",
    "magicnumbertest": "MagicNumberTest",
    "dependenttest": "DependentTest",
}

KNOWN_BUGFIX_RULES = {
    "DependentTest": {
        "direction": (0, 1),
        "reason": "v2.2 has a known DependentTest detection bug; v3 may detect additional true positives.",
    },
    "ExceptionHandling": {
        "direction": (1, 0),
        "reason": "v3 no longer flags JUnit5 assertThrows usage as smell (expected behavior fix).",
    },
    "MysteryGuest": {
        "direction": (1, 0),
        "reason": "v3 removed Android-specific hard-coded path heuristics, reducing false positives.",
    },
}


def normalize_token(value: str) -> str:
    return re.sub(r"[^a-z0-9]", "", value.lower())


def canonical_smell_name(column_name: str) -> str:
    normalized = normalize_token(column_name)
    if normalized in SMELL_ALIASES:
        return SMELL_ALIASES[normalized]

    words = [part for part in re.split(r"[^A-Za-z0-9]+", column_name) if part]
    if not words:
        return column_name
    return "".join(word[:1].upper() + word[1:] for word in words)


def parse_binary(value: str | None) -> int:
    if value is None:
        return 0

    normalized = value.strip().lower()
    if normalized in {"", "0", "false", "f", "no", "n", "null", "none", "nan"}:
        return 0
    if normalized in {"1", "true", "t", "yes", "y"}:
        return 1

    try:
        return 1 if float(normalized) > 0 else 0
    except ValueError:
        return 0


def find_column(fieldnames: list[str], *candidates: str) -> str | None:
    candidate_set = {normalize_token(candidate) for candidate in candidates}
    for name in fieldnames:
        if normalize_token(name) in candidate_set:
            return name
    return None


def sanitize(value: str | None) -> str:
    return "" if value is None else value.strip()


def build_key(
    row: dict[str, str],
    row_index: int,
    project_col: str | None,
    class_col: str | None,
    method_col: str | None,
    file_col: str | None,
) -> tuple[str, str, str]:
    project_name = sanitize(row.get(project_col)) if project_col else ""
    class_name = sanitize(row.get(class_col)) if class_col else ""
    method_name = sanitize(row.get(method_col)) if method_col else ""

    if not class_name and file_col:
        class_name = sanitize(row.get(file_col))

    if not class_name:
        class_name = f"__row_{row_index + 1}"

    return project_name, class_name, method_name


def collect_smell_columns(fieldnames: list[str], key_columns: set[str]) -> dict[str, str]:
    smell_columns: dict[str, str] = {}

    for column_name in fieldnames:
        if column_name in key_columns:
            continue

        if normalize_token(column_name) in NON_SMELL_COLUMNS:
            continue

        canonical_name = canonical_smell_name(column_name)
        smell_columns.setdefault(canonical_name, column_name)

    return smell_columns


def load_dataset(csv_path: Path) -> dict[str, Any]:
    with csv_path.open("r", encoding="utf-8-sig", newline="") as handle:
        reader = csv.DictReader(handle)
        fieldnames = reader.fieldnames or []
        rows = list(reader)

    if not fieldnames:
        raise ValueError(f"CSV file has no header: {csv_path}")

    project_col = find_column(fieldnames, "project", "projectName", "app", "appName")
    class_col = find_column(fieldnames, "class", "className", "testClass")
    method_col = find_column(fieldnames, "method", "methodName", "testMethod")
    file_col = find_column(fieldnames, "file", "filePath", "testFilePath")

    key_columns = {name for name in [project_col, class_col, method_col, file_col] if name is not None}
    smell_columns = collect_smell_columns(fieldnames, key_columns)

    parsed_rows: dict[tuple[str, str, str], dict[str, int]] = {}
    duplicate_key_count = 0

    for index, row in enumerate(rows):
        key = build_key(row, index, project_col, class_col, method_col, file_col)
        values = {smell: parse_binary(row.get(source_col)) for smell, source_col in smell_columns.items()}

        if key in parsed_rows:
            duplicate_key_count += 1
            existing = parsed_rows[key]
            for smell_name, binary in values.items():
                existing[smell_name] = max(existing.get(smell_name, 0), binary)
        else:
            parsed_rows[key] = values

    return {
        "path": str(csv_path),
        "row_count": len(rows),
        "rows": parsed_rows,
        "fieldnames": fieldnames,
        "project_col": project_col,
        "class_col": class_col,
        "method_col": method_col,
        "file_col": file_col,
        "smell_columns": smell_columns,
        "duplicate_key_count": duplicate_key_count,
    }


def classify_divergence(smell_name: str, v22: int, v3: int) -> tuple[str, str | None]:
    bugfix = KNOWN_BUGFIX_RULES.get(smell_name)
    if bugfix and bugfix["direction"] == (v22, v3):
        return "bugfix", bugfix["reason"]

    if v22 == 0 and v3 == 1:
        return "improvement", None

    return "regression", None


def compare_results(v22: dict[str, Any], v3: dict[str, Any]) -> dict[str, Any]:
    v22_rows = v22["rows"]
    v3_rows = v3["rows"]

    keys_v22 = set(v22_rows.keys())
    keys_v3 = set(v3_rows.keys())
    common_keys = keys_v22 & keys_v3

    smells_v22 = set(v22["smell_columns"].keys())
    smells_v3 = set(v3["smell_columns"].keys())

    common_smells = sorted(smells_v22 & smells_v3)
    smells_only_v22 = sorted(smells_v22 - smells_v3)
    smells_only_v3 = sorted(smells_v3 - smells_v22)

    divergences: dict[str, list[dict[str, Any]]] = {
        "bugfix": [],
        "improvement": [],
        "regression": [],
    }

    for key in sorted(common_keys):
        project_name, class_name, method_name = key
        row_v22 = v22_rows[key]
        row_v3 = v3_rows[key]

        for smell_name in common_smells:
            value_v22 = row_v22.get(smell_name, 0)
            value_v3 = row_v3.get(smell_name, 0)

            if value_v22 == value_v3:
                continue

            category, reason = classify_divergence(smell_name, value_v22, value_v3)
            item = {
                "project": project_name,
                "class": class_name,
                "method": method_name,
                "smell": smell_name,
                "v22": value_v22,
                "v3": value_v3,
            }
            if reason:
                item["reason"] = reason
            divergences[category].append(item)

    for project_name, class_name, method_name in sorted(keys_v22 - keys_v3):
        detected = sorted(
            smell_name for smell_name, value in v22_rows[(project_name, class_name, method_name)].items() if value == 1
        )
        item = {
            "project": project_name,
            "class": class_name,
            "method": method_name,
            "smell": "__ROW_MISSING_IN_V3__",
            "v22": 1 if detected else 0,
            "v3": 0,
            "detected_smells_v22": detected,
            "reason": "Row exists in v2.2 output but is absent in v3 output.",
        }
        target = "regression" if detected else "bugfix"
        divergences[target].append(item)

    for project_name, class_name, method_name in sorted(keys_v3 - keys_v22):
        detected = sorted(
            smell_name for smell_name, value in v3_rows[(project_name, class_name, method_name)].items() if value == 1
        )
        divergences["improvement"].append(
            {
                "project": project_name,
                "class": class_name,
                "method": method_name,
                "smell": "__ROW_ONLY_IN_V3__",
                "v22": 0,
                "v3": 1 if detected else 0,
                "detected_smells_v3": detected,
                "reason": "Row exists in v3 output but is absent in v2.2 output.",
            }
        )

    if smells_only_v22:
        for smell_name in smells_only_v22:
            positives = sum(row.get(smell_name, 0) for row in v22_rows.values())
            entry = {
                "smell": smell_name,
                "v22_positive_rows": positives,
                "reason": "Smell column exists in v2.2 CSV but is missing in v3 CSV.",
            }
            target = "regression" if positives > 0 else "bugfix"
            divergences[target].append(entry)

    if smells_only_v3:
        for smell_name in smells_only_v3:
            positives = sum(row.get(smell_name, 0) for row in v3_rows.values())
            divergences["improvement"].append(
                {
                    "smell": smell_name,
                    "v3_positive_rows": positives,
                    "reason": "Smell column exists in v3 CSV but is missing in v2.2 CSV.",
                }
            )

    bugfix_count = len(divergences["bugfix"])
    improvement_count = len(divergences["improvement"])
    regression_count = len(divergences["regression"])

    return {
        "generated_at": datetime.now(timezone.utc).isoformat(),
        "inputs": {
            "v22_csv": v22["path"],
            "v3_csv": v3["path"],
        },
        "alignment": {
            "key": ["project", "class", "method"],
            "v22_columns": {
                "project": v22["project_col"],
                "class": v22["class_col"],
                "method": v22["method_col"],
                "file": v22["file_col"],
            },
            "v3_columns": {
                "project": v3["project_col"],
                "class": v3["class_col"],
                "method": v3["method_col"],
                "file": v3["file_col"],
            },
        },
        "summary": {
            "rows_v22": v22["row_count"],
            "rows_v3": v3["row_count"],
            "distinct_keys_v22": len(keys_v22),
            "distinct_keys_v3": len(keys_v3),
            "common_keys": len(common_keys),
            "duplicate_keys_v22": v22["duplicate_key_count"],
            "duplicate_keys_v3": v3["duplicate_key_count"],
            "common_smell_columns": common_smells,
            "smells_only_in_v22": smells_only_v22,
            "smells_only_in_v3": smells_only_v3,
            "bugfix_count": bugfix_count,
            "improvement_count": improvement_count,
            "regression_count": regression_count,
        },
        "known_bugfix_rules": KNOWN_BUGFIX_RULES,
        "divergences": divergences,
    }


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(
        description="Compare TestSmellDetector v2.2 and v3 CSV outputs and generate a categorized divergence report."
    )
    parser.add_argument("v22_csv", type=Path, help="Path to v2.2 output CSV")
    parser.add_argument("v3_csv", type=Path, help="Path to v3 output CSV")
    parser.add_argument(
        "--output",
        type=Path,
        required=True,
        help="Path to JSON report output",
    )
    parser.add_argument(
        "--allow-regressions",
        action="store_true",
        help="Return exit code 0 even when regressions are found",
    )
    return parser.parse_args()


def main() -> int:
    args = parse_args()

    try:
        if not args.v22_csv.exists() or not args.v22_csv.is_file():
            raise FileNotFoundError(f"v2.2 CSV not found: {args.v22_csv}")
        if not args.v3_csv.exists() or not args.v3_csv.is_file():
            raise FileNotFoundError(f"v3 CSV not found: {args.v3_csv}")

        v22_dataset = load_dataset(args.v22_csv)
        v3_dataset = load_dataset(args.v3_csv)
        report = compare_results(v22_dataset, v3_dataset)

        args.output.parent.mkdir(parents=True, exist_ok=True)
        args.output.write_text(json.dumps(report, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

        regression_count = report["summary"]["regression_count"]
        print(
            "Comparison completed: "
            f"bugfix={report['summary']['bugfix_count']}, "
            f"improvement={report['summary']['improvement_count']}, "
            f"regression={regression_count}"
        )
        print(f"Report: {args.output}")

        if regression_count > 0 and not args.allow_regressions:
            return 1
        return 0
    except Exception as exception:
        print(f"ERROR: {exception}", file=sys.stderr)
        return 2


if __name__ == "__main__":
    sys.exit(main())
