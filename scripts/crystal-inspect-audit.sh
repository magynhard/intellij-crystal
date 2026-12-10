#!/usr/bin/env bash
# Programmatic Crystal diagnostic audit for external projects.
#
# Runs headless IntelliJ Platform DaemonCodeAnalyzer passes (parser errors,
# annotators, Ameba external annotator, Crystal inspections, and injected
# Crystal fragments) via Gradle's `diagnosticAudit` task against an arbitrary
# Crystal project directory (Git or non-Git, with or without lib/ symlinks).
# No RubyMine installation or commercial license key is required.
#
# Usage:
#   scripts/crystal-inspect-audit.sh <project-dir> [options]
#
# Options:
#   --subdir <relpath>           Audit only files under <relpath> (project root stays indexed)
#   --output <dir>               Output directory for report.txt, diagnostics.tsv, diagnostics.json
#   --crystal <path>             Path to the crystal executable
#   --no-ameba                   Disable Ameba external annotator during the audit
#   --include-platform           Keep non-Crystal platform inspections enabled
#   --include-parse-inspection   Also enable CrystalParseError batch inspection
#   --fail-on <level>            Fail threshold: none (default), error, warning, any
#   -h, --help                   Show this usage message
set -euo pipefail

usage() {
  cat <<'EOF'
Usage: scripts/crystal-inspect-audit.sh <project-dir> [--subdir <relpath>] [--output <dir>] [--crystal <path>] [--no-ameba] [--include-platform] [--include-parse-inspection] [--fail-on none|error|warning|any]
EOF
}

resolve_existing_dir() {
  python3 - "$1" <<'EOF'
import os
import sys
print(os.path.realpath(sys.argv[1]))
EOF
}

resolve_abs_path() {
  python3 - "$1" <<'EOF'
import os
import sys
print(os.path.abspath(sys.argv[1]))
EOF
}

sanitize_name() {
  python3 - "$1" <<'EOF'
import os
import re
import sys
base = os.path.basename(sys.argv[1].rstrip(os.sep))
sanitized = re.sub(r"[^A-Za-z0-9._-]", "_", base)
print(sanitized or "project")
EOF
}

PROJECT_DIR_ARG=""
SUBDIR_ARG=""
OUTPUT_DIR_ARG=""
CRYSTAL_PATH_ARG=""
AMEBA_ENABLED="true"
INCLUDE_PLATFORM="false"
INCLUDE_PARSE_INSPECTION="false"
FAIL_ON="none"

while (( $# > 0 )); do
  case "$1" in
    -h|--help)
      usage
      exit 0
      ;;
    --subdir)
      if (( $# < 2 )) || [[ -z "$2" ]]; then
        echo "Missing value for --subdir" >&2
        usage >&2
        exit 2
      fi
      SUBDIR_ARG="$2"
      shift 2
      ;;
    --output)
      if (( $# < 2 )) || [[ -z "$2" ]]; then
        echo "Missing value for --output" >&2
        usage >&2
        exit 2
      fi
      OUTPUT_DIR_ARG="$2"
      shift 2
      ;;
    --crystal)
      if (( $# < 2 )) || [[ -z "$2" ]]; then
        echo "Missing value for --crystal" >&2
        usage >&2
        exit 2
      fi
      CRYSTAL_PATH_ARG="$2"
      shift 2
      ;;
    --no-ameba)
      AMEBA_ENABLED="false"
      shift
      ;;
    --include-platform)
      INCLUDE_PLATFORM="true"
      shift
      ;;
    --include-parse-inspection)
      INCLUDE_PARSE_INSPECTION="true"
      shift
      ;;
    --fail-on)
      if (( $# < 2 )) || [[ -z "$2" ]]; then
        echo "Missing value for --fail-on" >&2
        usage >&2
        exit 2
      fi
      FAIL_ON="$2"
      shift 2
      ;;
    -*)
      echo "Unknown option: $1" >&2
      usage >&2
      exit 2
      ;;
    *)
      if [[ -n "$PROJECT_DIR_ARG" ]]; then
        echo "Unexpected extra argument: $1" >&2
        usage >&2
        exit 2
      fi
      PROJECT_DIR_ARG="$1"
      shift
      ;;
  esac
done

if [[ -z "$PROJECT_DIR_ARG" ]]; then
  echo "Missing required <project-dir> argument" >&2
  usage >&2
  exit 2
fi

