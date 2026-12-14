#!/usr/bin/env bash
set -euo pipefail

ZIP_FILE="${1:-RODSER-HUB-Android-GitHub.zip}"
DEST_DIR="${2:-RodserHubRepo}"

if [ ! -f "$ZIP_FILE" ]; then
  echo "Error: No se encontro el archivo '$ZIP_FILE'."
  exit 1
fi

mkdir -p "$DEST_DIR"

if command -v unzip >/dev/null 2>&1; then
  unzip -o "$ZIP_FILE" -d "$DEST_DIR"
elif command -v python3 >/dev/null 2>&1; then
  python3 -c "import sys, zipfile; zipfile.ZipFile(sys.argv[1]).extractall(sys.argv[2])" "$ZIP_FILE" "$DEST_DIR"
else
  echo "Error: Necesitas tener instalado 'unzip' o 'python3' para extraer el ZIP."
  exit 1
fi

echo "Listo: archivos extraidos en '$DEST_DIR'."
