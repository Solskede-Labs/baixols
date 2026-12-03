# Changelog — BaiXols

## [1.0.0] - 2026-12-01
### Adicionado
- Estrutura inicial do aplicativo Android nativo `br.com.solskedelabs.baixols` (Kotlin + Jetpack Compose + Material 3).
- Identidade visual BaiXols / SolskedeLabs (ícone adaptativo, ícone monocromático, splash screen nativa, wordmark solar, temas Claro/Escuro/Sistema e idiomas `pt-BR` e `en-US`).
- Abstração `MediaExtractor` e implementação `YtDlpExtractor` baseada em `youtubedl-android:0.18.1` (QuickJS `libqjs.so` + FFmpeg 7.1.1 + `yt-dlp 2026.11.23` verificado + correção de `libc++_shared.so`).
- Fluxo A (colagem explícita + identificação de plataforma) e Fluxo B (`ACTION_SEND` via Sharesheet do Android).
- Prévia de download em Bottom Sheet com modo simples e opções avançadas recolhidas (resoluções reais, áudio M4A/MP3, legendas quando disponíveis e seleção de carrossel/playlist).
- Fila persistente em Room, máquina de estados com reconciliação de startup, `DownloadForegroundService` (`dataSync`) com notificação de progresso e cancelamento.
- Armazenamento seguro em `MediaStore` (`Movies/BaiXols`, `Music/BaiXols`, `Pictures/BaiXols`) com `IS_PENDING`.
- Biblioteca local com busca, filtros, ordenação, reprodutor integrado (Media3 ExoPlayer), visualizador de imagens, compartilhamento via URI, detalhes e exclusão com confirmação.
- Camada de segurança (`UrlSecurityValidator`, `LogRedactor`, `network_security_config`, `UpdateManifestValidator` desabilitado por padrão) e suíte de testes unitários, segurança e UI.
- Scripts PowerShell de automação (`scripts/*.ps1`), CI GitHub Actions e documentação técnica completa.
