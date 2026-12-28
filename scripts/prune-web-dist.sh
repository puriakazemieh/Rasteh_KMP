#!/usr/bin/env bash
set -euo pipefail
DIST_DIR="${1:-composeApp/build/dist/js/productionExecutable}"
[ -d "$DIST_DIR" ] || { echo "Dist directory not found: $DIST_DIR" >&2; exit 1; }

# 1. Remove source maps (*.map) and stale sidecars (*.br, *.gz)
find "$DIST_DIR" -maxdepth 1 -type f \( -name '*.map' -o -name '*.br' -o -name '*.gz' \) -print -delete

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

# 3. Inject split-chunk <script> tags into dist/index.html & precompress .br/.gz via node
if command -v node >/dev/null 2>&1; then
  node - "$DIST_DIR" <<'EOF'
const fs = require('fs');
const path = require('path');
const zlib = require('zlib');
const dist = process.argv[2];
const order = ['composeApp-vendors-kotlin.js', 'composeApp-vendors-compose.js', 'composeApp-feature-admin.js', 'composeApp-feature-bazaar.js'];
const chunks = order.filter(n => fs.existsSync(path.join(dist, n)));
for (const name of fs.readdirSync(dist).sort()) {
  if (/^composeApp-.+\.js$/.test(name) && !chunks.includes(name)) chunks.push(name);
}
const indexPath = path.join(dist, 'index.html');
if (fs.existsSync(indexPath)) {
  let html = fs.readFileSync(indexPath, 'utf8').replace(/<script[^>]+src="\/composeApp-[^"]+\.js"[^>]*><\/script>\r?\n?/g, '');
  if (chunks.length) {
    const tags = chunks.map(n => `<script type="application/javascript" src="/${n}"></script>`).join('\n');
    const target = '<script type="application/javascript" src="/composeApp.js"></script>';
    if (html.includes(target)) html = html.replace(target, `${tags}\n${target}`);
  }
  fs.writeFileSync(indexPath, html, 'utf8');
}
const exts = new Set(['.js', '.mjs', '.wasm', '.ttf', '.css', '.html']);
for (const name of fs.readdirSync(dist)) {
  const full = path.join(dist, name);
  if (!fs.statSync(full).isFile() || !exts.has(path.extname(name))) continue;
  const buf = fs.readFileSync(full);
  fs.writeFileSync(full + '.gz', zlib.gzipSync(buf, { level: 9 }));
  fs.writeFileSync(full + '.br', zlib.brotliCompressSync(buf, {
    params: { [zlib.constants.BROTLI_PARAM_QUALITY]: 11 },
  }));
}
console.log('SPLIT_CHUNKS=' + chunks.join(','));
EOF
fi

ls -lhS "$DIST_DIR"
