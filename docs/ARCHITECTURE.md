# Arquitetura de Software — BaiXols v1.0

## 1. Visão Geral
O **BaiXols** adota uma arquitetura modular lógica dentro de um único módulo Gradle (`:app`), separando UI (Jetpack Compose + Material 3), estado reativo (`ViewModel` + `StateFlow`), domínio, persistência local (Room + DataStore) e infraestrutura (motor `MediaExtractor`, `MediaStorageManager`, `DownloadForegroundService`).

## 2. Organização de Pacotes (`br.com.solskedelabs.baixols`)
- `core/common/`: `AppContainer` (DI manual tipada), enums de domínio (`MediaPlatform`, `ThemeMode`, `AppLanguage`, `DefaultQuality`, `OutputFormat`), `DiagnosticsExporter`.
- `core/design/`: `BaiXolsTheme`, `BaiXolsPalette`, `BaiXolsTypography`, `BaiXolsSpacing`, `BaiXolsStrings` (`pt-BR` / `en-US`), `BaiXolsWordmark`, `PlatformPill`.
- `core/security/`: `UrlSecurityValidator` (extração de URLs, validação HTTPS, rejeição de esquemas/credenciais/IPs privados, sanitização de nomes), `LogRedactor`.
- `core/storage/`: `MediaStorageManager` (staging privado por job, publicação segura no `MediaStore` com `IS_PENDING`, reconciliação e limpeza de cache).
- `core/network/`: `NetworkStatusMonitor` (online / Wi-Fi não medido) e `UpdateManifestValidator` (validador de manifesto futuro, desabilitado na v1.0.0).
- `domain/model/`: `MediaMetadata`, `MediaFormatOption`, `CarouselItem`, `SubtitleTrack`, `DownloadJob`, `DownloadStatus`, `DownloadStateMachine`, `LibraryItem`, `DownloadErrorCode`.
- `domain/repository/`: Interfaces `MediaExtractor`, `DownloadRepository`, `LibraryRepository`, `SettingsRepository`.
- `data/local/`: `BaiXolsDatabase` (Room v1 com `DownloadJobEntity` e `LibraryItemEntity`), `SettingsDataStore` (Preferences DataStore).
- `data/extractor/`: `YtDlpExtractor` (implementação de `MediaExtractor` sobre `youtubedl-android:0.18.1` + `yt-dlp 2026.11.23` embarcado + `libqjs.so` + `libffmpeg.so`/`libffprobe.so` + `libc++_shared.so`).
- `data/repository/`: `DownloadRepositoryImpl`, `LibraryRepositoryImpl`.
- `service/`: `DownloadQueueCoordinator` (concorrência controlada 1–2 jobs, verificação de rede/Wi-Fi/espaço, publicação no `MediaStore`, reconciliação de startup) e `DownloadForegroundService` (`dataSync`, canal de progresso + cancelamento + conclusão).
- `feature/`: `home/`, `preview/`, `downloads/`, `library/` (inclui player Media3 ExoPlayer e visualizador de imagem), `settings/`.
- `navigation/`: `BaiXolsAppShell` (Scaffold, TopBar, BottomBar com 3 destinos e tratamento de `ACTION_SEND`).

## 3. Fluxo de Dados e Máquina de Estados
```
QUEUED -> RESOLVING -> DOWNLOADING -> PROCESSING -> FINALIZING -> COMPLETED
   |          |            |             |            |
   +----------+------------+-------------+------------+--> CANCELLED / FAILED / INTERRUPTED
```
- `COMPLETED` só é aceito quando `outputUri` não é vazio e `finalSizeBytes > 0`.
- Ao iniciar o processo após encerramento abrupto, `DownloadQueueCoordinator.reconcileOnStartup()` marca jobs que ficaram em estados ativos (`RESOLVING`, `DOWNLOADING`, `PROCESSING`, `FINALIZING`) como `INTERRUPTED` e reconcilia arquivos da Biblioteca contra o `MediaStore`.
