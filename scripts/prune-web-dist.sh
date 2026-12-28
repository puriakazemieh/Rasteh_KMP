#!/usr/bin/env bash
set -euo pipefail
DIST_DIR="${1:-composeApp/build/dist/js/productionExecutable}"
[ -d "$DIST_DIR" ] || { echo "Dist directory not found: $DIST_DIR" >&2; exit 1; }

# 1. Remove source maps (*.map)
find "$DIST_DIR" -maxdepth 1 -type f -name '*.map' -print -delete

# 2. Remove duplicate *.wasm files identical to skiko.wasm
if [ -f "$DIST_DIR/skiko.wasm" ]; then
  SKIKO_SHA="$(sha256sum "$DIST_DIR/skiko.wasm" | awk '{print $1}')"
  for f in "$DIST_DIR"/*.wasm; do
    [ "$(basename "$f")" = "skiko.wasm" ] && continue
    if [ "$(sha256sum "$f" | awk '{print $1}')" = "$SKIKO_SHA" ]; then
      echo "Removing duplicate wasm: $f"
      rm -f "$f"
    fi
  done
fi

ls -lhS "$DIST_DIR"
