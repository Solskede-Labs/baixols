# Produção — BaiXols 1.0.0

## Primeiro release: o que o proprietário precisa fazer

Abra um PowerShell normal na pasta do projeto e execute:

```powershell
cd D:\2026\baixols
.\scripts\Finalize-BaiXols.ps1 -CreateKeystore
```

1. Escolha uma senha forte (mínimo 12 caracteres) e confirme no terminal. Não envie a senha pelo chat.
2. O comando cria sua chave privada PKCS12 RSA 4096 em `%LOCALAPPDATA%\SolskedeLabs\Signing\baixols-release.p12`, fora do repositório. Guarde uma cópia criptografada e a senha em um gerenciador. Se você já possui chave de produção, use `-KeystorePath` e omita `-CreateKeystore`.
3. O build gera release com R8, assina e verifica os APKs ARM64 e universal, alinhamento e hashes. As senhas ficam apenas no ambiente temporário do processo e são removidas/restauradas antes de iniciar o compartilhamento.
4. Aceite “Sim” no controle de conta do Windows: uma regra temporária libera apenas a porta escolhida (8876 por padrão), no IP local, para aparelhos da mesma sub-rede. Servidor e regra duram 60 minutos.
5. O QR Code `dist/BaiXols-download-QR.png` abre automaticamente. Leia com o celular conectado à mesma Wi-Fi e instale o APK ARM64. Para outro tipo de aparelho, execute com `-Universal`.

O comando não publica nada na internet e não envia código ao GitHub. É uma distribuição local de release assinado.

## Atenção ao trocar o APK de teste pelo release

O APK atual usa chave debug. O Android não permite substituí-lo por um APK com outra assinatura mantendo o mesmo pacote. Desinstale o debug antes de instalar o primeiro release: configurações, fila, biblioteca interna e sessão do Instagram serão perdidas. Preserve os arquivos importantes antes da troca. Depois disso, mantenha a mesma chave para atualizar os releases. O versionCode permanece 1 por exigência desta V1; precisa crescer nos releases futuros.

## Nas próximas vezes

```powershell
.\scripts\Finalize-BaiXols.ps1
```

Para apenas gerar outro QR Code de um release já assinado:

```powershell
.\scripts\Share-BaiXols.ps1
```

Se a descoberta automática escolher outra interface, informe `-BindAddress 192.168.0.4` (substitua pelo IPv4 atual da Wi-Fi). Se a porta estiver ocupada, use `-Port 8877`. Logs: `evidence/share-apk.log`, `evidence/share-apk-error.log`, `evidence/wifi-firewall.log`. Mantenha o computador ligado. Redes de convidados/isolamento de clientes podem impedir acesso mesmo com firewall liberado.

Para usar uma chave já existente, o script pressupõe a mesma senha para keystore e chave; para chaves legadas com senhas diferentes, utilize as quatro variáveis BAIXOLS_KEYSTORE_PATH, BAIXOLS_KEYSTORE_PASSWORD, BAIXOLS_KEY_ALIAS e BAIXOLS_KEY_PASSWORD diretamente com Release-BaiXols.ps1 -IncludeReleaseIfSigned.

## Estado técnico e validação em aparelho

- Rebranding compilado em debug e release com R8. 24 testes unitários aprovados; Lint com 0 erros e 18 avisos.
- A revisão adicional em emulador foi interrompida a pedido do proprietário para economizar créditos. Não afirmar que esta nova interface passou por testes instrumentados ou inspeção visual em execução.
- Validar no celular: Compartilhar → BaiXols; YouTube e Instagram (com e sem sessão), escolha de formato, download em segundo plano, cancelar, galeria/biblioteca, player, temas claro/escuro e ícone de notificação.
- Instagram autenticado não está classificado como VERIFIED. Login opcional não garante que a plataforma libere extração.
- Dispositivos estritos de 16 KB ainda podem falhar no FFmpeg: 5 bibliotecas WebP do payload upstream usam alinhamento 4 KB. Assinar não corrige isso; ver KNOWN_ISSUES.md e PLATFORM_COMPATIBILITY.md.

## Antes de distribuição pública

Disponibilizar o código-fonte correspondente e avisos conforme as licenças dos componentes embarcados (ver LICENSE_COMPLIANCE.md), resolver/qualificar as limitações acima e preparar hospedagem HTTPS com APKs e SHA-256. Publicação remota requer autorização explícita. O atual QR Code serve só para a rede local.

Para Google Play, há também cadastro, políticas da loja, AAB/upload key e Play App Signing. Se quiser manter compatibilidade de assinatura com a distribuição direta, planeje a mesma chave de assinatura antes de configurar a loja. Referência oficial: https://developer.android.com/studio/publish/app-signing.

## Atualização do canal oficial (build code 2)

A primeira correção mantém versionName 1.0.0 e aumenta versionCode para 2. Execute Finalize-BaiXols.ps1 sem -CreateKeystore para assinar com a chave existente e gerar o QR. Instale por cima do release anterior; não desinstale.

Após o build assinado, dist/latest.json estará pronto. Para ativar atualizações para quem instalar este build ou posterior, hospede esse JSON em https://solskedelabs.com.br/baixols/releases/latest.json e o APK universal na apkUrl indicada. Publique APK antes do manifesto, preserve assinatura e aumente versionCode a cada release. Use cache curto/no-cache para latest.json. O primeiro APK (code 1), que não consultava o canal, precisa receber esta correção uma vez manualmente. Este build e os seguintes conseguem consultar atualizações futuras sem reinstalação prévia.

O fluxo informa atualização e abre o navegador para baixar. O usuário abre o APK baixado e confirma Atualizar no Android. O app não força instalação ao terminar download do navegador. Manifestos UTF-8 com BOM do Windows PowerShell são aceitos. JSON contém SHA-256 para distribuição, mas o navegador não faz a verificação desse hash pelo app.

## Publicação oficial automatizada

Depois de gerar e assinar o release, faça commit das alterações correspondentes e execute `./scripts/Publish-BaiXols.ps1`. O script valida hash, tamanho e certificado, envia o código e publica APK e manifesto juntos em um release. O site sincroniza novos releases estáveis por GitHub Actions e o push dispara o deploy Vercel. A chave permanece local. O versionCode deve aumentar. O código 3 já está publicado.
