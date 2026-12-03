<#
.SYNOPSIS
    Executa testes unitários, Lint e opcionalmente testes instrumentados no BaiXols.
#>
[CmdletBinding()]
param(
    [switch]$IncludeInstrumented,
    [switch]$SkipLint
)

$ErrorActionPreference = "Stop"
$RepoRoot = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
& (Join-Path $PSScriptRoot "Setup-BaiXols.ps1") | Out-Null
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

if (-not $env:JAVA_HOME) { $env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr" }
if (-not $env:ANDROID_HOME) { $env:ANDROID_HOME = Join-Path $env:LOCALAPPDATA "Android\Sdk" }

Push-Location $RepoRoot
try {
    $tasks = @("testDebugUnitTest")
    if (-not $SkipLint) { $tasks += "lintDebug" }
    if ($IncludeInstrumented) { $tasks += "connectedDebugAndroidTest" }

    Write-Host "Executando: .\gradlew.bat $($tasks -join ' ') --no-daemon" -ForegroundColor Cyan
    & .\gradlew.bat @tasks --no-daemon
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
    Write-Host "Todos os testes solicitados passaram." -ForegroundColor Green
} finally {
    Pop-Location
}
exit 0
