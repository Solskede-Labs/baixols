# Relatório de Performance — BaiXols v1.0.0

Medições reais coletadas em `2026-12-01` no emulador `BaiXols_API36` (`sdk_gphone64_x86_64`, API 36, GPU SwiftShader software, host Windows com WHPX).

## 1. Tamanho dos Artefatos

| Artefato | Variantes/ABIs | Tamanho Medido |
|---|---|---|
| `dist/BaiXols-1.0.0-debug.apk` | Universal (`arm64-v8a`, `armeabi-v7a`, `x86_64`) | **183.252.387 bytes (~174,8 MB)** |
| `app-release-unsigned.apk` (R8) | Universal (`arm64-v8a`, `armeabi-v7a`, `x86_64`) | **158.553.060 bytes (~151,2 MB)** |

*Nota:* O peso principal vem do runtime embarcado multi-ABI (`libpython.zip.so`, `libffmpeg.zip.so`, `libqjs.so`, `libc++_shared.so` + `yt-dlp 2026.11.23`). O uso de ABI splits (`-Pbaixols.abiSplits=true`) reduz substancialmente o APK individual de `arm64-v8a`.

## 2. Métricas de Execução Observadas (`emulator-5554`)

| Métrica | Metodologia | Valor Observado |
|---|---|---|
| Inicialização fria (`Cold Start`) | `adb shell am start -W` | `TotalTime: 3074 ms` / `WaitTime: 3078 ms` |
| Memória em repouso (Home) | `adb shell dumpsys meminfo` | `TOTAL PSS: 142.448 KB (~139,1 MB)` \| `Native Heap: 11.216 KB` \| `Dalvik Heap: 7.596 KB` |
| Memória durante extração ativa | `adb shell dumpsys meminfo` durante `ACTION_SEND` | `TOTAL PSS: 171.644 KB (~167,6 MB)` \| `Native Heap: 21.084 KB` \| `Dalvik Heap: 13.064 KB` |
| Inicialização do `YtDlpExtractor` (warm noBackupFiles) | `GateZeroEngineTest` | `~1 ms` (pós-extração inicial dos pacotes) |
| Extração de metadados YouTube (Big Buck Bunny) | `GateZeroEngineTest` (`fetchMetadata`) | `10.255 ms – 11.261 ms` (inclui cold start Python + QuickJS EJS) |
| Download + mesclagem MP4 `360p` (`41,05 MB`) | `GateZeroEngineTest` | `19.100 ms` (~2,15 MB/s média incluindo mux FFmpeg + `ffprobe`) |
| Sondagem TikTok / Facebook / Shorts | `GateZeroEngineTest` | `2,75s` (TikTok) / `2,49s–3,27s` (Facebook) / `4,80s` (Shorts) |

*Nota:* Medições em emulador x86_64 com SwiftShader são conservadoras; dispositivos físicos ARM64 tendem a apresentar cold start de UI e renderização significativamente mais rápidos.
