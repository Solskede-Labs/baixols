<#
.SYNOPSIS
    Empacota artefatos verificados em dist/ com hashes SHA-256 e verificação via apksigner.
    Não executa publicação remota e não gera senhas hardcoded.
#>
[CmdletBinding()]
param(
    [switch]$IncludeReleaseIfSigned
)

$ErrorActionPreference = "Stop"
$RepoRoot = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { Join-Path $env:LOCALAPPDATA "Android\Sdk" }
$distDir = Join-Path $RepoRoot "dist"
New-Item -ItemType Directory -Path $distDir -Force | Out-Null

# Locate latest build-tools apksigner & zipalign
$buildTools = Get-ChildItem (Join-Path $sdk "build-tools") -Directory | Sort-Object Name -Descending | Select-Object -First 1
$apksigner = if ($buildTools) { Join-Path $buildTools.FullName "apksigner.bat" } else { $null }
$zipalign = if ($buildTools) { Join-Path $buildTools.FullName "zipalign.exe" } else { $null }

# Build debug APK
& (Join-Path $PSScriptRoot "Build-BaiXols.ps1") -Variant debug
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

$debugSrc = Join-Path $RepoRoot "app\build\outputs\apk\debug\app-debug.apk"
$debugDst = Join-Path $distDir "BaiXols-1.0.0-debug.apk"
Copy-Item $debugSrc $debugDst -Force

if ($IncludeReleaseIfSigned) {
    $hasEnvKeystore = $env:BAIXOLS_KEYSTORE_PATH -and $env:BAIXOLS_KEYSTORE_PASSWORD -and $env:BAIXOLS_KEY_ALIAS -and $env:BAIXOLS_KEY_PASSWORD
    $hasPropsKeystore = Test-Path (Join-Path $RepoRoot "keystore.properties")
    if (-not ($hasEnvKeystore -or $hasPropsKeystore)) {
        Write-Warning "Keystore de release não configurado. Gerando apenas APK debug e mantendo release não publicado."
    } else {
        & (Join-Path $PSScriptRoot "Build-BaiXols.ps1") -Variant release -AbiSplits
        if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
        $arm64Src = Join-Path $RepoRoot "app\build\outputs\apk\release\app-arm64-v8a-release.apk"
        $univSrc = Join-Path $RepoRoot "app\build\outputs\apk\release\app-universal-release.apk"
        if (Test-Path $arm64Src) { Copy-Item $arm64Src (Join-Path $distDir "BaiXols-1.0.0-arm64-v8a.apk") -Force }
        if (Test-Path $univSrc) { Copy-Item $univSrc (Join-Path $distDir "BaiXols-1.0.0-universal.apk") -Force }
    }
}

$sums = [System.Collections.Generic.List[string]]::new()
Get-ChildItem $distDir -Filter "*.apk" | Sort-Object Name | ForEach-Object {
    $hash = (Get-FileHash $_.FullName -Algorithm SHA256).Hash.ToLower()
    $sums.Add("$hash  $($_.Name)")
    if ($apksigner -and (Test-Path $apksigner)) {
        Write-Host "Verificando assinatura: $($_.Name)" -ForegroundColor Cyan
        & $apksigner verify --verbose $_.FullName
        if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
    }
    if ($zipalign -and (Test-Path $zipalign)) {
        & $zipalign -c -v 4 $_.FullName | Select-Object -Last 2
        if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
    }
}

$sums | Set-Content -Path (Join-Path $distDir "SHA256SUMS.txt") -Encoding ASCII

# Prepare the future official endpoint without publishing it.
if ($IncludeReleaseIfSigned -and ($hasEnvKeystore -or $hasPropsKeystore)) {
    $gradleText = Get-Content -LiteralPath (Join-Path $RepoRoot 'app\build.gradle.kts') -Raw
    $releaseVersionCode = [int]([regex]::Match($gradleText, 'versionCode\s*=\s*(\d+)').Groups[1].Value)
    $releaseVersionName = [regex]::Match($gradleText, 'versionName\s*=\s*"([^"]+)"').Groups[1].Value
    $updateApk = Get-Item -LiteralPath (Join-Path $distDir 'BaiXols-1.0.0-universal.apk')
    $manifest = [ordered]@{
        versionName = $releaseVersionName
        versionCode = $releaseVersionCode
        channel = 'stable'
        apkUrl = "https://solskedelabs.com.br/baixols/releases/$($updateApk.Name)"
        sha256 = (Get-FileHash -LiteralPath $updateApk.FullName -Algorithm SHA256).Hash.ToLower()
        sizeBytes = $updateApk.Length
        changelog = 'Melhorias do motor, diagnostico de inicializacao e canal oficial de atualizacoes.'
        publishedAt = [DateTime]::UtcNow.ToString('o')
        minSupportedVersionCode = 1
    }
    $manifest | ConvertTo-Json | Set-Content -LiteralPath (Join-Path $distDir 'latest.json') -Encoding UTF8
}

Write-Host "Artefatos em dist/ atualizados e verificados." -ForegroundColor Green
exit 0
