# BaiXols — Baixou, salvou.

Aplicativo Android nativo desenvolvido pela **SolskedeLabs** (`https://solskedelabs.com.br`) para gerenciamento e download pessoal de mídias próprias ou autorizadas, com operação **100% local-first**, sem anúncios, sem telemetria, sem cadastro e sem backend próprio.

- **Application ID:** `br.com.solskedelabs.baixols`
- **Versão:** `1.0.0` (`versionCode = 1`)
- **Idiomas:** Português (Brasil) `pt-BR` e Inglês `en-US`
- **Compatibilidade:** Android 8.0+ (`minSdk = 26`, `targetSdk = 36`, `compileSdk = 36`)

## Funcionalidades Principais
- **Compartilhar direto (`ACTION_SEND`):** Escolha o BaiXols no menu Compartilhar de outro aplicativo.
- **Colagem explícita e prévia clara:** Cole um link, veja miniatura, título, autor, duração e formatos realmente disponíveis (Vídeo MP4, Áudio M4A/MP3, Imagens, Carrosséis/Playlists).
- **Downloads em segundo plano:** Notificação com progresso real e cancelamento imediato.
- **Publicação automática na galeria:** Salva em `Movies/BaiXols`, `Music/BaiXols` e `Pictures/BaiXols` via `MediaStore`.
- **Biblioteca integrada:** Busca, filtros, ordenação, player Media3 ExoPlayer, compartilhamento e exclusão segura.

## Como Compilar e Testar (Windows PowerShell)
```powershell
.\scripts\Setup-BaiXols.ps1
.\scripts\Test-BaiXols.ps1
.\scripts\Build-BaiXols.ps1 -Variant debug
```
Consulte [docs/BUILD_GUIDE.md](docs/BUILD_GUIDE.md) e [docs/RELEASE_GUIDE.md](docs/RELEASE_GUIDE.md) para detalhes de build, testes instrumentados e assinatura de release.

## Licenças Open Source
O BaiXols utiliza `youtubedl-android` (GPL-3.0), `yt-dlp` (Unlicense), `FFmpeg` (LGPL/GPL) e `QuickJS` (MIT). Leia [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) e [docs/LICENSE_COMPLIANCE.md](docs/LICENSE_COMPLIANCE.md).
