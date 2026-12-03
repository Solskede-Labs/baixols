# Política e Controles de Segurança — BaiXols

## 1. Princípios
- Todas as URLs, textos compartilhados, metadados e mídias baixadas são tratados como entradas não confiáveis.
- Nenhum componente de rede habilita tráfego em texto claro (`cleartextTrafficPermitted="false"` em `res/xml/network_security_config.xml`).
- Nenhum segredo, token, senha ou chave de assinatura é armazenado no repositório.

## 2. Componentes Exportados
- Apenas `MainActivity` é exportada no `AndroidManifest.xml` (`LAUNCHER` e `ACTION_SEND` `text/plain`).
- `DownloadForegroundService` possui `android:exported="false"`.
- `FileProvider` possui `android:exported="false"` com `grantUriPermissions="true"` e caminhos restritos em `res/xml/file_paths.xml`.
- `allowBackup="false"` com regras de exclusão em `data_extraction_rules.xml` e `backup_rules.xml`.

## 3. Verificação de Atualizações (Desabilitada na v1.0.0)
- `BuildConfig.APP_UPDATE_CHECK_ENABLED = false` enquanto `https://solskedelabs.com.br/baixols/releases/latest.json` não existir.
- `UpdateManifestValidator` exige `https://`, domínio `solskedelabs.com.br`, SHA-256 de 64 hexadecimais e `versionCode` estritamente maior.

## 4. Conformidade Ética e Legal
- O BaiXols **não** implementa quebra de DRM, evasão de CAPTCHA, bypass de autenticação ou coleta de cookies/credenciais de terceiros.
