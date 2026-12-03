# Especificação do Produto — BaiXols v1.0

- **Nome:** BaiXols
- **Slogan:** Baixou, salvou.
- **Desenvolvedora:** SolskedeLabs (`https://solskedelabs.com.br`)
- **Application ID:** `br.com.solskedelabs.baixols`
- **Versão:** `1.0.0` (`versionCode = 1`)
- **Idiomas:** Português (Brasil) `pt-BR` (principal) e Inglês `en-US` (secundário)

## 1. Público e Proposta de Valor
O BaiXols é um gerenciador e baixador pessoal de mídias, **local-first**, voltado a pessoas comuns sem conhecimento técnico, que desejam salvar conteúdos próprios ou autorizados a partir de um link compartilhado ou colado.
Complexidades técnicas (codecs, streams, containers, FFmpeg, runtime JS) permanecem encapsuladas.

## 2. Plataformas-Alvo da V1
1. **YouTube** (vídeos, Shorts, áudio MP3/M4A, MP4, seleção de resolução, legendas, miniaturas, playlists selecionadas)
2. **Instagram** (Reels, vídeos, fotos, carrosséis com seleção de itens, miniaturas, sem login)
3. **TikTok** (vídeos, fotos/carrosséis, áudio, miniaturas, links encurtados, preservação de autoria)
4. **Facebook** (Reels, vídeos, publicações públicas compatíveis, links de compartilhamento, áudio)
5. **Outros sites compatíveis** (suporte dinâmico conforme capacidade real do extrator, sem inventar opções indisponíveis)

## 3. Fluxos Principais
- **Fluxo A — Colar link:** Usuário cola via botão explícito "Colar" (nunca captura área de transferência em segundo plano), aplicativo detecta plataforma, consulta metadados/formatos reais, exibe prévia simples (com modo avançado recolhido), inicia download, mostra progresso e salva no MediaStore + Biblioteca local.
- **Fluxo B — Compartilhar (`ACTION_SEND`):** Usuário escolhe BaiXols no Sharesheet do Android a partir de outro app; BaiXols extrai a URL da mensagem recebida com segurança, abre a prévia e permite baixar com 1 toque.

## 4. Telas Obrigatórias
1. **Início (`Home`)**: Identidade BaiXols, campo de link, botão explícito Colar, botão Baixar, detecção da plataforma, indicação das plataformas principais, downloads ativos e recentes, estados vazios acolhedores.
2. **Prévia (`Preview` - Bottom Sheet)**: Miniatura, título, autor, duração, plataforma, tipo de mídia, qualidade, tamanho estimado (ou "Indisponível" quando ausente), formato, confirmação. Padrão simples (melhor MP4 compatível vídeo+áudio) + modo avançado recolhido (resoluções, formatos, bitrate, legendas, áudio).
3. **Downloads**: Fila persistente, progresso real, velocidade, transferido, ETA, estado (`Na fila`, `Preparando`, `Baixando`, `Processando`, `Finalizando`, `Concluído`, `Falhou`, `Cancelado`, `Interrompido`), ações de cancelar e tentar novamente.
4. **Biblioteca**: Filtros (Todos, Vídeos, Áudios, Imagens), pesquisa, ordenação, reprodução integrada (Media3/visualizador), compartilhamento via `FileProvider`/content URI, detalhes do arquivo, exclusão mediante confirmação e reconciliação de arquivos removidos externamente.
5. **Configurações**: Tema (Sistema/Claro/Escuro), Idioma (`pt-BR`/`en-US`), Qualidade padrão, Formato padrão, Downloads simultâneos (1 padrão, até 2), Somente Wi-Fi, Pasta pública/MediaStore, Limpeza de cache, Informações do motor, Exportação explícita de diagnóstico local, Sobre, Licenças open source, Privacidade, Atualizações (canal futuro desabilitado).