case "$FAIL_ON" in
  none|error|warning|any) ;;
  *)
    echo "Invalid --fail-on value '$FAIL_ON'; expected none|error|warning|any" >&2
    exit 2
    ;;
esac

if [[ ! -d "$PROJECT_DIR_ARG" ]]; then
  echo "Project directory does not exist: $PROJECT_DIR_ARG" >&2
  exit 2
fi

PROJECT_DIR="$(resolve_existing_dir "$PROJECT_DIR_ARG")"
if [[ "$PROJECT_DIR" == "/" ]]; then
  echo "Refusing to inspect the filesystem root" >&2
  exit 2
fi

if [[ -n "$SUBDIR_ARG" ]]; then
  if [[ "$SUBDIR_ARG" == /* ]] || [[ "$SUBDIR_ARG" == *".."* ]]; then
    echo "Invalid --subdir '$SUBDIR_ARG'; must be a relative path inside <project-dir>" >&2
    exit 2
  fi
  if [[ ! -e "$PROJECT_DIR/$SUBDIR_ARG" ]]; then
    echo "Subdir does not exist under project root: $PROJECT_DIR/$SUBDIR_ARG" >&2
    exit 2
  fi
fi

OUTPUT_DIR=""
if [[ -n "$OUTPUT_DIR_ARG" ]]; then
  OUTPUT_DIR="$(resolve_abs_path "$OUTPUT_DIR_ARG")"
fi

CRYSTAL_PATH=""
if [[ -n "$CRYSTAL_PATH_ARG" ]]; then
  if [[ ! -e "$CRYSTAL_PATH_ARG" || -d "$CRYSTAL_PATH_ARG" || ! -x "$CRYSTAL_PATH_ARG" ]]; then
    echo "Crystal executable does not exist or is not executable: $CRYSTAL_PATH_ARG" >&2
    exit 2
  fi
  CRYSTAL_PATH="$(resolve_existing_dir "$CRYSTAL_PATH_ARG")"
fi

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
GRADLEW_BIN="${CRYSTAL_AUDIT_GRADLEW:-$REPO_ROOT/gradlew}"
if [[ ! -x "$GRADLEW_BIN" ]]; then
  echo "Gradle wrapper is not executable: $GRADLEW_BIN" >&2
  exit 2
fi

if [[ -z "$OUTPUT_DIR" ]]; then
  PROJECT_NAME="$(sanitize_name "$PROJECT_DIR")"
  OUTPUT_DIR="$REPO_ROOT/build/reports/diagnostic-audit/$PROJECT_NAME"
fi

GRADLE_ARGS=(
  "diagnosticAudit"
  "--console=plain"
  "-q"
  "-PcrystalAuditRoot=$PROJECT_DIR"
  "-PcrystalAuditReportDir=$OUTPUT_DIR"
  "-PcrystalAuditAmeba=$AMEBA_ENABLED"
  "-PcrystalAuditIncludePlatform=$INCLUDE_PLATFORM"
  "-PcrystalAuditIncludeParseInspection=$INCLUDE_PARSE_INSPECTION"
  "-PcrystalAuditFailOn=$FAIL_ON"
)
if [[ -n "$SUBDIR_ARG" ]]; then
  GRADLE_ARGS+=("-PcrystalAuditSubdir=$SUBDIR_ARG")
fi
if [[ -n "$CRYSTAL_PATH" ]]; then
  GRADLE_ARGS+=("-PcrystalAuditCrystalPath=$CRYSTAL_PATH")
fi

GRADLE_LOG="$(mktemp)"
cleanup() {
  rm -f -- "$GRADLE_LOG"
}
trap cleanup EXIT

rm -f -- "$OUTPUT_DIR/report.txt" "$OUTPUT_DIR/diagnostics.tsv" "$OUTPUT_DIR/diagnostics.json"

set +e
(cd "$REPO_ROOT" && "$GRADLEW_BIN" "${GRADLE_ARGS[@]}") >"$GRADLE_LOG" 2>&1
GRADLE_STATUS=$?
set -e

if [[ -f "$OUTPUT_DIR/report.txt" ]]; then
  cat "$OUTPUT_DIR/report.txt"
  echo "Reports written to: $OUTPUT_DIR"
  if [[ "$GRADLE_STATUS" -ne 0 ]]; then
    echo "Audit failed threshold or runner check (exit $GRADLE_STATUS)" >&2
    exit 1
  fi
  exit 0
fi

cat "$GRADLE_LOG" >&2
exit 1
