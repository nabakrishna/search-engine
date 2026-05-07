#!/usr/bin/env bash
# ─────────────────────────────────────────────────────────────────────────────
# build_and_run.sh  –  Compile and launch the Tiny Search Engine
# Fixed: handles paths with spaces (common on Windows via Git Bash)
# ─────────────────────────────────────────────────────────────────────────────
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SRC_DIR="$SCRIPT_DIR/src/main/java"
OUT_DIR="$SCRIPT_DIR/out"
DOCS_DIR="${1:-$SCRIPT_DIR/docs}"

echo "──────────────────────────────────────────"
echo "  Tiny Search Engine – Build & Run"
echo "──────────────────────────────────────────"
echo

# 1. Compile
mkdir -p "$OUT_DIR"
echo "[1/2] Compiling Java sources..."

# Write all .java file paths into a temporary argfile (one path per line,
# quoted). This safely handles directory paths that contain spaces.
ARGFILE=$(mktemp /tmp/javac_sources_XXXXXX.txt)
find "$SRC_DIR" -name "*.java" > "$ARGFILE"

# javac @argfile reads source paths from the file – no xargs, no space issues.
javac -d "$OUT_DIR" @"$ARGFILE"
rm -f "$ARGFILE"

echo "      Compiled to: $OUT_DIR"
echo

# 2. Run
echo "[2/2] Starting engine with docs folder: $DOCS_DIR"
echo
java -cp "$OUT_DIR" com.tinysearch.Main "$DOCS_DIR"