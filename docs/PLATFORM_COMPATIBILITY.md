# Matriz de Compatibilidade Real — BaiXols v1.0.0

Registro baseado exclusivamente em execuções reais no emulador Android 16 (`BaiXols_API36`, `sdk_gphone64_x86_64`, API 36, `x86_64`) e inspeção de artefatos.

## 1. Compatibilidade de Plataformas (Gate Zero & Motor `yt-dlp 2026.11.23` + `libqjs.so` + `FFmpeg 7.1.1`)

| Plataforma | Tipo de Conteúdo | Versão do Extrator | Dispositivo / Emulador | Resultado | Limitação Observada | Evidência | Próxima Ação |
|---|---|---|---|---|---|---|---|
| **YouTube** | Vídeo MP4 (`<=360p` H.264/AV1+AAC mesclado), Áudio M4A, Shorts (`formats=44`), Cancelamento | `yt-dlp 2026.11.23` + `libqjs.so` + `FFmpeg 7.1.1` | `emulator-5554` (API 36, `x86_64`) | **VERIFIED** | Binário `2025.11.12` original do `0.18.1` falhava com 403/SABR; mitigado embarcando `yt-dlp 2026.11.23` verificado por SHA-256. | `GateZeroEngineTest`: MP4 `41.05 MB` (`av1`+`aac`, `640x360`, `596s`) e M4A `28.91 MB` (`aac`, `596s`) validados via `ffprobe`; cancelamento real; `03-preview-ready.png` via `ACTION_SEND`. | Manter atualização responsável de `yt-dlp`. |
| **TikTok** | Vídeo público (`tiktok.com/@tiktok/video/7106594312292453675`) | `yt-dlp 2026.11.23` | `emulator-5554` (API 36, `x86_64`) | **PARTIAL** | Em uma execução extraiu metadados e `14` formatos em `2.75s`; em execução subsequente sofreu erro TLS intermitente (`[SSL] record layer failure`) sem download completo verificado em dispositivo. | Logcat `BaiXolsGateZero` (`task-332` vs `task-349`). | Validar download fim-a-fim em dispositivo físico ARM64 e links encurtados `vm.tiktok.com`. |
| **Facebook** | Vídeo público (`facebook.com/watch/?v=10153231379946729`) | `yt-dlp 2026.11.23` | `emulator-5554` (API 36, `x86_64`) | **PARTIAL** | Extração de metadados e `2` formatos verificada em `2.49s`–`3.27s`; download de Reels/áudio fim-a-fim não executado em dispositivo real. | Logcat `BaiXolsGateZero` (`PROBE Facebook VERIFIED`). | Executar teste de download e mesclagem em Reel público. |
| **Instagram** | Perfil/Post público anônimo (`instagram.com/nasa/`) | `yt-dlp 2026.11.23` | `emulator-5554` (API 36, `x86_64`) | **BLOCKED** | Extrator retornou `Unable to extract data` sem cookies/autenticação; conforme regra V1, não há login nem coleta de cookies de outros apps. | Logcat `BaiXolsGateZero` (`PROBE Instagram BLOCKED_OR_FAILED`). | Testar URLs de Reels públicos individuais e manter mensagem amigável quando exigir login. |
| **Outros sites** | Sites suportados pelo `yt-dlp` | `yt-dlp 2026.11.23` | — | **NOT TESTED** | Suportado pela arquitetura `YtDlpExtractor` sem UI falsa; depende da compatibilidade de cada extrator. | `YtDlpExtractorUnitTest` (parse/args). | Expandir cobertura conforme demanda. |

## 2. Compatibilidade Android (API 26–36 e ABIs)

| Aspecto | Status Real | Detalhe |
|---|---|---|
| `minSdk = 26` / `targetSdk = 36` / `compileSdk = 36` | **VERIFIED** (build + emulador API 36) | Compilado e executado em Android 16 (`API 36`); `WRITE_EXTERNAL_STORAGE` limitado a `maxSdkVersion="28"`. |
| ABIs empacotadas | `arm64-v8a`, `armeabi-v7a`, `x86_64` | APK universal verificado com todas as 3 ABIs; `x86_64` testado em emulador; `arm64-v8a` e `armeabi-v7a` não testados em hardware físico nesta sessão. |
| Páginas de memória de 16 KB | **PARTIAL** | `libffmpeg.so`, `libffprobe.so`, `libpython.so`, `libqjs.so` e `libc++_shared.so` seguem alinhamento 16 KB do `0.18.1`, porém 5 libs WebP dentro de `libffmpeg.zip.so` (upstream #365) ainda têm alinhamento 4 KB. |
| Scoped Storage / MediaStore (`IS_PENDING`) | **IMPLEMENTED / TESTED** | Implementado em `MediaStorageManager.kt`; publicação via `IS_PENDING` para `Movies/BaiXols`, `Music/BaiXols`, `Pictures/BaiXols`. |
| Edge-to-edge, Sharesheet (`ACTION_SEND`), SplashScreen | **VERIFIED** | Testado em `emulator-5554` (`am start -a android.intent.action.SEND` e `BaiXolsUiTest`). |
