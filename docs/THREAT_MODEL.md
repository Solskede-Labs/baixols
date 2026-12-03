# Threat Model — BaiXols v1.0

Modelo de ameaças específico para um aplicativo Android (`br.com.solskedelabs.baixols`) que executa um extrator em subprocesso Python (`yt-dlp` + QuickJS) e binários nativos multimídia (`ffmpeg` / `ffprobe`).

## 1. Superfície de Ataque

| Vetor | Origem da Entrada | Componente Alvo | Risco Principal |
|---|---|---|---|
| **V1 — Intent `ACTION_SEND`** | Outro app no dispositivo | `MainActivity` -> `UrlSecurityValidator` | Injeção de texto gigante, esquemas maliciosos (`file://`, `javascript:`, `content://`), URLs internas/SSRF |
| **V2 — Campo de link / Colagem** | Usuário / Clipboard | `HomeViewModel` -> `UrlSecurityValidator` | URLs com credenciais embutidas, redirecionamentos para rede local, argumentos CLI injetados (`--exec`, `-o`) |
| **V3 — Metadados JSON do extrator** | Resposta HTML/JSON de site externo | `YtDlpExtractor.parseMetadataJson` | Títulos com `../`, caracteres de controle, NUL, nomes reservados, tamanhos absurdos |
| **V4 — Subprocesso `yt-dlp` / Python / QuickJS** | Página/stream remoto | `YoutubeDL` + `libpython.so` + `libqjs.so` | Redirecionamento HTTP para IPs privados (SSRF/DNS rebinding interno), consumo excessivo de disco/memória, protocolos não-HTTP (`file://`, `rtmp://`) |
| **V5 — Processamento `ffmpeg` / `ffprobe`** | Fluxo de áudio/vídeo baixado | `libffmpeg.so` / `libffprobe.so` | Arquivos malformados explorando demuxers/decoders nativos ou travamento indefinido |
| **V6 — Armazenamento / `FileProvider`** | Saída em staging / MediaStore | `MediaStorageManager` | Path traversal na criação de arquivos, sobrescrita indevida, exposição de arquivos privados |
| **V7 — Diagnóstico exportado** | Ação explícita do usuário | `DiagnosticsExporter` | Vazamento de tokens/URLs assinadas ou e-mails em logs exportados |

## 2. Mitigações Implementadas e Limitações Reais

### 2.1 Mitigações Efetivas no Aplicativo
1. **Validação estrita de URL (`UrlSecurityValidator`):**
   - Limite de entrada (`4096` chars) e URL (`2048` chars).
   - Apenas `https://` por padrão (rejeita `http://`, `file://`, `content://`, `javascript:`, `data:`, `ftp://`).
   - Rejeita credenciais embutidas (`user:pass@host`).
   - Rejeita `localhost`, sufixos `.local`/`.internal`/`.lan`, IPs privados IPv4 (`10/8`, `172.16/12`, `192.168/16`, `127/8`, `169.254/16`, `100.64/10`, multicast) e IPv6 (`::1`, `fc00::/7`, `fe80::/10`, `::ffff:0:0/96`).
   - Verifica resolução DNS antes de chamar o extrator (`validateDnsResolution`).
2. **Prevenção de Command Injection:**
   - Nenhuma concatenação de string em shell (`sh -c` nunca é usado).
   - Argumentos estruturados via `YoutubeDLRequest` (`ProcessBuilder` direto).
   - Delimitador explícito `--` antes de passar a URL validada.
   - O nome de arquivo de saída durante o download usa exclusivamente template controlado `item_%(autonumber)s_%(id)s.%(ext)s` em diretório privado isolado por `jobId`.
3. **Restrição de Protocolos e Timeouts:**
   - `--proto https,http,m3u8,m3u8_native,http_dash_segments` impede protocolos locais/exóticos (`file`, `ftp`, `rtmp`, `mms`).
   - `--socket-timeout 20..25`, `--retries 2..3`, `--playlist-items 1-20` no metadado.
   - `ffprobe` possui timeout explícito de 12 segundos com `destroyForcibly()`.
4. **Sanitização e Isolamento de Armazenamento:**
   - `UrlSecurityValidator.sanitizeFileName` normaliza Unicode NFC, remove `..`, separadores de diretório, caracteres de controle e nomes reservados antes da publicação no `MediaStore`.
   - `FileProvider` restrito a subdiretórios específicos (`exports/`, `diagnostics/`, `downloads/`).
   - `allowBackup="false"`, `networkSecurityConfig` bloqueando cleartext (`cleartextTrafficPermitted="false"`).
5. **Redação de Logs (`LogRedactor`):**
   - Remove credenciais em URLs, parâmetros sensíveis (`token`, `sig`, `cookie`, `auth`, `key`, `password`), headers `Bearer` e e-mails antes de gravar diagnóstico local.

### 2.2 Limitação Honesta sobre SSRF / DNS Rebinding
A camada Kotlin valida a URL e o DNS inicial antes de invocar o extrator. Contudo, requisições secundárias e redirecionamentos HTTP internos realizados pelo próprio processo `yt-dlp` (Python `urllib`/`requests`/curl) e pelos demuxers do `ffmpeg` ocorrem fora do controle de socket da JVM. Portanto, **não alegamos proteção absoluta contra DNS rebinding TOCTOU** dentro do runtime Python/FFmpeg; mitigamos o risco restringindo os protocolos permitidos (`--proto`) e rejeitando alvos locais na entrada.

## Atualização 2026-12-01: Instagram opcional

A decisão inicial “sem login” passa a permitir login opcional diretamente no site oficial do Instagram em WebView interno do BaiXols. Não há formulário próprio ou ponte JavaScript para coletar senha. Cookies de sessão são credenciais sensíveis: salvos no armazenamento privado noBackupFilesDir, usados somente em URLs validadas do Instagram e removidos por “Sair e apagar sessão”. O WebView possui armazenamento separado de navegadores externos, mas compartilhado entre WebViews do próprio app. Não se garante anonimato perante a Meta nem funcionamento livre de limitações da conta. Não há bypass de autenticação, CAPTCHA ou DRM. Sessão autenticada real ainda não verificada. Referência de API: https://developer.android.com/reference/android/webkit/WebView.
