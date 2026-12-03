# Limitações e Problemas Conhecidos — BaiXols v1.0.0

1. **Alinhamento de páginas de 16 KB em 5 bibliotecas WebP internas do FFmpeg (`youtubedl-android:0.18.1`, Issue #365):**
   - Os binários principais (`libffmpeg.so`, `libffprobe.so`, `libpython.so`, `libqjs.so`, `libc++_shared.so`) possuem alinhamento compatível, porém o payload comprimido `libffmpeg.zip.so` fornecido pelo artefato upstream `ffmpeg:0.18.1` contém 5 bibliotecas WebP (`libsharpyuv.so`, `libwebp.so`, `libwebpdecoder.so`, `libwebpdemux.so`, `libwebpmux.so`) compiladas com alinhamento de 4 KB. Em dispositivos estritos com páginas de memória de 16 KB (`ps16k`), a invocação do `ffmpeg` pode falhar no linker dinâmico até que o upstream republique `libffmpeg.zip.so` recompilado ou seja adotado um build próprio do FFmpeg.
2. **Mitigação aplicada para `libc++_shared.so` (`youtubedl-android:0.18.1`, Issue #369):**
   - O artefato upstream `ffmpeg:0.18.1` omitiu `libc++_shared.so` exigido por `librubberband.so`. O BaiXols empacota `libc++_shared.so` em `jniLibs/<abi>/` e o copia durante `YtDlpExtractor.initialize()` para `packages/ffmpeg/usr/lib/libc++_shared.so`.
3. **Atualização do binário `yt-dlp`:**
   - O `youtubedl-android:0.18.1` embutia originalmente `yt-dlp 2025.11.12`, que falha no YouTube atual (SABR/403). O BaiXols embarca o binário oficial verificado `yt-dlp 2026.11.23` em `assets/engine/yt-dlp` e o instala na inicialização. Mudanças futuras nas plataformas podem exigir nova atualização de APK ou atualização oficial do motor.
4. **Limitações de redes sociais sem login (Instagram / TikTok / Facebook):**
   - Por decisão de segurança e privacidade (V1 sem login, sem cookies de terceiros e sem evasão de barreiras), conteúdos privados, restritos por idade/região ou bloqueados por rate-limit/anti-bot sem autenticação retornam erro amigável ao usuário.
5. **Pausa/Retomada de Downloads:**
   - O estado `PAUSED` não é exposto na interface porque `yt-dlp` via subprocesso não oferece retomada determinística universal entre plataformas com mesclagem FFmpeg; os usuários dispõem de **Cancelar** e **Tentar novamente**.
6. **Keystore de Release:**
   - A distribuição final assinada para produção requer configuração de keystore privada pelo proprietário (`docs/RELEASE_GUIDE.md`).

5. **Instagram com sessão opcional:** o login local substitui a restrição inicial de V1 sem login. A implementação existe, mas login/2FA e downloads autenticados reais aguardam teste do proprietário. Instagram pode rejeitar WebView, expirar sessão ou limitar extração; reconectar não garante resolução. Ao sair da tela sem salvar, cookies do site podem permanecer no WebView até usar “Cancelar e apagar sessão” ou desconectar em Configurações.
