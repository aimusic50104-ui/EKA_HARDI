#!/usr/bin/env bash
set -euo pipefail
PDF="${1:?Usage: audit-pdf-vector.sh path/to/file.pdf}"
command -v pdfimages >/dev/null || { echo "ERROR: pdfimages (Poppler) is required" >&2; exit 2; }
command -v pdffonts >/dev/null || { echo "ERROR: pdffonts (Poppler) is required" >&2; exit 2; }
command -v pdftotext >/dev/null || { echo "ERROR: pdftotext (Poppler) is required" >&2; exit 2; }
[[ -s "$PDF" ]] || { echo "ERROR: PDF not found or empty: $PDF" >&2; exit 2; }
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
pdfimages -list "$PDF" > "$TMP/images.txt"
cat "$TMP/images.txt"
if awk '/^[[:space:]]*[0-9]+[[:space:]]+[0-9]+[[:space:]]/ { found=1 } END { exit !found }' "$TMP/images.txt"; then
  echo "FAIL: PDF contains raster image XObjects; not 100% vector." >&2
  exit 1
fi
pdffonts "$PDF" | tee "$TMP/fonts.txt"
pdftotext "$PDF" "$TMP/text.txt"
if [[ ! -s "$TMP/text.txt" ]]; then
  echo "FAIL: no extractable text found." >&2
  exit 1
fi
echo "PASS: no raster image XObjects and text extraction succeeded. Review pdffonts output for embedded fonts."
