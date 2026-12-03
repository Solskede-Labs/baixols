# Relatório de Testes — BaiXols v1.0.0

Data: 2026-12-01  
Ambiente: Windows 10/11 + JDK 21 (`21.0.9`) + Android Emulator `BaiXols_API36` (`sdk_gphone64_x86_64`, API 36)

## 1. Resumo de Execução

| Suíte | Comando | Resultado | Escopo |
|---|---|---|---|
| **Testes Unitários & Segurança** | `.\gradlew.bat testDebugUnitTest --no-daemon` | **PASSOU (20/20)** | `UrlSecurityValidatorTest` (6), `DownloadStateMachineTest` (3), `YtDlpExtractorUnitTest` (5), `UpdateManifestValidatorTest` (3), `DownloadRepositoryTest` (3) |
| **Android Lint** | `.\gradlew.bat lintDebug --no-daemon` | **PASSOU (0 erros)** | Análise estática de recursos, manifest, segurança e Kotlin/Java |
| **Build Release (R8)** | `.\gradlew.bat assembleRelease --no-daemon` | **PASSOU** | Compilação com R8 (`isMinifyEnabled=true`, `isShrinkResources=true`) + `lintVitalRelease` |
| **Testes de UI (Compose / Emulator)** | `adb shell am instrument ... BaiXolsUiTest` | **PASSOU (2/2)** | Navegação Início/Downloads/Biblioteca/Configurações, troca de tema/idioma, validação de URL maliciosa, recebimento de `ACTION_SEND` |
| **Gate Zero / Integração Real (Emulator)** | `adb shell am instrument ... GateZeroEngineTest` | **PASSOU (4/4)** | Inicialização `YoutubeDL`/`FFmpeg`/`QuickJS`/`yt-dlp 2026.11.23`, execução `ffmpeg -version` e `qjs`, metadados+download MP4 (`41.05 MB`)+M4A (`28.91 MB`)+`ffprobe`+cancelamento YouTube, erro de URL inválida, sondagem real Shorts/TikTok/Facebook/Instagram |

## 2. Observações de Integridade
- Nenhum teste de plataforma real usou mocks (`GateZeroEngineTest` executa diretamente contra a rede e os binários nativos no emulador).
- Mocks/in-memory foram usados exclusivamente em testes unitários isolados (`DownloadRepositoryTest` com Room in-memory e `YtDlpExtractorUnitTest` com Robolectric SDK 35).
- Fluxos de UI completos de download até MediaStore e dispositivo físico ARM64 permanecem documentados para validação complementar em hardware físico.

## Complemento de finalização — Instagram opcional, 2026-12-01

24/24 testes unitários (incluindo exportação segura de cookies, bloqueio de destinos de login, isolamento do Instagram e redação de sessão); Lint: 0 erros e 18 avisos. Builds debug e release R8 aprovados. 4/4 testes UI aprovados em 22,378s via ADB direto no emulator-5554 (Android 16). A tentativa pelo runner Gradle reportou processo encerrado antes de iniciar testes; repetição direta concluída. Essas verificações não comprovam autenticação ou download real do Instagram. Evidências: evidence/final-build.log, evidence/final-ui-verified.log, evidence/final-package.log.

A verificação adicional de login revelou idioma divergente do app; a tela agora recebe explicitamente o idioma da preferência BaiXols. Após a correção, 4/4 testes de interface passaram no APK final, incluindo os botões Salvar sessão e voltar / Cancelar e apagar sessão.
