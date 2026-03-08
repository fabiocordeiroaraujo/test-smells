#!/usr/bin/env bash
set -euo pipefail

usage() {
  cat <<'USAGE'
Usage:
  scripts/run-cross-validation.sh [options]

Options:
  --output-dir <path>         Base output directory (default: data/cross-validation)
  --v22-jar <path>            Path to TestSmellDetector v2.2 JAR
  --v3-jar <path>             Path to TestSmellDetector v3 CLI JAR
  --project <name>            Project to process (repeatable)
  --skip-clone                Reuse existing cloned repositories
  --strict-regressions        Fail on regressions found by compare_results.py
  -h, --help                  Show this help message

Default projects:
  commons-lang, mockito, spring-framework, retrofit, guava
USAGE
}

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
WORKSPACE_ROOT="$(cd "$REPO_ROOT/../../.." && pwd)"

OUTPUT_ROOT="${REPO_ROOT}/data/cross-validation"
STRICT_REGRESSIONS="false"
SKIP_CLONE="false"

V22_PROJECT_DIR="${WORKSPACE_ROOT}/extra-code/TestSmellDetector-2.2"
V22_JAR="${V22_JAR:-${V22_PROJECT_DIR}/target/TestSmellDetector-0.1-jar-with-dependencies.jar}"
V3_JAR="${V3_JAR:-}"

COMPARE_SCRIPT="${SCRIPT_DIR}/compare_results.py"
REPORT_SCRIPT="${SCRIPT_DIR}/generate_report.py"

PROJECT_NAMES=(
  "commons-lang"
  "mockito"
  "spring-framework"
  "retrofit"
  "guava"
)

PROJECT_URLS=(
  "https://github.com/apache/commons-lang.git"
  "https://github.com/mockito/mockito.git"
  "https://github.com/spring-projects/spring-framework.git"
  "https://github.com/square/retrofit.git"
  "https://github.com/google/guava.git"
)

SELECTED_PROJECTS=()

log() {
  printf '[cross-validation] %s\n' "$*"
}

duration_seconds() {
  python3 - "$1" "$2" <<'PY'
import sys
start = int(sys.argv[1])
end = int(sys.argv[2])
print(f"{(end - start) / 1_000_000_000:.3f}")
PY
}

count_non_empty_lines() {
  python3 - "$1" <<'PY'
import sys
from pathlib import Path

path = Path(sys.argv[1])
if not path.exists():
    print(0)
    raise SystemExit(0)

count = 0
with path.open('r', encoding='utf-8', errors='ignore') as handle:
    for line in handle:
        if line.strip():
            count += 1
print(count)
PY
}

count_csv_rows() {
  python3 - "$1" <<'PY'
import csv
import sys
from pathlib import Path

path = Path(sys.argv[1])
if not path.exists():
    print(0)
    raise SystemExit(0)

with path.open('r', encoding='utf-8-sig', newline='') as handle:
    reader = csv.reader(handle)
    try:
        next(reader)
    except StopIteration:
        print(0)
        raise SystemExit(0)
    print(sum(1 for _ in reader))
PY
}

contains_selected_project() {
  local candidate="$1"
  if [[ "${#SELECTED_PROJECTS[@]}" -eq 0 ]]; then
    return 0
  fi

  local selected
  for selected in "${SELECTED_PROJECTS[@]}"; do
    if [[ "$selected" == "$candidate" ]]; then
      return 0
    fi
  done

  return 1
}

resolve_v3_jar() {
  if [[ -n "$V3_JAR" && -f "$V3_JAR" ]]; then
    return
  fi

  local candidates=(
    "${REPO_ROOT}/testsmell-cli/target/testsmell-cli-3.0.0.jar"
    "${WORKSPACE_ROOT}/tools/TestSmellDetector-v3.jar"
  )

  local candidate
  for candidate in "${candidates[@]}"; do
    if [[ -f "$candidate" ]]; then
      V3_JAR="$candidate"
      return
    fi
  done

  log "v3 jar not found; building testsmell-cli..."
  (
    cd "$REPO_ROOT"
    mvn -q -pl testsmell-cli -am -DskipTests clean package
  )

  candidate="$(find "${REPO_ROOT}/testsmell-cli/target" -maxdepth 1 -type f -name 'testsmell-cli-*.jar' | head -n 1 || true)"
  if [[ -n "$candidate" && -f "$candidate" ]]; then
    V3_JAR="$candidate"
    return
  fi

  log "ERROR: Unable to locate v3 jar after build."
  exit 2
}

