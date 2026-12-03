<#
.SYNOPSIS
    Instala o APK do BaiXols via ADB em dispositivo ou emulador conectado.
#>
[CmdletBinding()]
param(
    [string]$ApkPath = "app\build\outputs\apk\debug\app-debug.apk"
)

$ErrorActionPreference = "Stop"
$RepoRoot = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { Join-Path $env:LOCALAPPDATA "Android\Sdk" }
$adb = Join-Path $sdk "platform-tools\adb.exe"

if (-not (Test-Path $adb)) {
    Write-Error "adb.exe não encontrado em $adb."
    exit 1
}

$resolvedApk = if ([System.IO.Path]::IsPathRooted($ApkPath)) { $ApkPath } else { Join-Path $RepoRoot $ApkPath }
if (-not (Test-Path $resolvedApk)) {
    Write-Error "APK não encontrado: $resolvedApk. Execute Build-BaiXols.ps1 primeiro."
    exit 1
}

$devices = (& $adb devices) | Where-Object { $_ -match "\tdevice$" }
if (-not $devices) {
    Write-Error "Nenhum dispositivo ou emulador Android online encontrado via adb devices."
    exit 1
}

Write-Host "Instalando $resolvedApk..." -ForegroundColor Cyan
& $adb install -r $resolvedApk
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host "Abrindo BaiXols..." -ForegroundColor Green
& $adb shell am start -n "br.com.solskedelabs.baixols/.MainActivity"
exit $LASTEXITCODE
