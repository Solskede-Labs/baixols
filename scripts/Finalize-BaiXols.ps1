<# Run once with -CreateKeystore. On subsequent releases omit that switch. #>
[CmdletBinding()]
param(
    [switch]$CreateKeystore,
    [string]$KeystorePath = (Join-Path $env:LOCALAPPDATA 'SolskedeLabs\Signing\baixols-release.p12'),
    [string]$BindAddress,
    [ValidateRange(1024,65535)][int]$Port = 8876,
    [switch]$Universal
)
$ErrorActionPreference = 'Stop'
& (Join-Path $PSScriptRoot 'Sign-BaiXols.ps1') -CreateKeystore:$CreateKeystore -KeystorePath $KeystorePath
if ($LASTEXITCODE -ne 0) { throw 'Assinatura falhou; QR Code nao sera gerado.' }
$artifact = if ($Universal) { 'BaiXols-1.0.0-universal.apk' } else { 'BaiXols-1.0.0-arm64-v8a.apk' }
& (Join-Path $PSScriptRoot 'Share-BaiXols.ps1') -ApkPath (Join-Path $PSScriptRoot "..\dist\$artifact") -BindAddress $BindAddress -Port $Port
