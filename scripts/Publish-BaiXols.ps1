param([string]$ManifestPath = (Join-Path $PSScriptRoot '../dist/latest.json'))
$ErrorActionPreference = 'Stop'
$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$manifest = Get-Content -LiteralPath $ManifestPath -Raw | ConvertFrom-Json
$originalName = [IO.Path]::GetFileName(([Uri]$manifest.apkUrl).AbsolutePath)
$apk = Join-Path (Split-Path $ManifestPath) $originalName
if (-not (Test-Path -LiteralPath $apk)) { throw "APK not found: $apk" }
$hash = (Get-FileHash -LiteralPath $apk -Algorithm SHA256).Hash.ToLower()
if ($hash -ne $manifest.sha256 -or (Get-Item -LiteralPath $apk).Length -ne $manifest.sizeBytes) { throw 'APK does not match manifest' }
$signer = Get-ChildItem "$env:LOCALAPPDATA/Android/Sdk/build-tools/*/apksigner.bat" | Sort-Object FullName -Descending | Select-Object -First 1
if (-not $signer) { throw 'Android apksigner required' }
if (-not $env:JAVA_HOME) { $env:JAVA_HOME = 'C:/Program Files/Android/Android Studio/jbr' }
$cert = & $signer.FullName verify --print-certs $apk 2>&1
if ($LASTEXITCODE -ne 0 -or ($cert -join "`n") -notmatch '38b599a92cfa5c1ab0a4b51dae051c6a0c384c6d5eed0b663ae3bd0de2ca6d98') { throw 'Unexpected signing certificate' }
$dirty = & git -C $repoRoot status --porcelain --untracked-files=no
if ($dirty) { throw 'Commit source changes before publishing the corresponding APK' }
& git -C $repoRoot push origin main
if ($LASTEXITCODE -ne 0) { throw 'Source push failed' }
$tag = "v$($manifest.versionName)-code$($manifest.versionCode)"
$name = "BaiXols-$($manifest.versionName)-code$($manifest.versionCode)-universal.apk"
$tempDir = Join-Path ([IO.Path]::GetTempPath()) ([Guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $tempDir | Out-Null
Copy-Item -LiteralPath $apk -Destination (Join-Path $tempDir $name)
$manifest.apkUrl = "https://solskedelabs.com.br/baixols/releases/$name"
$manifest | ConvertTo-Json | Set-Content -LiteralPath (Join-Path $tempDir 'latest.json') -Encoding utf8
& gh release create $tag (Join-Path $tempDir $name) (Join-Path $tempDir 'latest.json') --repo Solskede-Labs/baixols --target main --draft --title "BaiXols $($manifest.versionName) — build $($manifest.versionCode)" --notes $manifest.changelog
if ($LASTEXITCODE -ne 0) { throw 'Release upload failed' }
& gh release edit $tag --repo Solskede-Labs/baixols --draft=false --latest
if ($LASTEXITCODE -ne 0) { throw 'Release publication failed' }
Write-Host 'Release published. The SolskedeLabs site automatically synchronizes the official channel (scheduled every 15 minutes; GitHub can delay scheduled runs).'
