#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
OUT="$(mktemp -d)"
trap 'rm -rf "$OUT"' EXIT
kotlinc \
  "$ROOT/app/src/main/java/com/aimusic/surat/PageFormat.kt" \
  "$ROOT/tools/PageFormatChecks.kt" \
  -include-runtime -d "$OUT/page-format-checks.jar"
java -jar "$OUT/page-format-checks.jar"