resolve_v22_jar() {
  if [[ -f "$V22_JAR" ]]; then
    return
  fi

  if [[ ! -d "$V22_PROJECT_DIR" ]]; then
    log "ERROR: v2.2 project directory not found: $V22_PROJECT_DIR"
    exit 2
  fi

  log "v2.2 jar not found; building TestSmellDetector-2.2..."
  local legacy_add_opens
  legacy_add_opens="--add-opens=java.base/java.util=ALL-UNNAMED --add-opens=java.base/java.lang=ALL-UNNAMED"
  local effective_maven_opts
  if [[ -n "${MAVEN_OPTS:-}" ]]; then
    effective_maven_opts="${MAVEN_OPTS} ${legacy_add_opens}"
  else
    effective_maven_opts="${legacy_add_opens}"
  fi

  (
    cd "$V22_PROJECT_DIR"
    MAVEN_OPTS="$effective_maven_opts" mvn -q -DskipTests clean package
  )

  local fallback
  fallback="$(find "${V22_PROJECT_DIR}/target" -maxdepth 1 -type f -name '*jar-with-dependencies.jar' | head -n 1 || true)"
  if [[ -n "$fallback" && -f "$fallback" ]]; then
    V22_JAR="$fallback"
    return
  fi

  log "ERROR: Unable to locate v2.2 jar after build."
  exit 2
}

create_legacy_input_csv() {
  local test_list_path="$1"
  local project_name="$2"
  local output_path="$3"

  python3 - "$test_list_path" "$project_name" "$output_path" <<'PY'
import csv
import sys
from pathlib import Path

list_path = Path(sys.argv[1])
project_name = sys.argv[2]
output_path = Path(sys.argv[3])


def guess_production_path(test_path: Path) -> str:
    text = str(test_path)
    candidates = []

    for source_segment, target_segment in (
        ('/src/test/java/', '/src/main/java/'),
        ('/src/test/kotlin/', '/src/main/kotlin/'),
        ('/src/test/groovy/', '/src/main/groovy/'),
    ):
        if source_segment not in text:
            continue

        switched = Path(text.replace(source_segment, target_segment))
        candidates.append(switched)

        stem = switched.stem
        suffix = switched.suffix
        parent = switched.parent

        for ending in ('Test', 'Tests', 'IT', 'Spec'):
            if stem.endswith(ending) and len(stem) > len(ending):
                candidates.append(parent / f"{stem[:-len(ending)]}{suffix}")

    for candidate in candidates:
        if candidate.exists():
            return str(candidate)

    # v2.2 is unstable when production path is empty; fallback to test path.
    return str(test_path)


rows = []
for raw in list_path.read_text(encoding='utf-8', errors='ignore').splitlines():
    path = raw.strip()
    if not path:
        continue
    test_path = Path(path)
    rows.append((project_name, str(test_path), guess_production_path(test_path)))

if not rows:
    raise SystemExit('No test files found in list-tests output.')

output_path.parent.mkdir(parents=True, exist_ok=True)
with output_path.open('w', encoding='utf-8', newline='') as handle:
    writer = csv.writer(handle)
    writer.writerows(rows)
PY
}

write_regression_todo() {
  local divergence_report="$1"
  local output_md="$2"
  local project_name="$3"

  python3 - "$divergence_report" "$output_md" "$project_name" <<'PY'
import json
import sys
from datetime import datetime, timezone
from pathlib import Path

report_path = Path(sys.argv[1])
output_path = Path(sys.argv[2])
project_name = sys.argv[3]

data = json.loads(report_path.read_text(encoding='utf-8'))
regressions = data.get('divergences', {}).get('regression', [])

lines = [
    f"# Regressões — {project_name}",
    "",
    f"Gerado em: {datetime.now(timezone.utc).isoformat()}",
    "",
]

if not regressions:
    lines.append("Nenhuma regressão identificada.")
else:
    lines.append(
        "As regressões abaixo devem ser investigadas; manter este arquivo como TODO até classificação final (regressão real ou divergência aceitável documentada)."
    )
    lines.append("")
    for idx, item in enumerate(regressions, start=1):
        smell = item.get('smell', '')
        class_name = item.get('class', '')
        method = item.get('method', '')
        reason = item.get('reason', '')
        lines.append(f"{idx}. `{smell}` em `{class_name}::{method or '<class-level>'}`")
        if reason:
            lines.append(f"   - Motivo reportado: {reason}")
        lines.append("   - Status: TODO investigar")

output_path.write_text("\n".join(lines).rstrip() + "\n", encoding='utf-8')
PY
}

