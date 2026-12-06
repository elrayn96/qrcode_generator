# Gen QR — Website (fase 6)

Editor estático HTML5, CSS e JavaScript ESM. Sem conta obrigatória, publicidade, framework ou geração QR no cliente. A geração oficial é efectuada pelo Gateway e motor da fase 5. Estado: UX V3 implementada incrementalmente, aceitação integral pendente.

## Execução Windows

Na raiz do repositório, em três terminais PowerShell independentes:

```powershell
Set-Location services/qr-engine
python -m src.main
```

Utilize Python 3.15 global com as dependências bloqueadas do [motor](../../services/qr-engine/README.md). Um ambiente virtual é opcional.

```powershell
Set-Location services/api-gateway
Remove-Item Env:FIREBASE_PROJECT_ID,Env:GOOGLE_APPLICATION_CREDENTIALS -ErrorAction SilentlyContinue
go run ./cmd/gateway
```

Go 1.27.4. Os endpoints anónimos podem ser utilizados sem Firebase; não é necessário obter tokens ou utilizar credenciais administrativas. Confirme `/healthz` e `/readyz` do Gateway.

```powershell
.\apps\web\scripts\Start-Web.ps1
```

Abra `http://127.0.0.1:9000/`. O servidor de desenvolvimento escuta loopback por defeito e encaminha exactamente GET `/v1/templates` e POST `/v1/qr/preview`, `/v1/qr/generate` para o Gateway em loopback, porta 8080. Para outra porta local: `-GatewayPort 8081`. Não utilize `file://` nem desactive CORS. A produção requer origem única e encaminhamento explícito destes endpoints; não utilizar o servidor de desenvolvimento publicamente. Nenhum deployment foi efectuado.

### Teste no Samsung pela LAN privada

Na rede Wi-Fi de confiança, identifique o IPv4 da interface Wi-Fi (não o IP WAN, VPN ou adaptador virtual):

```powershell
Get-NetIPConfiguration
Get-NetConnectionProfile
```

Use o IPv4 privado correcto do computador. Exemplo (substituir pelo IP real):

```powershell
$LanIp = '192.168.1.20'
.\apps\web\scripts\Start-Stack.ps1 -LanIp $LanIp
```

Se os dois serviços já estiverem a correr em loopback, execute apenas `.\apps\web\scripts\Start-Web.ps1 -LanIp $LanIp`. O servidor HTTP vincula-se ao IP privado indicado (não `0.0.0.0`), verifica Host e Origin, e mantém o proxy limitado a três rotas públicas. O Gateway e motor não precisam de ficar expostos à LAN.

Noutro terminal, verifique `Get-NetTCPConnection -LocalPort 9000 -State Listen` e `Invoke-WebRequest "http://${LanIp}:9000/"`. No Samsung ligado ao mesmo Wi-Fi, abra `http://192.168.1.20:9000/`, substituindo pelo IP real. Se falhar, verifique perfil de rede privada, firewall e isolamento de clientes no router; não desactive a firewall nem abra a porta no router. Apenas se necessário, numa consola administrativa e numa rede privada de confiança:

```powershell
New-NetFirewallRule -DisplayName 'GQR Web LAN temporaria' -Direction Inbound -Action Allow -Protocol TCP -LocalPort 9000 -LocalAddress $LanIp -RemoteAddress LocalSubnet -Profile Private
```

Termine o servidor com Ctrl+C e remova a regra temporária: `Remove-NetFirewallRule -DisplayName 'GQR Web LAN temporaria'`. HTTP LAN não cifra dados; teste somente conteúdo fictício. Clipboard de imagem e outras APIs podem exigir HTTPS. Não utilizar esta configuração em produção. A ligação física ao Samsung depende da rede Windows e ainda precisa de validação.

Como alternativa, `./apps/web/scripts/Start-Stack.ps1` utiliza o Python disponível no PATH e inicia os serviços em processos separados (sem Firebase no processo filho do Gateway). O script não instala dependências nem fecha processos antigos. O [portal independente](../developers/README.md) é executado na porta 9001, sem dependência do editor.

## Arquitectura

