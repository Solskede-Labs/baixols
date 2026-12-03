<#
.SYNOPSIS
    Cria ou usa uma chave privada do proprietario e gera APKs release assinados.
    Execute em PowerShell interativo. Senhas nunca sao salvas em arquivo ou exibidas.
#>
[CmdletBinding()]
param(
    [switch]$CreateKeystore,
    [string]$KeystorePath = (Join-Path $env:LOCALAPPDATA 'SolskedeLabs\Signing\baixols-release.p12'),
    [string]$KeyAlias = 'baixols-release'
)
$ErrorActionPreference = 'Stop'
$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$signingPath = [IO.Path]::GetFullPath($KeystorePath)
if ($signingPath.StartsWith($repoRoot.TrimEnd('\') + '\', [StringComparison]::OrdinalIgnoreCase)) {
    throw 'Guarde a chave fora do repositorio. Escolha outro -KeystorePath.'
}
$javaDir = if ($env:JAVA_HOME) { $env:JAVA_HOME } else { 'C:\Program Files\Android\Android Studio\jbr' }
$keytool = Join-Path $javaDir 'bin\keytool.exe'
if (-not (Test-Path -LiteralPath $keytool)) { throw 'JDK/keytool nao encontrado.' }
if ($CreateKeystore -and (Test-Path -LiteralPath $signingPath)) { throw 'A chave ja existe. Rode sem -CreateKeystore.' }
if (-not $CreateKeystore -and -not (Test-Path -LiteralPath $signingPath)) { throw 'Chave nao encontrada. Use -CreateKeystore para criar sua primeira chave.' }
Write-Host 'A chave identifica suas atualizacoes futuras. Faca backup criptografado e guarde a senha em um gerenciador.'
Write-Host 'Nao envie a senha nem a chave pelo chat.'
$securePassword = Read-Host 'Senha da chave (minimo 12 caracteres para nova chave)' -AsSecureString
$secretValue = [Net.NetworkCredential]::new('', $securePassword).Password
if ($CreateKeystore) {
    if ($secretValue.Length -lt 12) { throw 'Use uma senha com pelo menos 12 caracteres.' }
    $confirmation = Read-Host 'Confirme a senha' -AsSecureString
    if ([Net.NetworkCredential]::new('', $confirmation).Password -cne $secretValue) { throw 'As senhas diferem.' }
}
$names = @('BAIXOLS_KEYSTORE_PATH', 'BAIXOLS_KEYSTORE_PASSWORD', 'BAIXOLS_KEY_ALIAS', 'BAIXOLS_KEY_PASSWORD')
$previous = @{}
foreach ($name in $names) { $previous[$name] = [Environment]::GetEnvironmentVariable($name, 'Process') }
try {
    $env:BAIXOLS_KEYSTORE_PATH = $signingPath
    $env:BAIXOLS_KEYSTORE_PASSWORD = $secretValue
    $env:BAIXOLS_KEY_ALIAS = $KeyAlias
    $env:BAIXOLS_KEY_PASSWORD = $secretValue
    if ($CreateKeystore) {
        New-Item -ItemType Directory -Path (Split-Path -Parent $signingPath) -Force | Out-Null
        & $keytool -genkeypair -keystore $signingPath -storetype PKCS12 -alias $KeyAlias -keyalg RSA -keysize 4096 -validity 10000 -dname 'CN=SolskedeLabs, OU=BaiXols, O=SolskedeLabs, C=BR' -storepass:env BAIXOLS_KEYSTORE_PASSWORD -keypass:env BAIXOLS_KEY_PASSWORD
        if ($LASTEXITCODE -ne 0) { throw 'Falha ao criar a chave.' }
        Write-Host "Chave criada: $signingPath"
    }
    & $keytool -list -keystore $signingPath -alias $KeyAlias -storepass:env BAIXOLS_KEYSTORE_PASSWORD
    if ($LASTEXITCODE -ne 0) { throw 'Chave, alias ou senha invalidos.' }
    & (Join-Path $PSScriptRoot 'Release-BaiXols.ps1') -IncludeReleaseIfSigned
    if ($LASTEXITCODE -ne 0) { throw 'Falha na geracao dos APKs assinados.' }
    foreach ($artifact in @('BaiXols-1.0.0-arm64-v8a.apk', 'BaiXols-1.0.0-universal.apk')) {
        if (-not (Test-Path -LiteralPath (Join-Path $repoRoot "dist\$artifact"))) { throw "APK esperado ausente: $artifact" }
    }
    Write-Host 'APKs release assinados em dist/. Nenhuma publicacao foi executada.' -ForegroundColor Green
} finally {
    foreach ($name in $names) { [Environment]::SetEnvironmentVariable($name, $previous[$name], 'Process') }
    $secretValue = $null
    if ($securePassword) { $securePassword.Dispose() }
    if ($confirmation) { $confirmation.Dispose() }
}
