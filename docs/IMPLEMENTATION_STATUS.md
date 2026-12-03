# Status de Implementação — BaiXols v1.0

Última atualização: 2026-12-01

## Resumo de Fases

| Fase | Descrição | Status | Observações |
|---|---|---|---|
| Fase 0 | Foundation (Ambiente, Dependências, Gradle, Gate Zero) | **CONCLUÍDA** | SDK 36, JDK 21, Gradle 8.14.8, AVD `BaiXols_API36`, Gate Zero executado em emulador real. |
| Fase 1 | Core (Abstrações, `MediaExtractor`, Fila, Room, Storage) | **CONCLUÍDA** | `YtDlpExtractor`, `DownloadStateMachine`, Room, DataStore, `MediaStorageManager`. |
| Fase 2 | Experience (Design System, Telas, Acessibilidade) | **CONCLUÍDA** | Tema BaiXols/SolskedeLabs, 5 telas, `pt-BR`/`en-US`, alvos `>=48dp`. |
| Fase 3 | Native Integration (Sharesheet, MediaStore, Notificações, Service, Player) | **CONCLUÍDA** | `ACTION_SEND`, `DownloadForegroundService`, Media3 ExoPlayer, `FileProvider`. |
| Fase 4 | Hardening (Segurança, Testes Adversariais, Performance, Resiliência) | **CONCLUÍDA** | `UrlSecurityValidator`, `LogRedactor`, `UpdateManifestValidator`, 20 unit tests. |
| Fase 5 | Qualification (Build, Unit Tests, Lint, Instrumented, Gate Zero, Screenshots) | **CONCLUÍDA** | 20/20 unit, Lint 0 erros, R8 pass, 2/2 UI tests, 4/4 Gate Zero, 6 screenshots. |
| Fase 6 | Release (APK Debug Assinado, Scripts, CI, Documentação, Evidências) | **CONCLUÍDA (Debug)** | `dist/BaiXols-1.0.0-debug.apk` verificado (`apksigner` + `zipalign` + SHA-256). Release final aguarda keystore privada do proprietário. |

## Finalização — sessão opcional do Instagram (2026-12-01)

- Concluída integração do gerenciador com AppContainer e yt-dlp (metadados e downloads), usando cookies somente para URLs validadas do Instagram.
- Login na página oficial em Activity interna, WebView sem ponte JavaScript, acesso a arquivos ou conteúdo, com navegação HTTPS restrita, cancelamento de erros TLS e proteção contra screenshots.
- Configurações e falha de prévia do Instagram oferecem conexão; depois de salvar, usar “Tentar novamente”. Desconexão apaga arquivo local, cookies do WebView e WebStorage.
- Sessões são credenciais sensíveis privadas do app, excluídas de backup. Não há coleta de cookies de Chrome ou outros apps. O site oficial recebe a autenticação normalmente.
- Login autenticado e download em aparelho ARM64 continuam NOT TESTED até validação pelo proprietário; não há promessa de eliminar bloqueios do Instagram.
- Assinatura de produção continua pendente da chave do proprietário. APK debug destina-se à validação pessoal.

### Verificação final executada

- 24/24 testes unitários aprovados; Lint: 0 erros, 18 avisos.
- assembleDebug e assembleRelease com R8 aprovados (evidence/final-build.log). Release não assinado.
- 4/4 testes de interface aprovados no emulador Android 16 via instrumentação direta (evidence/final-ui-verified.log). O runner Gradle inicialmente encerrou com “Process crashed”; instalação explícita e execução ADB concluíram os três testes.
- APK em dist atualizado e verificado por apksigner (v2) e zipalign; SHA-256 em dist/SHA256SUMS.txt.
- Download local por Wi-Fi disponibilizado temporariamente por scripts/Serve-BaiXols.py, servindo apenas o APK por 30 minutos; endpoint conferido com HTTP 200. Nenhum envio remoto ou publicação pública.

## Download local por Wi-Fi — correção
Servidor agora usa ThreadingHTTPServer e timeout por conexão para evitar bloqueio por requisições incompletas. QR Code em dist/BaiXols-download-QR.png. Script Allow-BaiXols-Wifi.ps1 solicita administração para liberar TCP 8765 somente em 192.168.0.4 e LocalSubnet, removendo a regra após 30 minutos. HTTP HEAD confirmado com status 200; acesso efetivo pelo celular depende da rede e validação do proprietário.

## Rebranding SolskedeLabs e preparação de produção — 2026-12-01