write_project_metrics() {
  local project_dir="$1"
  local project_name="$2"
  local total_test_files="$3"
  local input_rows="$4"
  local v22_rows="$5"
  local v22_duration="$6"
  local v3_json_duration="$7"
  local v3_csv_duration="$8"
  local v3_legacy_duration="$9"
  local v22_mode="${10}"

  python3 - "$project_dir" "$project_name" "$total_test_files" "$input_rows" "$v22_rows" "$v22_duration" "$v3_json_duration" "$v3_csv_duration" "$v3_legacy_duration" "$v22_mode" <<'PY'
import csv
import json
import sys
from datetime import datetime, timezone
from pathlib import Path

project_dir = Path(sys.argv[1])
project_name = sys.argv[2]
total_test_files = int(sys.argv[3])
input_rows = int(sys.argv[4])
v22_rows = int(sys.argv[5])
v22_duration = float(sys.argv[6])
v3_json_duration = float(sys.argv[7])
v3_csv_duration = float(sys.argv[8])
v3_legacy_duration = float(sys.argv[9])
v22_mode = sys.argv[10]

v3_data = json.loads((project_dir / 'v3_results.json').read_text(encoding='utf-8'))
metadata = v3_data.get('metadata', {})
parsing_errors = metadata.get('parsingErrors', [])
if not isinstance(parsing_errors, list):
    parsing_errors = []

v3_files_analyzed = int(metadata.get('filesAnalyzed', total_test_files) or total_test_files)
v3_files_failed = int(metadata.get('filesFailed', len(parsing_errors)) or len(parsing_errors))
v3_files_success = max(v3_files_analyzed - v3_files_failed, 0)

skipped_indexes_path = project_dir / 'v22_skipped_indexes.txt'
v22_failed_files = []
if skipped_indexes_path.exists():
    skipped_indices = []
    for raw in skipped_indexes_path.read_text(encoding='utf-8').splitlines():
        text = raw.strip()
        if text.isdigit():
            skipped_indices.append(int(text))

    input_rows_data = []
    with (project_dir / 'input.csv').open('r', encoding='utf-8-sig', newline='') as handle:
        input_rows_data = list(csv.reader(handle))

    for index in skipped_indices:
        if index < 1 or index > len(input_rows_data):
            continue
        row = input_rows_data[index - 1]
        test_file = row[1] if len(row) > 1 else ''
        prod_file = row[2] if len(row) > 2 else ''
        log_path = project_dir / 'v22_row_errors' / f'row-{index}.log'
        reason = ''
        if log_path.exists():
            for line in log_path.read_text(encoding='utf-8', errors='ignore').splitlines():
                stripped = line.strip()
                if stripped:
                    reason = stripped[:500]
                    break
        v22_failed_files.append(
            {
                'rowIndex': index,
                'testFilePath': test_file,
                'productionFilePath': prod_file,
                'reason': reason,
            }
        )

if not v22_failed_files and v22_rows < input_rows:
    v22_failed_files.append(
        {
            'rowIndex': None,
            'testFilePath': '',
            'productionFilePath': '',
            'reason': 'v2.2 generated fewer rows than input; see v22_stderr.log',
        }
    )

v22_success_rate = (v22_rows / input_rows * 100.0) if input_rows else 0.0
v3_success_rate = (v3_files_success / total_test_files * 100.0) if total_test_files else 0.0

v3_failed_files = []
for item in parsing_errors:
    if isinstance(item, dict):
        v3_failed_files.append(
            {
                'filePath': item.get('filePath') or item.get('path') or '',
                'reason': item.get('message') or item.get('error') or str(item),
            }
        )
    else:
        v3_failed_files.append({'filePath': '', 'reason': str(item)})

target_smells = [
    'ConditionalTestLogic',
    'PrintStatement',
    'ConstructorInitialization',
    'SleepyTest',
]
smell_counts = {smell: 0 for smell in target_smells}

for class_result in v3_data.get('classes', []):
    class_level = class_result.get('classLevelSmells', {})
    if isinstance(class_level, dict):
        for smell in target_smells:
            detail = class_level.get(smell)
            if not isinstance(detail, dict):
                continue
            if detail.get('detected'):
                smell_counts[smell] += max(int(detail.get('count', 1) or 1), 1)

    for method_result in class_result.get('methods', []):
        method_smells = method_result.get('smells', {})
        if not isinstance(method_smells, dict):
            continue
        for smell in target_smells:
            detail = method_smells.get(smell)
            if not isinstance(detail, dict):
                continue
            if detail.get('detected'):
                smell_counts[smell] += max(int(detail.get('count', 1) or 1), 1)

new_smells_payload = {
    'project': project_name,
    'requiredSmells': target_smells,
    'counts': smell_counts,
    'detectedAtLeastOneRequiredSmell': any(value > 0 for value in smell_counts.values()),
    'detectedAllRequiredSmells': all(value > 0 for value in smell_counts.values()),
}

performance_payload = {
    'project': project_name,
    'generatedAt': datetime.now(timezone.utc).isoformat(),
    'counts': {
        'listedTestFiles': total_test_files,
        'legacyInputRows': input_rows,
        'v22OutputRows': v22_rows,
        'v3FilesAnalyzed': v3_files_analyzed,
        'v3FilesFailed': v3_files_failed,
    },
    'v22': {
        'mode': v22_mode,
        'durationSeconds': v22_duration,
    },
    'v3': {
        'jsonDurationSeconds': v3_json_duration,
        'csvDurationSeconds': v3_csv_duration,
        'legacyDurationSeconds': v3_legacy_duration,
        'analysisDurationSeconds': round(v3_json_duration + v3_csv_duration, 3),
    },
}

completeness_payload = {
    'project': project_name,
    'generatedAt': datetime.now(timezone.utc).isoformat(),
    'v22': {
        'totalFiles': input_rows,
        'successFiles': v22_rows,
        'failedFiles': v22_failed_files,
        'successRate': round(v22_success_rate, 2),
    },
    'v3': {
        'totalFiles': total_test_files,
        'successFiles': v3_files_success,
        'failedFiles': v3_failed_files,
        'successRate': round(v3_success_rate, 2),
    },
}

(project_dir / 'performance.json').write_text(
    json.dumps(performance_payload, indent=2, ensure_ascii=False) + '\n',
    encoding='utf-8',
)

(project_dir / 'completeness.json').write_text(
    json.dumps(completeness_payload, indent=2, ensure_ascii=False) + '\n',
    encoding='utf-8',
)

(project_dir / 'new_smells_validation.json').write_text(
    json.dumps(new_smells_payload, indent=2, ensure_ascii=False) + '\n',
    encoding='utf-8',
)
PY
}

