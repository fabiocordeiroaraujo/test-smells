#!/usr/bin/env python3
"""Generate a consolidated markdown report from cross-validation artifacts."""

from __future__ import annotations

import argparse
import csv
import json
import re
from dataclasses import dataclass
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


def fmt_seconds(value: float | int | None) -> str:
    if value is None:
        return "-"
    return f"{float(value):.2f}s"


def fmt_percent(value: float | int | None) -> str:
    if value is None:
        return "-"
    return f"{float(value):.2f}%"


def safe_load_json(path: Path) -> dict[str, Any]:
    if not path.is_file():
        return {}
    try:
        return json.loads(path.read_text(encoding="utf-8"))
    except json.JSONDecodeError:
        return {}


def csv_metrics(csv_path: Path) -> dict[str, Any]:
    if not csv_path.is_file():
        return {
            "rows": 0,
            "total_smells": 0,
            "smells": {},
        }

    with csv_path.open("r", encoding="utf-8-sig", newline="") as handle:
        reader = csv.DictReader(handle)
        fieldnames = reader.fieldnames or []

        smell_columns: dict[str, str] = {}
        for field in fieldnames:
            if normalize_token(field) in NON_SMELL_COLUMNS:
                continue
            smell_columns.setdefault(canonical_smell_name(field), field)

        smell_totals: dict[str, int] = {name: 0 for name in smell_columns}
        row_count = 0
        total_smells = 0
        for row in reader:
            row_count += 1
            for smell_name, source_col in smell_columns.items():
                value = parse_binary(row.get(source_col))
                smell_totals[smell_name] = smell_totals.get(smell_name, 0) + value
                total_smells += value

    return {
        "rows": row_count,
        "total_smells": total_smells,
        "smells": smell_totals,
    }


def summarize_divergence_item(item: dict[str, Any]) -> str:
    smell = item.get("smell", "")
    class_name = item.get("class", "")
    method = item.get("method", "") or "<class-level>"
    reason = item.get("reason")
    base = f"`{smell}` em `{class_name}::{method}` (v2.2={item.get('v22')}, v3={item.get('v3')})"
    if reason:
        return f"{base} — {reason}"
    return base


@dataclass
class ProjectEntry:
    name: str
    directory: Path
    divergence: dict[str, Any]
    performance: dict[str, Any]
    completeness: dict[str, Any]
    new_smells: dict[str, Any]
    v22_metrics: dict[str, Any]
    v3_metrics: dict[str, Any]

    @property
    def regressions(self) -> list[dict[str, Any]]:
        return self.divergence.get("divergences", {}).get("regression", [])

    @property
    def bugfixes(self) -> list[dict[str, Any]]:
        return self.divergence.get("divergences", {}).get("bugfix", [])

    @property
    def improvements(self) -> list[dict[str, Any]]:
        return self.divergence.get("divergences", {}).get("improvement", [])


def discover_projects(base_dir: Path) -> list[ProjectEntry]:
    entries: list[ProjectEntry] = []
    if not base_dir.is_dir():
        return entries

    for candidate in sorted(path for path in base_dir.iterdir() if path.is_dir()):
        divergence = safe_load_json(candidate / "divergence_report.json")
        if not divergence:
            continue

        performance = safe_load_json(candidate / "performance.json")
        completeness = safe_load_json(candidate / "completeness.json")
        new_smells = safe_load_json(candidate / "new_smells_validation.json")

        v22_metrics = csv_metrics(candidate / "v22_results.csv")
        v3_metrics = csv_metrics(candidate / "v3_legacy_results.csv")
        if v3_metrics["rows"] == 0:
            v3_metrics = csv_metrics(candidate / "v3_results.csv")

        entries.append(
            ProjectEntry(
                name=candidate.name,
                directory=candidate,
                divergence=divergence,
                performance=performance,
                completeness=completeness,
                new_smells=new_smells,
                v22_metrics=v22_metrics,
                v3_metrics=v3_metrics,
            )
        )

    return entries


