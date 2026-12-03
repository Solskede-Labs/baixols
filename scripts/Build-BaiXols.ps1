<#
.SYNOPSIS
    Compila o BaiXols (debug, release ou abiSplits).
#>
[CmdletBinding()]
param(
    [ValidateSet("debug", "release", "all")]
    [string]$Variant = "debug",
    [switch]$AbiSplits
)

$ErrorActionPreference = "Stop"
$RepoRoot = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
& (Join-Path $PSScriptRoot "Setup-BaiXols.ps1") | Out-Null
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

if (-not $env:JAVA_HOME) { $env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr" }
if (-not $env:ANDROID_HOME) { $env:ANDROID_HOME = Join-Path $env:LOCALAPPDATA "Android\Sdk" }

Push-Location $RepoRoot
try {
    $tasks = switch ($Variant) {
        "debug" { @("assembleDebug") }
        "release" { @("assembleRelease") }
        "all" { @("assembleDebug", "assembleRelease") }
    }
    $argsList = @($tasks) + @("--no-daemon")
    if ($AbiSplits) {
        $argsList += "-Pbaixols.abiSplits=true"
    }

    Write-Host "Executando: .\gradlew.bat $($argsList -join ' ')" -ForegroundColor Cyan
    & .\gradlew.bat @argsList
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
    Write-Host "Build concluído com sucesso." -ForegroundColor Green
} finally {
    Pop-Location
}
exit 0
