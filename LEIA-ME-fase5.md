# Fase 5 — revisão consolidada e procedimento de validação

Branch `feat/api-gateway`, base `56784f6f6d1cdc82b284d61c9e47e95292b357a3`; checkpoint anterior `077423d7efb2e85e6d9e0840ddf0eb55bb095015`. Implementação e validação funcional aprovadas em 30/11/2026. Não constitui release certificada ou deployment público.

## Instalação e validação Windows

Em 30/11/2026, o proprietário executou a validação: a saída fornecida mostra os testes Go normais aprovados; o script interrompeu em `go test -race` porque CGO estava desactivado. Isto não constitui falha dos testes unitários, mas o race detector não foi executado naquela tentativa. Posteriormente passou no GitHub Actions.

Pré-requisitos: Go 1.27.4, Python 3.15, dependências bloqueadas já instaladas, Git e PowerShell. Preservar o trabalho actual e actualizar a branch:

```powershell
git status --short
git switch feat/api-gateway
git pull --ff-only origin feat/api-gateway
.\services\api-gateway\scripts\Validate-Fase5.ps1 -Format -Benchmarks -Contracts
.\services\api-gateway\scripts\Test-EndToEnd.ps1 -Benchmarks -OpenImages
```

### Race detector no Windows

Verificar o ambiente antes de repetir a validação. Na pasta `services/api-gateway`:

```powershell
go env CGO_ENABLED
Get-Command gcc -ErrorAction SilentlyContinue
gcc --version
$env:CGO_ENABLED = '1'
go test -race ./... -count=1
```

Só executar `gcc --version` e activar CGO se existir um compilador C compatível com o Go instalado no PATH. Caso contrário, configurar esse compilador ou utilizar CI Linux. Se não for possível nesta sessão, executar separadamente vet, build, cobertura e benchmarks (ver README do Gateway); registar race como pendente, sem alterar os testes para o omitir da aceitação final.

Rever as alterações de `gofmt` e repetir sem `-Format`. O script gera `coverage.out`, `coverage.txt` e `coverage.html` na pasta do Gateway apenas se a execução atingir essa etapa. A opção `-Contracts` exige Redocly CLI instalado previamente. O teste E2E inicia o motor e Gateway em portas locais 18001 e 18080, gera exemplos e preserva relatórios num destino temporário novo. Se uma porta estiver ocupada, escolher `-GatewayPort` e `-EnginePort` diferentes. Para integração real, utilizar um projecto autorizado e uma identidade de teste, mantendo as credenciais fora da árvore de trabalho:

```powershell
.\services\api-gateway\scripts\Validate-Fase5.ps1 -Firebase
.\services\api-gateway\scripts\Test-EndToEnd.ps1 -Firebase -OpenImages
```

### Identidade Firebase local

As variáveis existentes `FIREBASE_PROJECT_ID` e `GOOGLE_APPLICATION_CREDENTIALS` são reutilizadas pelo Admin SDK. A conta de serviço administrativa não é um ID Token de utilizador.

Se já existir um ID Token válido em `GQR_TEST_ID_TOKEN`, o script reutiliza-o e compara o UID com `GQR_TEST_UID` quando configurado. Caso contrário, realiza login Email/Password da conta de teste, com introdução interactiva da palavra-passe oculta. A única configuração adicional para login é a Web API Key do projecto (Firebase Console → Project settings → General → Web API Key). Pode ser introduzida no prompt local ou definida na sessão PowerShell:

```powershell
$env:GQR_FIREBASE_WEB_API_KEY = Read-Host 'Firebase Web API Key'
.\services\api-gateway\scripts\Test-FirebaseIdentity.ps1 -SignIn -EndToEnd -OpenImages
```

O script obtém o ID Token através da API HTTPS Firebase, define temporariamente `GQR_TEST_ID_TOKEN` e `GQR_TEST_UID`, verifica a identidade usando o SDK administrativo e, com `-EndToEnd`, valida administração, geração autenticada, quota e revogação da chave API com recursos de teste. As variáveis anteriores são restauradas no fim; não se guardam palavras-passe, tokens ou credenciais em ficheiros. Se já tiveres um token válido, omite `-SignIn` e a Web API Key. Utiliza exclusivamente uma conta de teste existente. Nunca enviar credenciais ou tokens pela conversa.

A região Johannesburg é `africa-south1` na lista oficial; confirmar a instância real na consola Firebase. Não alterar regras, índices ou contas de produção.

Para validação OpenAPI, executar `npx --no-install @redocly/cli lint` se o CLI estiver previamente instalado. Para arranque local consultar README. Utilizar dados fictícios; gerar PNG e SVG, consultar templates, testar preview, personalizações, logótipo e moldura, inspeccionar as imagens e descodificar por telemóvel. Com Firebase, confirmar criação de projecto/aplicação/chave, geração autenticada, consulta de utilização e rejeição 401 após revogação. O cabeçalho `X-API-Key` recebe a chave; nunca usar a chave como Bearer administrativo. Para Android, `X-Android-Package` e `X-Android-Certificate` são declarações não atestadas. Para backend, as restrições utilizam IP de ligação directo. Não confiar em proxies sem configuração explícita.

## Alterações incluídas

- Modelo Firestore v2 por recurso e índice de hashes; quota diária numa transacção com validação da chave e aplicação.
- Restrições e endpoint de utilização, catálogo de templates e integração de autorização pública.
- Token bucket por IP e por aplicação, rejeição de credenciais administrativas nos endpoints públicos e de chaves API na autenticação administrativa.
- Testes de política e integração opt-in de cinco reservas concorrentes; script de validação e documentação.
- Consultas selectivas por recurso, metadados, quota configurável, classificação de indisponibilidade de autenticação e contabilização de resultados.
- Validação JSON estrita, correlação Gateway–Motor, testes E2E e benchmarks locais, incluindo imagens de teste sintéticas.

## Estado e riscos

No ambiente da revisão não estavam disponíveis Go e Python nas versões requeridas. Posteriormente, a saída Windows de 30/11/2026 confirmou a aprovação dos testes Go normais, que também compilam os pacotes testados. Inicialmente, race foi bloqueado por CGO desactivado no Windows; posteriormente foi aprovado no CI Linux, tal como vet/build. Os resultados de cobertura, Firebase e benchmarks estão registados. A baseline Windows anterior (1.026 testes Python e oito pacotes Go aprovados, vet e build aprovados) continua histórica.

Estado actualizado: CI Go, Python, documentação e contratos aprovados; race, vet e build aprovados no CI; cobertura global com Firestore 90,2%; benchmarks e persistência real aprovados. Identidade válida, E2E autenticado, testes TS01–TS10 no âmbito do servidor e confirmação visual do proprietário aprovados. Permanecem limitações de cobertura de caminhos do SDK, atestação Android e descodificação automatizada independente. Migração v1/v2 só se existirem dados legados. Não publicar regras Firestore ou efectuar merge para `main` sem validação.

## Organização dos commits

O checkpoint inicial foi publicado na branch por autorização do proprietário. A revisão posterior mantém a mesma base e preserva o histórico. Após execução de `gofmt`, rever e validar as alterações antes de criar o commit de formatação/correcções. Não adicionar resultados de cobertura, binários ou segredos.

```powershell
git status --short
git diff --check
git diff --stat
# Seleccionar explicitamente os ficheiros efectivamente alterados pelo gofmt e pelas correcções.
```

Não houve remoções de ficheiros da base. Após validação, confirmar branch e remoto e executar manualmente `git push origin feat/api-gateway` para a correcção final; integração na main só após cumprir a Definition of Done.