def build_markdown(
    base_dir: Path,
    projects: list[ProjectEntry],
    max_cases_per_section: int,
) -> str:
    now = datetime.now(timezone.utc).isoformat()
    lines: list[str] = [
        "# Cross-Validation Report: TestSmellDetector v2.2 vs v3",
        "",
        f"Gerado em: {now}",
        "",
    ]

    if not projects:
        lines.extend(
            [
                "Nenhum resultado encontrado.",
                "",
                f"Diretório inspecionado: `{base_dir}`",
                "",
            ]
        )
        return "\n".join(lines).rstrip() + "\n"

    total_regressions = sum(len(project.regressions) for project in projects)
    total_bugfixes = sum(len(project.bugfixes) for project in projects)
    total_improvements = sum(len(project.improvements) for project in projects)

    lines.extend(
        [
            "## Resumo",
            "",
            "| Projeto | Testes v22 | Testes v3 | Smells v22 | Smells v3 | Regressões | Bugfixes | Melhorias |",
            "| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |",
        ]
    )

    for project in projects:
        lines.append(
            "| {name} | {tests_v22} | {tests_v3} | {smells_v22} | {smells_v3} | {reg} | {bug} | {imp} |".format(
                name=project.name,
                tests_v22=project.v22_metrics.get("rows", 0),
                tests_v3=project.v3_metrics.get("rows", 0),
                smells_v22=project.v22_metrics.get("total_smells", 0),
                smells_v3=project.v3_metrics.get("total_smells", 0),
                reg=len(project.regressions),
                bug=len(project.bugfixes),
                imp=len(project.improvements),
            )
        )

    lines.extend(
        [
            "",
            f"- Total de projetos analisados: **{len(projects)}**",
            f"- Total de regressões: **{total_regressions}**",
            f"- Total de bugfixes: **{total_bugfixes}**",
            f"- Total de melhorias: **{total_improvements}**",
            "",
            "## Performance",
            "",
            "| Projeto | Tempo v22 | Tempo v3 | Speedup (v22/v3) |",
            "| --- | ---: | ---: | ---: |",
        ]
    )

    for project in projects:
        perf = project.performance
        v22_time = perf.get("v22", {}).get("durationSeconds")
        v3_time = perf.get("v3", {}).get("analysisDurationSeconds")
        speedup = "-"
        if isinstance(v22_time, (int, float)) and isinstance(v3_time, (int, float)) and v3_time > 0:
            speedup = f"{(float(v22_time) / float(v3_time)):.2f}x"
        lines.append(
            f"| {project.name} | {fmt_seconds(v22_time)} | {fmt_seconds(v3_time)} | {speedup} |"
        )

    lines.extend(
        [
            "",
            "## Completude",
            "",
            "| Projeto | Arquivos v22 | Sucesso v22 | Arquivos v3 | Sucesso v3 |",
            "| --- | ---: | ---: | ---: | ---: |",
        ]
    )

    for project in projects:
        comp = project.completeness
        v22 = comp.get("v22", {})
        v3 = comp.get("v3", {})
        lines.append(
            "| {name} | {v22_total} | {v22_rate} | {v3_total} | {v3_rate} |".format(
                name=project.name,
                v22_total=v22.get("totalFiles", "-"),
                v22_rate=fmt_percent(v22.get("successRate")),
                v3_total=v3.get("totalFiles", "-"),
                v3_rate=fmt_percent(v3.get("successRate")),
            )
        )

    lines.extend(
        [
            "",
            "## Regressões",
            "",
        ]
    )

    if total_regressions == 0:
        lines.append("Nenhuma regressão não-documentada encontrada.")
    else:
        for project in projects:
            if not project.regressions:
                continue
            lines.append(f"### {project.name}")
            lines.append("")
            for item in project.regressions[:max_cases_per_section]:
                lines.append(f"- {summarize_divergence_item(item)}")
            if len(project.regressions) > max_cases_per_section:
                lines.append(
                    f"- ... ({len(project.regressions) - max_cases_per_section} regressões adicionais; ver `regressions_todo.md` no diretório do projeto)"
                )
            lines.append("")

    lines.extend(
        [
            "## Bugfixes",
            "",
        ]
    )
    if total_bugfixes == 0:
        lines.append("Nenhum bugfix identificado na comparação automatizada.")
        lines.append("")
    else:
        for project in projects:
            if not project.bugfixes:
                continue
            lines.append(f"### {project.name}")
            lines.append("")
            for item in project.bugfixes[:max_cases_per_section]:
                lines.append(f"- {summarize_divergence_item(item)}")
            if len(project.bugfixes) > max_cases_per_section:
                lines.append(f"- ... ({len(project.bugfixes) - max_cases_per_section} casos adicionais)")
            lines.append("")

    lines.extend(
        [
            "## Melhorias",
            "",
        ]
    )
    if total_improvements == 0:
        lines.append("Nenhuma melhoria identificada na comparação automatizada.")
        lines.append("")
    else:
        for project in projects:
            if not project.improvements:
                continue
            lines.append(f"### {project.name}")
            lines.append("")
            for item in project.improvements[:max_cases_per_section]:
                lines.append(f"- {summarize_divergence_item(item)}")
            if len(project.improvements) > max_cases_per_section:
                lines.append(f"- ... ({len(project.improvements) - max_cases_per_section} casos adicionais)")
            lines.append("")

    required_smells = [
        "ConditionalTestLogic",
        "PrintStatement",
        "ConstructorInitialization",
        "SleepyTest",
    ]
    lines.extend(
        [
            "## Validação dos 4 smells obrigatórios",
            "",
            "| Projeto | ConditionalTestLogic | PrintStatement | ConstructorInitialization | SleepyTest |",
            "| --- | ---: | ---: | ---: | ---: |",
        ]
    )

    smell_detected_global = {smell: False for smell in required_smells}
    for project in projects:
        counts = project.new_smells.get("counts", {}) if isinstance(project.new_smells, dict) else {}
        row_values: list[str] = []
        for smell in required_smells:
            count = int(counts.get(smell, 0) or 0)
            if count > 0:
                smell_detected_global[smell] = True
            row_values.append(str(count))
        lines.append(f"| {project.name} | " + " | ".join(row_values) + " |")

    lines.extend(["", "## Casos interessantes", ""])
    for project in projects:
        bugfix = project.bugfixes[0] if project.bugfixes else None
        improvement = project.improvements[0] if project.improvements else None
        regression = project.regressions[0] if project.regressions else None

        lines.append(f"### {project.name}")
        lines.append("")
        if bugfix:
            lines.append(f"- Bugfix: {summarize_divergence_item(bugfix)}")
        if improvement:
            lines.append(f"- Melhoria: {summarize_divergence_item(improvement)}")
        if regression:
            lines.append(f"- Regressão a investigar: {summarize_divergence_item(regression)}")
        if not any([bugfix, improvement, regression]):
            lines.append("- Sem divergências relevantes para destacar.")
        lines.append("")

    poc_summary_path = base_dir / "poc_priorizacao_commons_lang.json"
    if poc_summary_path.is_file():
        poc_summary = safe_load_json(poc_summary_path)
        lines.extend(
            [
                "## Pipeline POC priorização (commons-lang)",
                "",
                f"- Status: **{poc_summary.get('status', 'unknown')}**",
                f"- Feature extraction: `{poc_summary.get('featureExtraction', {}).get('status', 'unknown')}`",
                f"- Build dataset: `{poc_summary.get('datasetBuild', {}).get('status', 'unknown')}`",
                f"- Treino modelo: `{poc_summary.get('modelTrain', {}).get('status', 'unknown')}`",
                "",
            ]
        )

    lines.extend(
        [
            "## Critérios de aceite (status)",
            "",
            f"- 5 projetos analisados com sucesso: **{'SIM' if len(projects) >= 5 else 'NÃO'}**",
            f"- Zero regressões não-documentadas: **{'SIM' if total_regressions == 0 else 'NÃO'}**",
            "- Performance v3 ≤ 2x v2.2: **validar na tabela de performance por projeto**",
            "- Completude v3 ≥ v2.2: **validar na tabela de completude por projeto**",
            f"- Smells obrigatórios detectados em pelo menos 1 projeto: **{'SIM' if all(smell_detected_global.values()) else 'NÃO'}**",
            "",
        ]
    )

    return "\n".join(lines).rstrip() + "\n"


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "input_dir",
        nargs="?",
        default="data/cross-validation",
        help="Directory containing per-project cross-validation artifacts.",
    )
    parser.add_argument(
        "--output",
        type=Path,
        default=None,
        help="Output markdown path (default: <input_dir>/CROSS_VALIDATION_REPORT.md)",
    )
    parser.add_argument(
        "--max-cases",
        type=int,
        default=5,
        help="Maximum divergence cases listed per section and project.",
    )
    return parser.parse_args()


def main() -> int:
    args = parse_args()
    input_dir = Path(args.input_dir).resolve()
    output_path = args.output.resolve() if args.output else input_dir / "CROSS_VALIDATION_REPORT.md"

    projects = discover_projects(input_dir)
    markdown = build_markdown(input_dir, projects, max_cases_per_section=max(1, args.max_cases))

    output_path.parent.mkdir(parents=True, exist_ok=True)
    output_path.write_text(markdown, encoding="utf-8")

    print(f"Generated report: {output_path}")
    print(f"Projects included: {len(projects)}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
