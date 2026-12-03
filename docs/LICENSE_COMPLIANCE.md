# Conformidade de Licenças Open Source e SBOM — BaiXols

## 1. Resumo Executivo para o Proprietário (SolskedeLabs)
O BaiXols utiliza `io.github.junkfood02.youtubedl-android:library:0.18.1` e `:ffmpeg:0.18.1`, cuja licença é **GPL-3.0** (além de builds FFmpeg que podem conter componentes GPL).

**Consequência jurídica e prática obrigatória:**
- Não é juridicamente compatível distribuir o APK compilado com `youtubedl-android` como software fechado/proprietário.
- A ausência de monetização (gratuidade) **não dispensa** as obrigações da GPL-3.0.
- Antes de qualquer distribuição pública (via `solskedelabs.com.br` ou lojas), o proprietário deve:
  1. Publicar o repositório do código-fonte correspondente sob licença compatível com GPL-3.0 (ex.: GPL-3.0) junto com os scripts de build (`README.md` / `docs/BUILD_GUIDE.md`);
  2. Incluir `THIRD_PARTY_NOTICES.md` e o texto integral da GPL-3.0;
  3. Disponibilizar o código-fonte correspondente exato da versão entregue no APK (inclusive o commit/versão de `yt-dlp` e `libc++_shared.so` embarcados).

## 2. Software Bill of Materials (SBOM Simplificado — Versão 1.0.0)

### 2.1 Dependências Diretas de Runtime
- `androidx.core:core-ktx:1.17.0` — Apache-2.0
- `androidx.core:core-splashscreen:1.2.0` — Apache-2.0
- `androidx.activity:activity-compose:1.12.4` — Apache-2.0
- `androidx.lifecycle:lifecycle-runtime-ktx:2.10.0` — Apache-2.0
- `androidx.lifecycle:lifecycle-runtime-compose:2.10.0` — Apache-2.0
- `androidx.lifecycle:lifecycle-viewmodel-compose:2.10.0` — Apache-2.0
- `androidx.navigation:navigation-compose:2.9.8` — Apache-2.0
- `androidx.compose:compose-bom:2026.05.01` — Apache-2.0
- `com.google.android.material:material:1.12.0` — Apache-2.0
- `androidx.room:room-runtime:2.8.5` / `room-ktx:2.8.5` — Apache-2.0
- `androidx.datastore:datastore-preferences:1.2.1` — Apache-2.0
- `androidx.work:work-runtime-ktx:2.11.2` — Apache-2.0
- `androidx.media3:media3-exoplayer:1.10.1` / `ui` / `common` — Apache-2.0
- `org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0` — Apache-2.0
- `org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0` — Apache-2.0
- `io.coil-kt.coil3:coil-compose:3.4.0` / `coil-network-okhttp:3.4.0` — MIT
- `com.squareup.okhttp3:okhttp:4.12.0` — Apache-2.0
- `io.github.junkfood02.youtubedl-android:library:0.18.1` — **GPL-3.0**
- `io.github.junkfood02.youtubedl-android:ffmpeg:0.18.1` — **GPL-3.0 / LGPL-2.1+ / GPL**

### 2.2 Artefatos Embarcados no APK (`assets/` e `jniLibs/`)
- `app/src/main/assets/engine/yt-dlp` (`2026.11.23`, SHA-256 `e8665ed64d6b9172773e812f891fb707a0cb1ee8d9ef4fc1acb00cabee4c5256`) — **The Unlicense** (contém `yt-dlp-ejs` empacotado no zipimport oficial).
- `app/src/main/jniLibs/<abi>/libc++_shared.so` (extraído de `ffmpeg-0.17.4.aar`, LLVM libc++) — **Apache-2.0 with LLVM Exception / NCSA**.
- Binários nativos dentro de `youtubedl-android:0.18.1`:
  - `libpython.so` / `libpython.zip.so` (Python 3.12.11) — **PSF-2.0**
  - `libqjs.so` (QuickJS) — **MIT**
  - `libffmpeg.so` / `libffprobe.so` / `libffmpeg.zip.so` (FFmpeg 7.1.1 e codecs: libx264/libx265/libvpx/libopus/libwebp/librubberband etc.) — **GPL / LGPL / BSD / MIT**

## 3. Avaliação Google Play vs Distribuição Direta
- Distribuição via Google Play de aplicativos baseados em `yt-dlp` com suporte a YouTube frequentemente viola políticas do Google Play (Device and Network Abuse / termos do YouTube).
- A distribuição direta planejada via `https://solskedelabs.com.br` exige conformidade GPL-3.0 (código-fonte correspondente disponível + avisos) e verificação de integridade do APK antes de ativar qualquer verificador de atualização.
