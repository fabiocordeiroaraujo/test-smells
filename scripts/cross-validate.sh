#!/usr/bin/env bash
set -euo pipefail

usage() {
  cat <<'USAGE'
Usage:
  scripts/cross-validate.sh <PROJECT_PATH> [options]

Options:
  --output-dir <path>       Output directory for generated artifacts
  --v22-jar <path>          Path to TestSmellDetector v2.2 JAR
  --v3-jar <path>           Path to TestSmellDetector v3 CLI JAR
  --allow-regressions       Do not fail even if regressions are found
  -h, --help                Show this help message
USAGE
}

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
WORKSPACE_ROOT="$(cd "$REPO_ROOT/../../.." && pwd)"

PROJECT_PATH=""
OUTPUT_ROOT="${REPO_ROOT}/cross-validation-reports"
ALLOW_REGRESSIONS="false"
V22_PROJECT_DIR="${WORKSPACE_ROOT}/extra-code/TestSmellDetector-2.2"
V22_JAR="${V22_JAR:-${V22_PROJECT_DIR}/target/TestSmellDetector-0.1-jar-with-dependencies.jar}"
V3_JAR="${V3_JAR:-${REPO_ROOT}/testsmell-cli/target/testsmell-cli-3.0.0.jar}"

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
    --allow-regressions)
      ALLOW_REGRESSIONS="true"
      shift
      ;;
    -h|--help)
      usage
      exit 0
      ;;
    -*)
      echo "Unknown option: $1" >&2
      usage
      exit 2
      ;;
    *)
      if [[ -z "$PROJECT_PATH" ]]; then
        PROJECT_PATH="$1"
      else
        echo "Unexpected argument: $1" >&2
        usage
        exit 2
      fi
      shift
      ;;
  esac
done

if [[ -z "$PROJECT_PATH" ]]; then
  echo "PROJECT_PATH is required." >&2
  usage
  exit 2
fi

if [[ ! -d "$PROJECT_PATH" ]]; then
  echo "Project path does not exist or is not a directory: $PROJECT_PATH" >&2
  exit 2
fi

ensure_v3_jar() {
  if [[ -f "$V3_JAR" ]]; then
    return
  fi

  echo "[info] v3 jar not found; building testsmell-cli..."
  (
    cd "$REPO_ROOT"
    mvn -q -pl testsmell-cli -am -DskipTests clean package
  )

  if [[ ! -f "$V3_JAR" ]]; then
    local fallback
    fallback="$(find "$REPO_ROOT/testsmell-cli/target" -maxdepth 1 -type f -name 'testsmell-cli-*.jar' | head -n 1 || true)"
    if [[ -n "$fallback" ]]; then
      V3_JAR="$fallback"
    fi
  fi

  if [[ ! -f "$V3_JAR" ]]; then
    echo "Unable to locate v3 jar after build." >&2
    exit 2
  fi
}

ensure_v22_jar() {
  if [[ -f "$V22_JAR" ]]; then
    return
  fi

  if [[ ! -d "$V22_PROJECT_DIR" ]]; then
    echo "v2.2 project directory not found: $V22_PROJECT_DIR" >&2
    exit 2
  fi

  echo "[info] v2.2 jar not found; building TestSmellDetector-2.2..."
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

  if [[ ! -f "$V22_JAR" ]]; then
    local fallback
    fallback="$(find "$V22_PROJECT_DIR/target" -maxdepth 1 -type f -name '*jar-with-dependencies.jar' | head -n 1 || true)"
    if [[ -n "$fallback" ]]; then
      V22_JAR="$fallback"
    fi
  fi

  if [[ ! -f "$V22_JAR" ]]; then
    echo "Unable to locate v2.2 jar after build." >&2
    exit 2
  fi
}

ensure_v3_jar
ensure_v22_jar

mkdir -p "$OUTPUT_ROOT"
RUN_ID="$(date +%Y%m%d_%H%M%S)"
PROJECT_NAME="$(basename "$PROJECT_PATH")"
WORK_DIR="${OUTPUT_ROOT}/${PROJECT_NAME}_${RUN_ID}"
mkdir -p "$WORK_DIR"

TEST_FILES_LIST="${WORK_DIR}/test-files.txt"
LEGACY_INPUT_CSV="${WORK_DIR}/legacy-input.csv"
V22_RESULTS_CSV="${WORK_DIR}/v22-results.csv"
V3_RESULTS_CSV="${WORK_DIR}/v3-results.csv"
REPORT_JSON="${WORK_DIR}/report.json"
V22_SKIPPED_ROWS="${WORK_DIR}/v22-skipped-rows.csv"
V22_ROW_ERRORS_DIR="${WORK_DIR}/v22-row-errors"
INPUT_FOR_V3="$LEGACY_INPUT_CSV"

