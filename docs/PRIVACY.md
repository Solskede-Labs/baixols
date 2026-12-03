# Política de Privacidade — BaiXols (Local-First)

- **Coleta de dados:** Zero. O BaiXols não envia links, históricos, diagnósticos, métricas de uso ou identificadores para nenhum servidor.
- **Telemetria e Anúncios:** Inexistentes. Nenhum SDK de analytics, rastreamento ou publicidade está presente no código ou nas dependências.
- **Área de transferência:** Nunca é lida automaticamente em segundo plano ou na abertura do app; a leitura ocorre exclusivamente quando a pessoa toca no botão explícito **Colar**.
- **Credenciais:** O aplicativo não solicita nem armazena senhas ou sessões de redes sociais.
- **Diagnósticos locais:** A geração do arquivo de diagnóstico (`diagnostics/baixols-diagnostics.txt`) ocorre apenas sob ação explícita do usuário em Configurações e passa por redação de tokens/credenciais (`LogRedactor`).
- **Armazenamento:** Arquivos salvos ficam apenas no dispositivo (`Movies/BaiXols`, `Music/BaiXols`, `Pictures/BaiXols`) e o histórico de fila permanece exclusivamente no banco SQLite local (`baixols.db`).

## Atualização 2026-12-01: Instagram opcional

A decisão inicial “sem login” passa a permitir login opcional diretamente no site oficial do Instagram em WebView interno do BaiXols. Não há formulário próprio ou ponte JavaScript para coletar senha. Cookies de sessão são credenciais sensíveis: salvos no armazenamento privado noBackupFilesDir, usados somente em URLs validadas do Instagram e removidos por “Sair e apagar sessão”. O WebView possui armazenamento separado de navegadores externos, mas compartilhado entre WebViews do próprio app. Não se garante anonimato perante a Meta nem funcionamento livre de limitações da conta. Não há bypass de autenticação, CAPTCHA ou DRM. Sessão autenticada real ainda não verificada. Referência de API: https://developer.android.com/reference/android/webkit/WebView.
