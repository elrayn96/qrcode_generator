# Fase 5 — revisão consolidada para validação

Branch `feat/api-gateway`, base `56784f6f6d1cdc82b284d61c9e47e95292b357a3`; checkpoint anterior `077423d7efb2e85e6d9e0840ddf0eb55bb095015`. Esta revisão está disponível para validação; não constitui release certificada. Não efectuar merge para `main` antes de cumprir os critérios finais.

## Instalação e validação Windows

Pré-requisitos: Go 1.27.4, Python 3.15, dependências bloqueadas já instaladas, Git e PowerShell. Preservar o trabalho actual e actualizar a branch:

```powershell
git status --short
git switch feat/api-gateway
git pull --ff-only origin feat/api-gateway
.\services\api-gateway\scripts\Validate-Fase5.ps1 -Format -Benchmarks -Contracts
.\services\api-gateway\scripts\Test-EndToEnd.ps1 -Benchmarks -OpenImages
```

Rever as alterações de `gofmt` e repetir sem `-Format`. O script gera `coverage.out`, `coverage.txt` e `coverage.html` na pasta do Gateway apenas se a execução atingir essa etapa. A opção `-Contracts` exige Redocly CLI instalado previamente. O teste E2E inicia o motor e Gateway em portas locais 18001 e 18080, gera exemplos e preserva relatórios num destino temporário novo. Se uma porta estiver ocupada, escolher `-GatewayPort` e `-EnginePort` diferentes. Para integração real, utilizar um projecto autorizado e uma identidade de teste, mantendo as credenciais fora da árvore de trabalho:

```powershell
.\services\api-gateway\scripts\Validate-Fase5.ps1 -Firebase
.\services\api-gateway\scripts\Test-EndToEnd.ps1 -Firebase -OpenImages
```

O teste remoto existente necessita de `GQR_TEST_UID`; os testes de identidade e E2E requerem `GQR_TEST_ID_TOKEN` de uma conta de teste e utilizam as configurações Firebase existentes. O teste cria recursos temporários com identificador aleatório e remove apenas esses recursos. Não executar em produção antes de rever o adaptador e a limpeza. Não guardar tokens ou respostas de criação de chaves nos relatórios. A região Johannesburg é `africa-south1` na lista oficial de localizações; confirmar a instância real gqr-platform na consola Firebase, sem alteração remota.

Para validação OpenAPI, executar `npx --no-install @redocly/cli lint` se o CLI estiver previamente instalado. Para arranque local consultar README. Utilizar dados fictícios; gerar PNG e SVG, consultar templates, testar preview, personalizações, logótipo e moldura, inspeccionar as imagens e descodificar por telemóvel. Com Firebase, confirmar criação de projecto/aplicação/chave, geração autenticada, consulta de utilização e rejeição 401 após revogação. O cabeçalho `X-API-Key` recebe a chave; nunca usar a chave como Bearer administrativo. Para Android, `X-Android-Package` e `X-Android-Certificate` são declarações não atestadas. Para backend, as restrições utilizam IP de ligação directo. Não confiar em proxies sem configuração explícita.

## Alterações incluídas

- Modelo Firestore v2 por recurso e índice de hashes; quota diária numa transacção com validação da chave e aplicação.
- Restrições e endpoint de utilização, catálogo de templates e integração de autorização pública.
- Token bucket por IP e por aplicação, rejeição de credenciais administrativas nos endpoints públicos e de chaves API na autenticação administrativa.
- Testes de política e integração opt-in de cinco reservas concorrentes; script de validação e documentação.
- Consultas selectivas por recurso, metadados, quota configurável, classificação de indisponibilidade de autenticação e contabilização de resultados.
- Validação JSON estrita, correlação Gateway–Motor, testes E2E e benchmarks locais, incluindo imagens de teste sintéticas.

## Estado e riscos

Não compilado nesta execução: não está instalado o toolchain Go; o executável `go` disponível não é o compilador. Python é 3.12.14; pytest e Ruff não estão instalados. Não foram feitas validações Firebase reais nem benchmarks. Não existe cobertura medida nesta revisão. A baseline Windows comunicada pelo proprietário é histórica (1.026 testes Python e oito pacotes Go aprovados, vet e build aprovados); não representa aprovação das alterações.

Continuam pendentes: validação de compilação/gofmt, suite completa e race; E2E real, Firebase e regressões TS01–TS10; validação OpenAPI completa e medição de custos Spark; validar a migração v1/v2 num ambiente isolado, se existirem dados legados; medir cobertura e atingir os objectivos; executar e interpretar benchmarks. A revisão implementa a lógica central, mas não pode ser declarada concluída enquanto estes critérios estiverem pendentes. Não publicar regras Firestore ou efectuar merge para `main` sem validação.

## Organização dos commits

O checkpoint inicial foi publicado na branch por autorização do proprietário. A revisão posterior mantém a mesma base e preserva o histórico. Após execução de `gofmt`, rever e validar as alterações antes de criar o commit de formatação/correcções. Não adicionar resultados de cobertura, binários ou segredos.

```powershell
git status --short
git diff --check
git diff --stat
# Seleccionar explicitamente os ficheiros efectivamente alterados pelo gofmt e pelas correcções.
```

Não houve remoções de ficheiros da base. Após validação, confirmar branch e remoto e executar manualmente `git push origin feat/api-gateway` para a correcção final; integração na main só após cumprir a Definition of Done.