- Identidade migrada de verde genérico para grafite/dourado do site da SolskedeLabs, com temas claro/escuro, símbolo vetorial novo, wordmark endossado, splash e ícones adaptativos.
- Ícone de notificação separado em viewport 24, corrigindo as margens do launcher reutilizado em setSmallIcon.
- Tela inicial com hierarquia editorial e explicação do formato; teclado recolhido ao consultar e ação desabilitada sem link. Sobre contém link de marca; aviso de privacidade atualizado para sessão opcional.
- Rebranding: 24/24 unitários, Lint 0 erros/18 avisos, builds debug e release R8 aprovados (evidence/rebrand-build.log e rebrand-release.log).
- Sem nova validação visual/instrumentada no Android: proprietário pediu validação diretamente no celular e economia de créditos.
- Scripts Sign-BaiXols.ps1, Finalize-BaiXols.ps1 e Share-BaiXols.ps1 preparados. Primeiro uso cria chave apenas mediante comando do proprietário, assina release, gera QR do APK e inicia compartilhamento Wi-Fi temporário. Sintaxe PowerShell e Python verificadas; fluxo com chave privada real e UAC aguarda execução do proprietário.
- Guia completo em docs/RELEASE_GUIDE.md. Limitações de Instagram autenticado e FFmpeg/16 KB continuam abertas. Não foi gerada chave privada do proprietário nem publicado release remoto.

- Verificação adicional curta: servidor parametrizado e geração de QR aprovados com HTTP 200/tamanho correto; processo de teste encerrado e QR de teste removido para não confundir com produção. APK debug atualizado verificado com apksigner e zipalign.

## Correção PowerShell 5.1 — compartilhamento do release

O proprietário gerou a chave e os APKs release assinados com sucesso. Corrigida a perda de aspas em python -c na descoberta de IP e verificação de QR: comandos movidos para Wifi-BaiXols.py. Retomar apenas com scripts/Share-BaiXols.ps1, sem recriar chave ou recompilar.

## Inicialização em aparelho e canal de atualização — 2026-12-01

O proprietário reportou falha comum “Não foi possível preparar o motor de download” em todas as redes. Binários ARM64 e extractNativeLibs foram conferidos no APK, sem evidência de arquivo ausente. Causa em aparelho ainda não confirmada. yt-dlp embarcado agora é instalado antes do fallback raw upstream; falhas incluem etapa e cadeia de causas redigida na UI/diagnóstico. Relatório inclui tamanho de página de memória. Não afirmar resolução do motor antes de reteste real.

Canal HTTPS https://solskedelabs.com.br/baixols/releases/latest.json ativado. Consulta na abertura e botão em Configurações; erros/404 não interrompem o app. Atualização disponível abre download oficial no navegador, e a instalação exige ação do usuário. Não há instalação silenciosa nem download interno com verificação própria de hash. A assinatura é verificada pelo Android ao instalar.

versionName preservado em 1.0.0; versionCode passou a 2 para atualizar o primeiro release (code 1). Reutilizar a chave já criada, sem desinstalar o release. Release-BaiXols.ps1 gera dist/latest.json apenas após build assinado; hospedagem não foi publicada e requer etapa posterior do proprietário.

Verificação: 25 testes unitários aprovados após redirecionar TEMP/TMP para build/verification-temp no D:. A primeira tentativa teve 12 falhas de infraestrutura por falta de espaço no C:, não falhas de asserção. Lint: 0 erros, 19 avisos. Build/resultado completo em evidence/engine-update-final.log. O funcionamento do motor no aparelho do proprietário permanece pendente de reteste.

Correção pontual: falha OSError 22 ao salvar QR não encerra mais o servidor. PNG codificado em memória e gravado em arquivo único por execução; Share mostra erro real do processo e mantém link disponível mesmo se imagem falhar. Sem rebuild Android.

## Causa confirmada da falha do motor em release — 2026-12-01

Mensagem real do aparelho e mapping.txt identificam df.a como org.apache.commons.compress.archivers.zip.AsiExtraField e df.f como ExtraFieldUtils. O registro reflexivo dos campos ZIP falhava após otimização R8 (“class ... is not a concrete class”), antes da extração do Python. Adicionada regra keep ao pacote ZIP de Commons Compress, incluindo classes concretas e construtores. versionCode aumentado para 3, mantendo versionName 1.0.0 e a chave existente. Reteste no aparelho após gerar release assinado continua necessário.

Verificação da correção ZIP/R8: assembleRelease aprovado (evidence/r8-zip-fix.log). Inspeção direta do DEX confirma AsiExtraField presente como classe concreta e construtor público sem argumentos preservado. Não equivale a reteste em aparelho.
