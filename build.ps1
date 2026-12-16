$ErrorActionPreference = 'Stop'

if (-not (Test-Path '.\assets\Unitv.apk')) {
    throw 'Coloque o APK original em assets\Unitv.apk antes de compilar.'
}

$expected = 'a35e4ef9494b1241686f86afdc83deefa0ef6bce874bab946db015cdf5f2bb16'
$actual = (Get-FileHash '.\assets\Unitv.apk' -Algorithm SHA256).Hash.ToLowerInvariant()
if ($actual -ne $expected) {
    throw "O APK não corresponde à versão validada. SHA-256 encontrado: $actual"
}

New-Item -ItemType Directory -Force '.\dist' | Out-Null
$env:GOOS = 'windows'
$env:GOARCH = 'amd64'
$env:CGO_ENABLED = '0'
go build -trimpath -ldflags='-H windowsgui -s -w' -o '.\dist\UniTV.exe' .
Write-Host 'Build concluído: dist\UniTV.exe'
