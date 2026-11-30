# Fase 5 — checkpoint de implementação (não validado)

Branch `feat/api-gateway`, base `56784f6f6d1cdc82b284d61c9e47e95292b357a3`. Este pacote contém apenas alterações relativamente à base. Não constitui uma release, nem uma implementação certificada. Não efectuar merge ou push antes da conclusão da validação e das lacunas abaixo.

## Instalação e validação Windows

Pré-requisitos: Go 1.27.4, Python 3.15, dependências bloqueadas já instaladas, Git e PowerShell. Preservar o trabalho actual e extrair sobre uma cópia limpa da branch, após confirmar o commit:

```powershell
git status --short
git rev-parse HEAD
Expand-Archive -LiteralPath 'GQR-fase5-conclusao.zip' -DestinationPath . -Force
.\services\api-gateway\scripts\Validate-Fase5.ps1 -Format -Benchmarks
```

Rever as alterações de `gofmt` e repetir sem `-Format`. O script gera `coverage.out`, `coverage.txt` e `coverage.html` na pasta do Gateway apenas se a execução atingir essa etapa. Para integração real, utilizar um projecto autorizado e uma identidade de teste, mantendo as credenciais fora da árvore de trabalho:

```powershell
.\services\api-gateway\scripts\Validate-Fase5.ps1 -Firebase
```

O teste remoto existente necessita de `GQR_TEST_UID`; o teste novo cria recursos temporários com identificador aleatório e remove apenas esses recursos. Não executar em produção antes de rever o adaptador e a limpeza. Não guardar tokens ou respostas de criação de chaves nos relatórios.

Para validação OpenAPI, executar `npx --no-install @redocly/cli lint` se o CLI estiver previamente instalado. Para arranque local consultar README. Utilizar dados fictícios; gerar PNG e SVG, consultar templates, testar preview, personalizações, logótipo e moldura, inspeccionar as imagens e descodificar por telemóvel. Com Firebase, confirmar criação de projecto/aplicação/chave, geração autenticada, consulta de utilização e rejeição 401 após revogação. O cabeçalho `X-API-Key` recebe a chave; nunca usar a chave como Bearer administrativo. Para Android, `X-Android-Package` e `X-Android-Certificate` são declarações não atestadas. Para backend, as restrições utilizam IP de ligação directo. Não confiar em proxies sem configuração explícita.

## Alterações incluídas

- Modelo Firestore v2 por recurso e índice de hashes; quota diária numa transacção com validação da chave e aplicação.
- Restrições e endpoint de utilização, catálogo de templates e integração de autorização pública.
- Token bucket por IP e por aplicação, rejeição de credenciais administrativas nos endpoints públicos e de chaves API na autenticação administrativa.
- Testes de política e integração opt-in de cinco reservas concorrentes; script de validação e documentação.

## Estado e riscos

Não compilado nesta execução: não está instalado o toolchain Go; o executável `go` disponível não é o compilador. Python é 3.12.14; pytest e Ruff não estão instalados. Não foram feitas validações Firebase reais nem benchmarks. Não existe cobertura medida nesta revisão. A baseline Windows comunicada pelo proprietário é histórica (1.026 testes Python e oito pacotes Go aprovados, vet e build aprovados); não representa aprovação das alterações.

Continuam pendentes: validação de compilação, gofmt, suite completa e race; testes de gateway/motor reais; regressões de segurança; validação do SDK e limites Spark; migração v1/v2; refinamento das consultas administrativas e medição de custos; distinção completa entre indisponibilidade Firebase Auth e credenciais inválidas; contadores de conclusão/falha; validação estrita de todos os esquemas; melhoria da cobertura 90%; benchmarks completos; scripts end-to-end; revisão final dos contratos, documentação e CI. Não publicar as regras Firestore ou efectuar push enquanto houver critérios por cumprir.

## Organização dos commits (proposta, ainda não verificada)

O núcleo é interdependente. Validar uma alteração atómica de código antes de separar documentação. Não criar commits automaticamente.

```powershell
git add services/api-gateway/internal/admin/admin.go services/api-gateway/internal/admin/admin_test.go services/api-gateway/internal/admin/policy.go services/api-gateway/internal/admin/policy_test.go services/api-gateway/internal/auth/auth.go services/api-gateway/internal/firebase/store.go services/api-gateway/internal/firebase/reservation_test.go services/api-gateway/internal/server/router.go services/api-gateway/internal/server/extra_test.go services/api-gateway/internal/server/authorization_test.go services/api-gateway/cmd/gateway/main.go packages/api-contracts/openapi-publica.yaml
git diff --cached --check
# Só depois de todos os testes aplicáveis:
git commit -m 'feat: integrar autorização pública e quotas por recurso'
git add services/api-gateway/scripts/Validate-Fase5.ps1 README.md docs/modelo-de-dados.md docs/concorrencia.md LEIA-ME-fase5.md
git diff --cached --check
git commit -m 'docs: documentar validação e revisão da fase 5'
```

Os relatórios e manifesto são materiais de entrega, não precisam de entrar no histórico. Não houve remoções de ficheiros. Após conclusão de todos os critérios, confirmar branch e remoto e executar manualmente `git push origin feat/api-gateway`. Não executar por enquanto.
