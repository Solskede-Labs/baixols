<#
.SYNOPSIS
    Valida pré-requisitos locais (JDK, Android SDK, Gradle Wrapper, ADB) para o BaiXols.
#>
[CmdletBinding()]
param()

$ErrorActionPreference = "Stop"
$RepoRoot = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path

Write-Host "=== Setup BaiXols ===" -ForegroundColor Green
Write-Host "Workspace: $RepoRoot"

# Locate JDK
$javaHome = $env:JAVA_HOME
if (-not $javaHome -or -not (Test-Path (Join-Path $javaHome "bin\java.exe"))) {
    $jbr = "C:\Program Files\Android\Android Studio\jbr"
    if (Test-Path (Join-Path $jbr "bin\java.exe")) {
        $javaHome = $jbr
    }
}
if (-not $javaHome -or -not (Test-Path (Join-Path $javaHome "bin\java.exe"))) {
    Write-Error "JDK não encontrado. Defina JAVA_HOME (Java 17 ou 21) ou instale o Android Studio."
    exit 1
}
$env:JAVA_HOME = $javaHome
Write-Host "[OK] JAVA_HOME: $javaHome"

# Locate Android SDK
$sdk = $env:ANDROID_HOME
if (-not $sdk -or -not (Test-Path $sdk)) {
    $defaultSdk = Join-Path $env:LOCALAPPDATA "Android\Sdk"
    if (Test-Path $defaultSdk) { $sdk = $defaultSdk }
}
if (-not $sdk -or -not (Test-Path (Join-Path $sdk "platforms\android-36"))) {
    Write-Error "Android SDK (platforms/android-36) não encontrado. Defina ANDROID_HOME."
    exit 1
}
$env:ANDROID_HOME = $sdk
Write-Host "[OK] ANDROID_HOME: $sdk"

# Ensure local.properties exists cleanly
$localProps = Join-Path $RepoRoot "local.properties"
$escapedSdk = ($sdk -replace '\\', '/') -replace ':', '\:'
"sdk.dir=$escapedSdk" | Set-Content -Path $localProps -Encoding ASCII
Write-Host "[OK] local.properties atualizado."

# Verify Gradle wrapper
$gradlew = Join-Path $RepoRoot "gradlew.bat"
if (-not (Test-Path $gradlew)) {
    Write-Error "gradlew.bat não encontrado em $RepoRoot."
    exit 1
}
Write-Host "[OK] Gradle Wrapper encontrado."

# Verify ADB
$adb = Join-Path $sdk "platform-tools\adb.exe"
if (Test-Path $adb) {
    Write-Host "[OK] ADB disponível: $adb"
    & $adb devices
} else {
    Write-Warning "ADB não encontrado em platform-tools."
}

# Verify bundled engine assets
$ytdlpBin = Join-Path $RepoRoot "app\src\main\assets\engine\yt-dlp"
if (Test-Path $ytdlpBin) {
    Write-Host "[OK] Binário yt-dlp embarcado ($((Get-Item $ytdlpBin).Length) bytes)."
} else {
    Write-Warning "Binário yt-dlp não encontrado em app\src\main\assets\engine\yt-dlp."
}

Write-Host "Setup concluído com sucesso." -ForegroundColor Green
exit 0