- `js/model.js`: tipos, payload, validação, presets locais e nomes de ficheiros.
- `js/api.js`: transporte, MIME, limite de 32 MiB, cancelamento, revisão, debounce e resguardo Retry-After.
- `js/editor.js`: conteúdo, personalização e preview/exportação; `colors.js` e `color-math.js`: HSV, HEX, RGB e interpolação, alfa limitado ao fundo.
- `js/history.js`: IndexedDB, transacção local, 50 registos/25 MiB, opt-in; Link e Texto sem logótipo. Identificador aleatório por QR, até 30 metadados de exportação e a última imagem por registo.
- `js/phone.js`: selector internacional pesquisável, indicativos locais derivados da metadata libphonenumber (licença Apache 2.0 em `assets/phone/LICENSE.txt`), sem acesso à agenda ou serviço externo. Validação estrutural, não certifica atribuição do número.
- `js/app.js`, `ui.js`, `i18n.js`: rotas, preferências, componentes sem HTML dinâmico e tradução inicial PT/EN.
- `css/`: tokens e layout responsivo; `scripts/`: servidor de desenvolvimento restrito e launcher PowerShell.

## Testes

Com Node.js 22+ e Python disponíveis:

```powershell
Set-Location apps/web
node --test tests/*.test.mjs
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
python tests/proxy_test.py
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
Get-ChildItem js -Filter *.js | ForEach-Object {
    node --check $_.FullName
    if ($LASTEXITCODE -ne 0) { throw 'JavaScript inválido' }
}
```

Playwright opcional, apenas dependência de desenvolvimento: instalar `npm install --no-save --package-lock=false playwright` e `npx playwright install chromium` se ainda não disponível. Executar com servidor web iniciado:

```powershell
node tests/browser.cjs
$env:GQR_REAL_API = '1'
node tests/browser.cjs
Remove-Item Env:GQR_REAL_API
```

O primeiro teste simula a resposta HTTP em contexto de teste; o segundo exige Gateway e motor reais. O mock não é um QR genuíno. Para capturas, definir `GQR_SCREENSHOTS` para um directório externo aos commits. Confirmar visualmente PNG/SVG e descodificar com leitor independente antes de aceitar fase 6.

## Privacidade e limites

Refinamento: miniaturas dos modelos são pedidas ao Gateway com `https://example.com`, uma de cada vez, apenas quando visíveis; cache de até 40 respostas em memória, nunca conteúdo do utilizador. Não existe miniatura falsa em caso de erro. Os modelos com logótipo usam símbolo geométrico original Gen QR (PNG local incorporado) e nível H. O undo guarda até 20 alterações de estilo/opções/margem em memória. O slider de tamanho do logótipo usa valores inteiros 5–20%; a recomendação de margem é 0–1 módulo (o contrato permite inteiros 0–4 e valores antigos são preservados). Nenhuma biblioteca de ícones ou dependência de execução foi acrescentada.

O conteúdo é enviado apenas para o endpoint local configurado, não para URLs inseridos pelo utilizador. Rascunhos em memória; preferências não sensíveis em localStorage. Histórico deve ser activado ou marcado explicitamente na exportação. Apenas Link e Texto sem logótipo entram no histórico novo. O utilizador pode eliminar registos anteriores nas Definições. Não há encriptação do IndexedDB, sincronização, telemetria ou PWA offline. O motor exige H quando existe logótipo; o editor aplica H ao seleccionar um logótipo, mas não garante leitura. A transparência usa `transparent: true` conforme schema e motor. A eliminação do histórico não elimina ficheiros descarregados no sistema operativo.

UX V3: página inicial informativa, navegação com selectores de idioma/tema compactos, SVG originais, preview sticky no desktop e superior compacto em mobile, formas e preenchimentos lado a lado, novos modelos com gradientes radiais, olhos independentes, molduras e logótipo oficial. Domínios sem protocolo são normalizados para HTTPS; endereços locais de nome único exigem HTTP(S) explícito. IDNs devem ser introduzidos em punycode ASCII. O historial de exportação agrupa PNG/SVG do mesmo QR lógico, sem deduplicar por conteúdo, e distingue metadados de ficheiros descarregados. Não inclui imagens ilustrativas da referência.

Limitações desta entrega: validação integral do Gateway e motor, Playwright nos sete viewports e motores alternativos, auditoria de contraste/zoom e leitura independente pendentes. Traduções PT/EN ampliadas, mas mensagens dinâmicas e acessibilidade requerem uma QA sistemática. Validação telefónica estrutural não substitui libphonenumber de execução; contactos do dispositivo não são acedidos. A política e os termos continuam rascunhos para revisão jurídica. Não declarar fase concluída.
