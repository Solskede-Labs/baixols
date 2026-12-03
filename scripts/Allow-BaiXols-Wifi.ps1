[CmdletBinding()]
param(
    [Parameter(Mandatory)][string]$BindAddress,
    [ValidateRange(1024,65535)][int]$Port = 8765,
    [ValidateRange(1,120)][int]$Minutes = 60
)
$ErrorActionPreference = 'Stop'
$ipValue = [Net.IPAddress]::Parse($BindAddress)
if ($ipValue.AddressFamily -ne [Net.Sockets.AddressFamily]::InterNetwork -or [Net.IPAddress]::IsLoopback($ipValue)) { throw 'Use o IPv4 da Wi-Fi.' }
$ruleName = "BaiXols-WiFi-$Port-$PID"
$logFile = Join-Path $PSScriptRoot '../evidence/wifi-firewall.log'
$created = $false
try {
    New-NetFirewallRule -Name $ruleName -DisplayName "BaiXols APK Wi-Fi ($Minutes minutos)" -Direction Inbound -Action Allow -Protocol TCP -LocalPort $Port -LocalAddress $BindAddress -RemoteAddress LocalSubnet -Profile Any | Out-Null
    $created = $true
    "Liberado: TCP $Port em $BindAddress, apenas LocalSubnet, $Minutes minutos." | Set-Content $logFile
    Start-Sleep -Seconds ($Minutes * 60)
} catch {
    $_.Exception.Message | Set-Content $logFile
} finally {
    if ($created) { Remove-NetFirewallRule -Name $ruleName -ErrorAction SilentlyContinue }
    'Regra temporaria encerrada.' | Add-Content $logFile
}
