[CmdletBinding()]
param(
    [string]$ApkPath = 'dist\BaiXols-1.0.0-arm64-v8a.apk',
    [string]$BindAddress,
    [ValidateRange(1024,65535)][int]$Port = 8876,
    [ValidateRange(1,120)][int]$Minutes = 60
)
$ErrorActionPreference = 'Stop'
$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
Push-Location $repoRoot
try {
    $apkFull = (Resolve-Path -LiteralPath $ApkPath).Path
    if ([IO.Path]::GetDirectoryName($apkFull) -ne (Join-Path $repoRoot 'dist') -or [IO.Path]::GetExtension($apkFull) -ne '.apk') { throw 'Escolha um APK dentro de dist/.' }
    $pythonPath = (Get-Command python -ErrorAction Stop).Source
    $wifiHelper = Join-Path $PSScriptRoot 'Wifi-BaiXols.py'
    if (-not $BindAddress) {
        $detectedIp = & $pythonPath $wifiHelper ip
        if ($LASTEXITCODE -ne 0 -or [string]::IsNullOrWhiteSpace($detectedIp)) { throw 'Nao foi possivel descobrir o IP. Use -BindAddress com o IP da Wi-Fi.' }
        $BindAddress = ([string]$detectedIp).Trim()
    }
    & $pythonPath $wifiHelper check-qr
    if ($LASTEXITCODE -ne 0) {
        if (Get-Command uv -ErrorAction SilentlyContinue) { & uv pip install --target .tools/qr 'qrcode[pil]==8.2' }
        else { & $pythonPath -m pip install --target .tools/qr 'qrcode[pil]==8.2' }
        if ($LASTEXITCODE -ne 0) { throw 'Falha ao instalar a biblioteca local de QR Code.' }
    }
    New-Item -ItemType Directory -Path evidence -Force | Out-Null
    $outLog = Join-Path $repoRoot 'evidence\share-apk.log'
    $errLog = Join-Path $repoRoot 'evidence\share-apk-error.log'
    $qrFile = Join-Path $repoRoot ('dist\BaiXols-download-QR-' + [guid]::NewGuid().ToString('N') + '.png')
    $arguments = @('-u', ('"' + (Join-Path $PSScriptRoot 'Serve-BaiXols.py') + '"'), '--bind', $BindAddress, '--port', $Port, '--apk', ('"' + $apkFull + '"'), '--minutes', $Minutes, '--qr', '--qr-file', ('"' + $qrFile + '"'))
    $server = Start-Process -FilePath $pythonPath -ArgumentList $arguments -WindowStyle Hidden -WorkingDirectory $repoRoot -RedirectStandardOutput $outLog -RedirectStandardError $errLog -PassThru
    $url = "http://${BindAddress}:${Port}/$([IO.Path]::GetFileName($apkFull))"
    $ready = $false
    for ($attempt = 0; $attempt -lt 15; $attempt++) {
        Start-Sleep -Milliseconds 500
        $server.Refresh()
        if ($server.HasExited) { throw ("Servidor encerrou: " + (Get-Content -LiteralPath $errLog -Raw)) }
        try {
            $response = Invoke-WebRequest -Method Head -Uri $url -TimeoutSec 2 -UseBasicParsing
            if ($response.StatusCode -eq 200) { $ready = $true; break }
        } catch { }
    }
    if (-not $ready) { Stop-Process -Id $server.Id -ErrorAction SilentlyContinue; throw "Servidor nao respondeu. Veja $errLog." }
    Write-Host 'Confirme SIM no controle de conta do Windows para permitir o celular na rede local.'
    $firewallScript = Join-Path $PSScriptRoot 'Allow-BaiXols-Wifi.ps1'
    try {
        Start-Process powershell.exe -Verb RunAs -WindowStyle Hidden -ArgumentList @('-NoProfile','-ExecutionPolicy','Bypass','-File', ('"' + $firewallScript + '"'), '-BindAddress', $BindAddress, '-Port', $Port, '-Minutes', $Minutes)
    } catch { Write-Warning 'Firewall nao liberado. Execute Allow-BaiXols-Wifi.ps1 como administrador com o mesmo IP e porta.' }
    Write-Host "Download: $url" -ForegroundColor Green
    Write-Host "QR Code: $qrFile"
    Write-Host "Celular e computador devem estar na mesma Wi-Fi. Disponivel por $Minutes minutos."
    Write-Host 'Se nao abrir, confira evidence/wifi-firewall.log e desative VPN no celular durante o download.'
    if (Test-Path -LiteralPath $qrFile) { Invoke-Item -LiteralPath $qrFile }
    else { Write-Warning "QR nao foi salvo. Use o link acima. Detalhes: $errLog" }
} finally { Pop-Location }
