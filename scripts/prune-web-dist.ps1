param(
    [string]$DistDir = "composeApp\build\dist\js\productionExecutable"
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

"PRUNED_FILES=$($removedFiles -join ',')"
"PRUNED_BYTES=$removedBytes"
"REMAINING_FILES:"
Get-ChildItem -Path $DistDir -File | Sort-Object Length -Descending | ForEach-Object {
    "{0,-28} {1,10}" -f $_.Name, $_.Length
}
