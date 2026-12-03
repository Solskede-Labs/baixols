# Decisões Arquiteturais e Técnicas — BaiXols

Registro de decisões (ADR) tomadas durante a engenharia do **BaiXols v1.0.0** (`br.com.solskedelabs.baixols`).

## ADR-001: Localização do Repositório
- **Contexto:** O workspace inicialmente aberto (`d:\2026\fachada-basic`) contém um projeto Next.js existente.
- **Decisão:** Criar o repositório dedicado do BaiXols em `d:\2026\baixols`, após confirmação explícita do proprietário, preservando intacto o projeto `fachada-basic`.

## ADR-002: Stack Nativa Kotlin + Jetpack Compose + Material 3
- **Decisão:** Aplicação 100% nativa Android em Kotlin (`2.3.21`), Jetpack Compose (`BOM 2026.11.01`), Material 3, Coroutines/StateFlow, Room (`2.8.5`), DataStore (`1.3.0`), Media3 (`1.11.1`), WorkManager (`2.12.0`), Navigation Compose (`2.10.2`), Coil 3 (`3.6.3`) e `core-splashscreen` (`1.2.0`).
- **Build:** Gradle `8.14.8` (Kotlin DSL + Version Catalog) + AGP `8.13.2` + KSP `2.3.6` + JDK 21 (JBR).
- **Justificativa:** Estabilidade comprovada entre AGP 8.13.x, KSP2, Room e `youtubedl-android`, mantendo `compileSdk = 36`, `targetSdk = 36` e `minSdk = 26`.

## ADR-003: Injeção de Dependências Manual Tipada (`AppContainer`)
- **Decisão:** Utilizar container manual de dependências (`AppContainer`) com interfaces explícitas e fábrica de `ViewModel` em vez de Hilt/Koin.
- **Justificativa:** Arquitetura simples, zero overhead de geração de código adicional, compilação rápida e testabilidade direta por substituição de dependências nos testes unitários e instrumentados.

## ADR-004: Motor de Extração (`youtubedl-android:0.18.1` + QuickJS + FFmpeg)
- **Decisão:** Adotar `io.github.junkfood02.youtubedl-android` versão `0.18.1` (`library` + `ffmpeg`, opcionalmente avaliando `aria2c`), encapsulado atrás da abstração `MediaExtractor`.
- **Descobertas técnicas:**
  1. A versão `0.18.1` inclui `libqjs.so` (QuickJS) e injeta `--js-runtimes quickjs:<path>` automaticamente, atendendo ao requisito moderno do `yt-dlp` / `yt-dlp-ejs` para desafios JavaScript do YouTube sem embarcar Deno/Node.
  2. Issue upstream #369: `ffmpeg:0.18.1` omitiu `libc++_shared.so` requerido por `librubberband.so`. Será validado no Gate Zero em emulador Android real e tratado/documentado conforme resultado observado.
  3. Issue upstream #365: 5 bibliotecas WebP dentro de `libffmpeg.zip.so` na versão `0.18.1` ainda têm alinhamento 4 KB; os `.so` principais (`libffmpeg.so`, `libffprobe.so`, `libpython.so`, `libqjs.so`) têm alinhamento 16 KB. Documentado em `docs/PLATFORM_COMPATIBILITY.md` e `docs/KNOWN_ISSUES.md`.
- **Implicação de Licença:** `youtubedl-android` é GPLv3. O BaiXols documentará integralmente todas as obrigações em `THIRD_PARTY_NOTICES.md` e `docs/LICENSE_COMPLIANCE.md` antes de qualquer distribuição pública.

## ADR-005: Execução em Segundo Plano (Foreground Service `dataSync` + WorkManager)
- **Decisão:** Utilizar `ForegroundService` dedicado (`DownloadForegroundService` com `foregroundServiceType="dataSync"`) coordenado por um `DownloadQueueCoordinator` persistente em Room, com recuperação via `WorkManager` / reconciliação no startup para jobs interrompidos.
- **Justificativa:** Downloads e mesclagens locais via `yt-dlp` + `ffmpeg` exigem execução contínua com notificação de progresso, ação de cancelamento e persistência de estado quando a Activity vai para segundo plano. Não se utiliza qualquer bypass de otimização de bateria.

## ADR-006: Segurança e Privacidade (Local-First)
- **Decisão:** Zero telemetria, zero anúncios, zero backend, zero coleta de credenciais ou cookies de outros apps.
- **Controles:** Validação estrita de URLs (somente `https://` por padrão, bloqueio de credenciais embutidas, bloqueio de IPs privados/loopback/link-local/multicast/metadata e esquemas perigosos), sanitização de nomes de arquivo, ausência total de comandos shell concatenados e exportação de diagnóstico somente por ação explícita do usuário com redação de dados sensíveis.

## ADR-007: Atualização do Motor e do Aplicativo
- **Motor:** Prioriza o binário embarcado e validado em APK; quando houver atualização manual futura do `yt-dlp`, utiliza exclusivamente canais oficiais com bloqueio durante downloads ativos e rollback para a versão anterior.
- **Aplicativo:** Arquitetura preparada para o manifesto futuro `https://solskedelabs.com.br/baixols/releases/latest.json`, mantida **desabilitada por padrão** até o endpoint oficial existir.

## Atualização 2026-12-01: Instagram opcional

A decisão inicial “sem login” passa a permitir login opcional diretamente no site oficial do Instagram em WebView interno do BaiXols. Não há formulário próprio ou ponte JavaScript para coletar senha. Cookies de sessão são credenciais sensíveis: salvos no armazenamento privado noBackupFilesDir, usados somente em URLs validadas do Instagram e removidos por “Sair e apagar sessão”. O WebView possui armazenamento separado de navegadores externos, mas compartilhado entre WebViews do próprio app. Não se garante anonimato perante a Meta nem funcionamento livre de limitações da conta. Não há bypass de autenticação, CAPTCHA ou DRM. Sessão autenticada real ainda não verificada. Referência de API: https://developer.android.com/reference/android/webkit/WebView.
