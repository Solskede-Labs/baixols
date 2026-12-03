# Avisos de Software de Terceiros (Third-Party Notices) — BaiXols

O **BaiXols** (`br.com.solskedelabs.baixols`), desenvolvido pela **SolskedeLabs**, incorpora ou utiliza os seguintes componentes de código aberto:

## 1. Motor de Extração, Processamento Multimídia e Runtime

| Componente | Versão | Licença | Origem |
|---|---|---|---|
| `io.github.junkfood02.youtubedl-android:library` | `0.18.1` | **GPL-3.0** | `yausername/youtubedl-android` / `JunkFood02` |
| `io.github.junkfood02.youtubedl-android:ffmpeg` | `0.18.1` | **GPL-3.0** (wrapper) / **LGPL-2.1+ / GPL** (FFmpeg 7.1.1 build) | `yausername/youtubedl-android` |
| `libc++_shared.so` (extraído de `ffmpeg:0.17.4` / Android NDK) | NDK libc++ | **Apache-2.0 with LLVM Exception / NCSA** | Android NDK / `youtubedl-android:0.17.4` |
| `yt-dlp` (zipimport binary embarcado em `assets/engine/yt-dlp`) | `2026.11.23` | **The Unlicense** | `https://github.com/yt-dlp/yt-dlp` |
| `yt-dlp-ejs` (incluído no binário oficial zipimport `yt-dlp`) | Incluído em `2026.11.23` | **The Unlicense / MIT / ISC** (conforme dependências JS) | `https://github.com/yt-dlp/ejs` |
| Python embarcado (`libpython.so` / `libpython.zip.so`) | `3.12.11` | **PSF License 2.0** | `python.org` via `youtubedl-android` |
| QuickJS (`libqjs.so`) | Embarcado em `0.18.1` | **MIT** | `bellard.org/quickjs` via `youtubedl-android` |
| FFmpeg / FFprobe (`libffmpeg.so`, `libffprobe.so`, `libffmpeg.zip.so`) | `7.1.1` | **LGPL-2.1+ / GPL-2.0+** (conforme codecs embarcados) | `ffmpeg.org` via `youtubedl-android` |
| Jackson Databind / Annotations | Transitivo (`youtubedl-android`) | **Apache-2.0** | `FasterXML/jackson` |
| Apache Commons IO | Transitivo (`youtubedl-android`) | **Apache-2.0** | `apache.org` |

## 2. Bibliotecas Android, Kotlin e Interface

| Componente | Versão | Licença |
|---|---|---|
| Kotlin & Kotlinx Coroutines / Serialization | `2.3.21` / `1.11.0` / `1.13.0` | **Apache-2.0** |
| AndroidX Core KTX / SplashScreen / Activity Compose / Lifecycle / Navigation | `1.17.0` / `1.2.0` / `1.12.4` / `2.10.0` / `2.9.8` | **Apache-2.0** |
| Jetpack Compose BOM & Material 3 | `2026.05.01` | **Apache-2.0** |
| Google Material Components (`com.google.android.material:material`) | `1.12.0` | **Apache-2.0** |
| AndroidX Room (`room-runtime`, `room-ktx`, `room-compiler`) | `2.8.5` | **Apache-2.0** |
| AndroidX DataStore Preferences | `1.2.1` | **Apache-2.0** |
| AndroidX WorkManager (`work-runtime-ktx`) | `2.11.2` | **Apache-2.0** |
| AndroidX Media3 (`exoplayer`, `ui`, `common`) | `1.10.1` | **Apache-2.0** |
| Coil 3 (`coil-compose`, `coil-network-okhttp`) | `3.4.0` | **MIT** |
| OkHttp | `4.12.0` | **Apache-2.0** |
| JUnit 4 / Robolectric / Espresso / AndroidX Test | `4.13.2` / `4.14.1` / `3.6.1` | **EPL-1.0 / MIT / Apache-2.0** |

## 3. Nota sobre GPL-3.0
O componente `youtubedl-android` é distribuído sob a licença **GNU General Public License v3.0 (GPL-3.0)**. Qualquer distribuição pública do APK do BaiXols vinculando diretamente `youtubedl-android` deve cumprir integralmente os termos da GPL-3.0, incluindo disponibilização do código-fonte correspondente completo (Corresponding Source), textos de licença e instruções de compilação. Veja `docs/LICENSE_COMPLIANCE.md`.