process_project() {
  local name="$1"
  local url="$2"

  local project_dir="${OUTPUT_ROOT}/${name}"
  local repo_dir="${project_dir}/repo"

  mkdir -p "$project_dir"

  log "=== Processing: ${name} ==="

  if [[ "$SKIP_CLONE" == "true" ]]; then
    if [[ ! -d "${repo_dir}/.git" ]]; then
      log "ERROR: --skip-clone was provided but repo is missing: ${repo_dir}"
      return 1
    fi
    log "Reusing existing repository clone (${repo_dir})."
  else
    if [[ -d "${repo_dir}/.git" ]]; then
      log "Repository already exists; refreshing shallow clone..."
      git -C "$repo_dir" fetch --depth 1 origin >/dev/null 2>&1 || true
      git -C "$repo_dir" reset --hard FETCH_HEAD >/dev/null 2>&1 || true
    else
      git clone --depth 1 "$url" "$repo_dir"
    fi
  fi

  local test_files_list="${project_dir}/test_files.txt"
  local legacy_input_csv="${project_dir}/input.csv"
  local v22_results_csv="${project_dir}/v22_results.csv"
  local v3_results_json="${project_dir}/v3_results.json"
  local v3_results_csv="${project_dir}/v3_results.csv"
  local v3_legacy_results_csv="${project_dir}/v3_legacy_results.csv"
  local divergence_report="${project_dir}/divergence_report.json"
  local regressions_todo="${project_dir}/regressions_todo.md"

  log "Listing test files (${name})..."
  java -jar "$V3_JAR" list-tests "$repo_dir" > "$test_files_list"
  local total_test_files
  total_test_files="$(count_non_empty_lines "$test_files_list")"
  if [[ "$total_test_files" -eq 0 ]]; then
    log "ERROR: No test files found by v3 list-tests for ${name}."
    return 1
  fi

  log "Generating legacy CSV input (${name})..."
  create_legacy_input_csv "$test_files_list" "$name" "$legacy_input_csv"
  local input_rows
  input_rows="$(count_non_empty_lines "$legacy_input_csv")"

  log "Running v3 analyze (json) for ${name}..."
  local v3_json_start
  local v3_json_end
  v3_json_start="$(date +%s%N)"
  java -jar "$V3_JAR" analyze "$repo_dir" \
    --format json \
    --output "$v3_results_json" \
    --project-name "$name" \
    > "${project_dir}/v3_json_stdout.log" \
    2> "${project_dir}/v3_json_stderr.log"
  v3_json_end="$(date +%s%N)"
  local v3_json_duration
  v3_json_duration="$(duration_seconds "$v3_json_start" "$v3_json_end")"

  log "Running v3 analyze (csv) for ${name}..."
  local v3_csv_start
  local v3_csv_end
  v3_csv_start="$(date +%s%N)"
  java -jar "$V3_JAR" analyze "$repo_dir" \
    --format csv \
    --output "$v3_results_csv" \
    --project-name "$name" \
    > "${project_dir}/v3_csv_stdout.log" \
    2> "${project_dir}/v3_csv_stderr.log"
  v3_csv_end="$(date +%s%N)"
  local v3_csv_duration
  v3_csv_duration="$(duration_seconds "$v3_csv_start" "$v3_csv_end")"

  log "Running v2.2 for ${name}..."
  local v22_start
  local v22_end
  v22_start="$(date +%s%N)"

  local v22_mode="bulk"
  local v22_compare_input_csv="${legacy_input_csv}"
  local v22_success_input_csv="${project_dir}/v22_success_input.csv"

  rm -f "$v22_results_csv" "$v22_success_input_csv" "${project_dir}/v22_skipped_indexes.txt"
  if java -jar "$V22_JAR" \
    -f "$legacy_input_csv" \
    -g boolean \
    -o "$v22_results_csv" \
    > "${project_dir}/v22_stdout.log" \
    2> "${project_dir}/v22_stderr.log"; then
    cp "$legacy_input_csv" "$v22_success_input_csv"
  else
    log "v2.2 bulk execution failed for ${name}; retrying in per-row fallback mode..."
    v22_mode="row-fallback"

    mkdir -p "${project_dir}/v22_row_errors" "${project_dir}/v22_fallback_input" "${project_dir}/v22_fallback_output"
    : > "${project_dir}/v22_skipped_indexes.txt"
    : > "$v22_success_input_csv"

    local row_index=0
    local success_count=0

    while IFS= read -r row || [[ -n "$row" ]]; do
      if [[ -z "$row" ]]; then
        continue
      fi

      row_index=$((row_index + 1))
      local single_input="${project_dir}/v22_fallback_input/row-${row_index}.csv"
      local single_output="${project_dir}/v22_fallback_output/row-${row_index}.csv"
      local single_log="${project_dir}/v22_row_errors/row-${row_index}.log"

      printf '%s\n' "$row" > "$single_input"

      if java -jar "$V22_JAR" -f "$single_input" -g boolean -o "$single_output" >/dev/null 2>"$single_log"; then
        if [[ "$success_count" -eq 0 ]]; then
          cat "$single_output" > "$v22_results_csv"
        else
          tail -n +2 "$single_output" >> "$v22_results_csv"
        fi
        printf '%s\n' "$row" >> "$v22_success_input_csv"
        success_count=$((success_count + 1))
      else
        printf '%s\n' "$row_index" >> "${project_dir}/v22_skipped_indexes.txt"
      fi
    done < "$legacy_input_csv"

    if [[ "$success_count" -eq 0 ]]; then
      log "ERROR: v2.2 fallback mode could not process any rows for ${name}."
      return 1
    fi

    v22_compare_input_csv="$v22_success_input_csv"
  fi

  v22_end="$(date +%s%N)"
  local v22_duration
  v22_duration="$(duration_seconds "$v22_start" "$v22_end")"

  log "Running v3 legacy mode for direct comparison (${name})..."
  local v3_legacy_start
  local v3_legacy_end
  v3_legacy_start="$(date +%s%N)"
  java -jar "$V3_JAR" legacy "$v22_compare_input_csv" --output "$v3_legacy_results_csv" \
    > "${project_dir}/v3_legacy_stdout.log" \
    2> "${project_dir}/v3_legacy_stderr.log"
  v3_legacy_end="$(date +%s%N)"
  local v3_legacy_duration
  v3_legacy_duration="$(duration_seconds "$v3_legacy_start" "$v3_legacy_end")"

  log "Comparing v2.2 vs v3 (${name})..."
  local compare_args=(
    "$COMPARE_SCRIPT"
    "$v22_results_csv"
    "$v3_legacy_results_csv"
    --output
    "$divergence_report"
  )
  if [[ "$STRICT_REGRESSIONS" != "true" ]]; then
    compare_args+=(--allow-regressions)
  fi
  python3 "${compare_args[@]}"

  write_regression_todo "$divergence_report" "$regressions_todo" "$name"

  local v22_rows
  v22_rows="$(count_csv_rows "$v22_results_csv")"

  write_project_metrics \
    "$project_dir" \
    "$name" \
    "$total_test_files" \
    "$input_rows" \
    "$v22_rows" \
    "$v22_duration" \
    "$v3_json_duration" \
    "$v3_csv_duration" \
    "$v3_legacy_duration" \
    "$v22_mode"

  log "Done: ${name}"
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --output-dir)
      OUTPUT_ROOT="$2"
      shift 2
      ;;
    --v22-jar)
      V22_JAR="$2"
      shift 2
      ;;
    --v3-jar)
      V3_JAR="$2"
      shift 2
      ;;
    --project)
      SELECTED_PROJECTS+=("$2")
      shift 2
      ;;
    --skip-clone)
      SKIP_CLONE="true"
      shift
      ;;
    --strict-regressions)
      STRICT_REGRESSIONS="true"
      shift
      ;;
    -h|--help)
      usage
      exit 0
      ;;
    *)
      log "Unknown argument: $1"
      usage
      exit 2
      ;;
  esac
