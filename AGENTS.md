# AGENTS.md — BaiXols (SolskedeLabs)

Este arquivo preserva decisões, restrições, arquitetura e convenções do projeto **BaiXols** para continuidade entre sessões e agentes.

## 1. Identidade Imutável do Produto
- **Nome:** BaiXols
- **Slogan:** Baixou, salvou.
- **Desenvolvedora:** SolskedeLabs (`https://solskedelabs.com.br`)
- **Application ID / Namespace:** `br.com.solskedelabs.baixols`
- **Version:** `1.0.0` (`versionCode = 1`)
- **Modelo:** Local-first, nativo Android (Kotlin + Jetpack Compose + Material 3), sem backend, sem anúncios, sem telemetria, sem cadastro.
- **Idiomas:** `pt-BR` (padrão) e `en-US` (secundário).

## 2. Ambiente e Toolchain Verificados (Windows)
- **JDK:** Android Studio JBR 21 (`C:\Program Files\Android\Android Studio\jbr`)
- **Android SDK:** `%LOCALAPPDATA%\Android\Sdk` (`android-36`, `android-36.1`, `build-tools 36.1.0`, `platform-tools`, `emulator`, `system-images\android-36.1\google_apis_playstore\x86_64`)
- **Aceleração de emulador:** WHPX disponível (`WHPX(10.0.19045)`).
- **Nota:** Use `scripts/Build-BaiXols.ps1` / `scripts/Test-BaiXols.ps1` / `gradlew.bat` (que configuram `JAVA_HOME` e `ANDROID_HOME` automaticamente se não estiverem no PATH global).

## 3. Regras Críticas de Engenharia e Conformidade
1. **Zero DRM / Auth Bypass:** Nunca implementar quebra de DRM, evasão de autenticação, CAPTCHA, coleta de cookies de outros apps ou acesso a conteúdo privado sem autorização.
2. **Segurança de Entrada:** Tratar todas as URLs, metadados e nomes de arquivo como não confiáveis. Validar HTTPS por padrão, rejeitar esquemas perigosos, credenciais embutidas, IPs privados/loopback/link-local, e nunca concatenar argumentos em shell.
3. **Licença GPLv3:** `io.github.junkfood02.youtubedl-android` (`0.18.1`) e `yt-dlp` / builds FFmpeg embarcados impõem obrigações de conformidade (GPLv3 / LGPL). Ver `THIRD_PARTY_NOTICES.md` e `docs/LICENSE_COMPLIANCE.md`. Não relicenciar código de terceiros como proprietário.
4. **Conhecimentos do Motor (`youtubedl-android:0.18.1`):**
   - `library:0.18.1` inclui `libqjs.so` (QuickJS) e passa `--js-runtimes quickjs:<path>` automaticamente para resolver desafios EJS do YouTube.
   - Issue upstream conhecido (#369): `ffmpeg:0.18.1` omite `libc++_shared.so` exigido por `librubberband.so`; verificar/fornecer `libc++_shared.so` compatível ou testar em dispositivo/emulador e documentar em `docs/KNOWN_ISSUES.md`.
   - Issue upstream conhecido (#365): 5 bibliotecas WebP dentro de `libffmpeg.zip.so` no `ffmpeg:0.18.1` possuem alinhamento 4 KB em vez de 16 KB. Documentar exatamente o estado em `docs/PLATFORM_COMPATIBILITY.md`.
5. **Sem Mocks como Evidência Real:** Nunca marcar plataformas como `VERIFIED` baseado em testes com mocks.
6. **Sem `git push` ou publicação remota** sem autorização explícita do proprietário.

## 4. Arquitetura do Módulo `app`
- `core/common`, `core/design`, `core/security`, `core/storage`, `core/network`
- `domain/model`, `domain/repository`, `domain/usecase`
- `data/local` (Room + DataStore), `data/extractor` (`MediaExtractor`, `YtDlpExtractor`), `data/repository`
- `feature/home`, `feature/preview`, `feature/downloads`, `feature/library`, `feature/settings`
- `service` (Foreground Service / WorkManager para downloads em segundo plano)
- `navigation`

## 5. Documentação e Status
Atualize `docs/IMPLEMENTATION_STATUS.md` ao concluir cada marco relevante.