echo "[1/5] Listing test files with v3..."
if ! java -jar "$V3_JAR" list-tests "$PROJECT_PATH" > "$TEST_FILES_LIST"; then
  exit_code=$?
  echo "list-tests failed with exit code ${exit_code}." >&2
  exit "$exit_code"
fi

echo "[2/5] Generating legacy CSV input..."
python3 - "$TEST_FILES_LIST" "$PROJECT_NAME" "$LEGACY_INPUT_CSV" <<'PY'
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

  # Legacy v2.2 is unstable when production path is empty; use test file as safe fallback.
  return str(test_path)

rows = []
for raw in list_path.read_text(encoding='utf-8').splitlines():
    path = raw.strip()
    if not path:
        continue
    test_path = Path(path)
    rows.append((project_name, str(test_path), guess_production_path(test_path)))

if not rows:
    raise SystemExit("No test files listed; cannot build legacy input CSV.")

output_path.parent.mkdir(parents=True, exist_ok=True)
with output_path.open('w', encoding='utf-8', newline='') as handle:
    writer = csv.writer(handle)
    writer.writerows(rows)
PY

echo "[3/5] Running TestSmellDetector v2.2..."
if java -jar "$V22_JAR" -f "$LEGACY_INPUT_CSV" -g boolean -o "$V22_RESULTS_CSV"; then
  echo "[info] v2.2 bulk execution succeeded."
else
  echo "[warn] v2.2 bulk execution failed; retrying in per-row fallback mode..."

  mkdir -p "$V22_ROW_ERRORS_DIR"
  : > "$V22_SKIPPED_ROWS"

  TMP_INPUT_DIR="${WORK_DIR}/v22-fallback-input"
  TMP_OUTPUT_DIR="${WORK_DIR}/v22-fallback-output"
  mkdir -p "$TMP_INPUT_DIR" "$TMP_OUTPUT_DIR"

  SUCCESS_INPUT="${WORK_DIR}/legacy-input-v22-success.csv"
  : > "$SUCCESS_INPUT"

  header_written="false"
  row_index=0
  success_count=0
  skipped_count=0

  while IFS= read -r row || [[ -n "$row" ]]; do
    if [[ -z "$row" ]]; then
      continue
    fi

    row_index=$((row_index + 1))
    single_input="${TMP_INPUT_DIR}/row-${row_index}.csv"
    single_output="${TMP_OUTPUT_DIR}/row-${row_index}.csv"
    single_err="${V22_ROW_ERRORS_DIR}/row-${row_index}.log"

    printf '%s\n' "$row" > "$single_input"

    if java -jar "$V22_JAR" -f "$single_input" -g boolean -o "$single_output" >/dev/null 2>"$single_err"; then
      if [[ "$header_written" == "false" ]]; then
        cat "$single_output" > "$V22_RESULTS_CSV"
        header_written="true"
      else
        tail -n +2 "$single_output" >> "$V22_RESULTS_CSV"
      fi

      printf '%s\n' "$row" >> "$SUCCESS_INPUT"
      success_count=$((success_count + 1))
    else
      printf '%s\n' "$row" >> "$V22_SKIPPED_ROWS"
      skipped_count=$((skipped_count + 1))
    fi
  done < "$LEGACY_INPUT_CSV"

  if [[ "$success_count" -eq 0 ]]; then
    echo "v2.2 fallback mode could not process any rows." >&2
    exit 2
  fi

  INPUT_FOR_V3="$SUCCESS_INPUT"
  echo "[info] v2.2 fallback mode: processed=${success_count}, skipped=${skipped_count}."
fi

echo "[4/5] Running TestSmellDetector v3 (legacy mode)..."
java -jar "$V3_JAR" legacy "$INPUT_FOR_V3" --output "$V3_RESULTS_CSV"

echo "[5/5] Comparing results..."
COMPARE_ARGS=("$SCRIPT_DIR/compare_results.py" "$V22_RESULTS_CSV" "$V3_RESULTS_CSV" "--output" "$REPORT_JSON")
if [[ "$ALLOW_REGRESSIONS" == "true" ]]; then
  COMPARE_ARGS+=("--allow-regressions")
fi
python3 "${COMPARE_ARGS[@]}"

echo "Cross-validation completed."
echo "- v2.2 CSV: $V22_RESULTS_CSV"
echo "- v3 CSV:   $V3_RESULTS_CSV"
echo "- report:   $REPORT_JSON"