done

if [[ ! -f "$COMPARE_SCRIPT" ]]; then
  log "ERROR: compare_results.py not found: $COMPARE_SCRIPT"
  exit 2
fi

if [[ ! -f "$REPORT_SCRIPT" ]]; then
  log "ERROR: generate_report.py not found: $REPORT_SCRIPT"
  exit 2
fi

resolve_v3_jar
resolve_v22_jar

mkdir -p "$OUTPUT_ROOT"
log "Output directory: $OUTPUT_ROOT"
log "Using v2.2 jar: $V22_JAR"
log "Using v3 jar: $V3_JAR"

failures=0
for index in "${!PROJECT_NAMES[@]}"; do
  name="${PROJECT_NAMES[$index]}"
  url="${PROJECT_URLS[$index]}"

  if ! contains_selected_project "$name"; then
    continue
  fi

  if ! process_project "$name" "$url"; then
    failures=$((failures + 1))
    log "Failed project: $name"
  fi
done

log "Generating consolidated report..."
python3 "$REPORT_SCRIPT" "$OUTPUT_ROOT" --output "$OUTPUT_ROOT/CROSS_VALIDATION_REPORT.md"

if [[ "$failures" -gt 0 ]]; then
  log "Completed with failures: $failures"
  exit 1
fi

log "Cross-validation finished successfully."
log "Report: ${OUTPUT_ROOT}/CROSS_VALIDATION_REPORT.md"
