param(
    [string]$DistDir = "composeApp\build\dist\js\productionExecutable",
    [switch]$SkipPrecompress
)
$ErrorActionPreference = "Stop"

if (-not (Test-Path $DistDir)) {
    throw "Dist directory not found: $DistDir"
}

$removedBytes = 0L
$removedFiles = @()

# 1. Remove source maps (*.map) from public production distribution
Get-ChildItem -Path $DistDir -Filter "*.map" -File | ForEach-Object {
    $removedBytes += $_.Length
    $removedFiles += $_.Name
    Remove-Item $_.FullName -Force
}

# 2. Remove duplicate *.wasm files that are byte-for-byte identical to skiko.wasm
$skikoPath = Join-Path $DistDir "skiko.wasm"
if (Test-Path $skikoPath) {
    $skikoHash = (Get-FileHash $skikoPath -Algorithm SHA256).Hash
    Get-ChildItem -Path $DistDir -Filter "*.wasm" -File | Where-Object { $_.Name -ne "skiko.wasm" } | ForEach-Object {
        $hash = (Get-FileHash $_.FullName -Algorithm SHA256).Hash
        if ($hash -eq $skikoHash) {
            $removedBytes += $_.Length
            $removedFiles += $_.Name
            Remove-Item $_.FullName -Force
        }
    }
}

# 3. Remove stale precompressed sidecars before regenerating
Get-ChildItem -Path $DistDir -File | Where-Object { $_.Name -match '\.(br|gz)$' } | Remove-Item -Force

# 4. Inject split-chunk <script> tags into dist/index.html in deterministic order before composeApp.js
$chunkOrder = @("composeApp-vendors-kotlin.js", "composeApp-vendors-compose.js", "composeApp-feature-admin.js", "composeApp-feature-bazaar.js")
$presentChunks = @()
foreach ($name in $chunkOrder) {
    if (Test-Path (Join-Path $DistDir $name)) { $presentChunks += $name }
}
Get-ChildItem -Path $DistDir -Filter "composeApp-*.js" -File | Sort-Object Name | ForEach-Object {
    if ($presentChunks -notcontains $_.Name) { $presentChunks += $_.Name }
}

$indexPath = Join-Path $DistDir "index.html"
if (Test-Path $indexPath) {
    $html = [System.IO.File]::ReadAllText($indexPath)
    # Remove any previously injected split-chunk script tags
    $html = [regex]::Replace($html, '<script[^>]+src="/composeApp-[^"]+\.js"[^>]*></script>\r?\n?', '')
    if ($presentChunks.Count -gt 0) {
        $tags = ($presentChunks | ForEach-Object { "<script type=`"application/javascript`" src=`"/$_`"></script>" }) -join "`n"
        $target = '<script type="application/javascript" src="/composeApp.js"></script>'
        if ($html.Contains($target)) {
            $html = $html.Replace($target, "$tags`n$target")
        }
    }
    [System.IO.File]::WriteAllText($indexPath, $html, [System.Text.UTF8Encoding]::new($false))
}

"PRUNED_FILES=$($removedFiles -join ',')"
"PRUNED_BYTES=$removedBytes"
"SPLIT_CHUNKS=$($presentChunks -join ',')"

# 5. Precompress static assets to Brotli (.br q11) and Gzip (.gz q9) via Node zlib
if (-not $SkipPrecompress -and (Get-Command node -ErrorAction SilentlyContinue)) {
    $nodeScript = @'
const fs = require('fs');
const path = require('path');
const zlib = require('zlib');
const dist = process.argv[1];
const exts = new Set(['.js', '.mjs', '.wasm', '.ttf', '.css', '.html']);
const files = fs.readdirSync(dist)
    .map(name => ({ name, full: path.join(dist, name) }))
    .filter(f => fs.statSync(f.full).isFile() && exts.has(path.extname(f.name)));
let rawTotal = 0, gzTotal = 0, brTotal = 0;
console.log('PRECOMPRESSED_ASSETS:');
for (const f of files.sort((a, b) => fs.statSync(b.full).size - fs.statSync(a.full).size)) {
    const buf = fs.readFileSync(f.full);
    const gz = zlib.gzipSync(buf, { level: 9 });
    const br = zlib.brotliCompressSync(buf, {
        params: {
            [zlib.constants.BROTLI_PARAM_QUALITY]: 11,
            [zlib.constants.BROTLI_PARAM_MODE]: f.name.endsWith('.wasm')
                ? zlib.constants.BROTLI_MODE_GENERIC
                : zlib.constants.BROTLI_MODE_TEXT,
        },
    });
    fs.writeFileSync(f.full + '.gz', gz);
    fs.writeFileSync(f.full + '.br', br);
    const isCritical = f.name !== 'skikod8.mjs' && f.name !== 'js-reexport-symbols.mjs';
    if (isCritical) {
        rawTotal += buf.length;
        gzTotal += gz.length;
        brTotal += br.length;
    }
    const gzPct = ((gz.length / buf.length) * 100).toFixed(1);
    const brPct = ((br.length / buf.length) * 100).toFixed(1);
    console.log(`${f.name.padEnd(32)} raw=${String(buf.length).padStart(10)} gz=${String(gz.length).padStart(9)} (${gzPct}%) br=${String(br.length).padStart(9)} (${brPct}%)`);
}
console.log(`CRITICAL_TOTAL raw=${rawTotal} gz=${gzTotal} br=${brTotal}`);
'@
    node -e $nodeScript $DistDir
} else {
    "REMAINING_FILES:"
    Get-ChildItem -Path $DistDir -File | Sort-Object Length -Descending | ForEach-Object {
        "{0,-32} {1,10}" -f $_.Name, $_.Length
    }
}
