<#
.SYNOPSIS
    Coleta diagnósticos locais (versões, ADB, logcat filtrado do BaiXols) sem expor segredos.
#>
[CmdletBinding()]
param(
    [string]$OutputDir = "evidence"
)

$ErrorActionPreference = "Stop"
$RepoRoot = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
$outPath = Join-Path $RepoRoot $OutputDir
New-Item -ItemType Directory -Path $outPath -Force | Out-Null

$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { Join-Path $env:LOCALAPPDATA "Android\Sdk" }
$adb = Join-Path $sdk "platform-tools\adb.exe"
$diagFile = Join-Path $outPath "diagnostics-$(Get-Date -Format 'yyyyMMdd-HHmmss').txt"

$lines = [System.Collections.Generic.List[string]]::new()
$lines.Add("=== BaiXols Local Diagnostics ===")
$lines.Add("Timestamp: $(Get-Date -Format o)")
$lines.Add("OS: $([System.Environment]::OSVersion.VersionString)")

if (Test-Path $adb) {
    $lines.Add("`n--- ADB Devices ---")
    $lines.Add((& $adb devices -l 2>&1 | Out-String).Trim())
    $online = (& $adb devices) | Where-Object { $_ -match "\tdevice$" }
    if ($online) {
        $lines.Add("`n--- App Package Info ---")
        $lines.Add((& $adb shell dumpsys package br.com.solskedelabs.baixols 2>&1 | Select-String "versionCode|versionName|firstInstallTime" | Out-String).Trim())
        $lines.Add("`n--- Filtered Logcat (BaiXols) ---")
        $lines.Add((& $adb logcat -d -t 200 -s BaiXolsGateZero:V AndroidRuntime:E 2>&1 | Out-String).Trim())
    }
} else {
    $lines.Add("ADB não encontrado.")
}

$lines | Set-Content -Path $diagFile -Encoding UTF8
Write-Host "Diagnóstico salvo em $diagFile" -ForegroundColor Green
exit 0
