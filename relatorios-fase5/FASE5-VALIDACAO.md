# Validação
- Baseline Windows indicada pelo proprietário, não reproduzida nesta execução.
- `go` encontrado no ambiente não reconhece `version`; Python 3.12.14.
- `gofmt`, `pwsh`, pytest e Ruff indisponíveis; não executados testes Go/Python, vet, build, cobertura ou benchmarks.
- `git diff --no-index --check` sem diagnósticos; repetido após actualizações.
- Python/PyYAML: seis YAML analisados, 206 referências locais resolvidas. Dois templates validados com JSON Schema Draft 2020-12. Não equivale a lint OpenAPI completo.
- Sem credenciais reais, nem acesso remoto a Firebase.

## Retoma

- 6 YAML, 218 referências locais resolvidas e 2 templates válidos (PyYAML/jsonschema).
- 4 casos de identificação de pedidos testados directamente em Python 3.12 com Starlette instalado: ID válido, ausente, inválido e repetido. Não é a suite oficial.
- Python 3.12 não suporta a sintaxe múltipla de excepções da baseline Python 3.15; Segno e pytest ausentes. Versões do projecto preservadas.
- Sem execução Go, gofmt, vet, build, race, cobertura, benchmarks, E2E ou Firebase. Não criar ficheiros de cobertura fictícios.

## Evidência posterior do proprietário — 30/11/2026

- Saída Windows mostra os testes Go normais aprovados. A formatação foi iniciada pelo script com `-Format`.
- Race detector não executado: CGO desactivado. Verificar compilador C compatível e habilitar CGO ou executar no CI.
- A execução interrompeu nessa etapa; vet, build, cobertura, benchmarks e Python requerem evidência separada. Não confundir com falha de teste nem com aprovação da suite completa.

## Segunda execução Windows — 30/11/2026

- `go vet ./...` e `go build ./...` não emitiram erros na saída comunicada. Os nove pacotes Go com testes passaram novamente.
- Perfil bruto de cobertura (mode: set): 734/1104 statements, 66,49% global; Firebase 1,0% e cmd/gateway 0%. A meta global de 90% não foi atingida.
- A geração dos relatórios textual/HTML falhou por argumentos PowerShell não agrupados; usar `go tool cover '-func=coverage.out'` e `go tool cover '-html=coverage.out' -o coverage.html` com um perfil existente.
- Race continua não executado por falta de GCC. A opção explícita `-DeferRace` permite executar as restantes etapas sem declarar race aprovado.
- E2E voltou a falhar no caso de preview personalizado (422). O cenário foi alinhado com o fixture do motor já existente (conteúdo, logótipo 80 × 40, escala 0,1, padding 1). A correcção necessita de nova execução; não houve alteração às protecções do motor.

## Terceira execução Windows — 30/11/2026

- Nove pacotes Go com testes aprovados; cobertura por pacote mantida. Race explicitamente adiado.
- A cobertura textual/HTML voltou a falhar no PowerShell; os argumentos de ficheiro passam agora separados dos flags. Repetir o script para confirmar.
- TestLocalMotor aprovado em 6,854 s. Os cinco cenários de benchmark Gateway–Motor passaram (23,005 s no total). Windows/amd64, Intel Core i5-4300M, Go 1.27.4; três repetições de cinco operações por cenário. Valores medianos dos resultados por repetição, sem carga concorrente nem Firestore real:

| Cenário | ms/op | B/op | allocs/op |
|---|---:|---:|---:|
| PNG 256 simples | 44,413 | 33748 | 234 |
| PNG 2048 personalizado | 629,184 | 180136 | 304 |
| SVG 512 simples | 32,679 | 40257 | 236 |
| SVG 2048 personalizado | 99,027 | 126406 | 302 |
| Preview PNG 512 personalizado | 93,196 | 58604 | 304 |

- Script E2E validou PNG, SVG e preview; interrompeu na geração do logótipo sintético por perda de aspas no argumento Python. O script foi corrigido para passar código por stdin. A criação isolada do PNG 80 × 40 foi verificada; o script completo aguarda nova execução Windows. Não atribuir o erro de aspas ao motor QR.
- Firebase real, race, cobertura global de 90%, Ruff/Pytest, vet/build da revisão e validação integral da fase permanecem pendentes.

## Quarta execução Windows — 30/11/2026

- Testes Go e geração dos relatórios de cobertura passaram; execução prosseguiu para benchmarks e Ruff. Cobertura anterior 66,49% mantém-se nessa execução.
- Benchmarks isolados (mediana de cinco repetições, Windows/amd64, i5-4300M, Go 1.27.4):

| Operação | ns/op | B/op | allocs/op |
|---|---:|---:|---:|
| Verificação de política | 7138 | 192 | 3 |
| Reserva simulada | 1782 | 0 | 0 |
| Autenticação simulada | 4144 | 48 | 2 |
| Canonicalização | 131477 | 4272 | 94 |
| HTTP Gateway/health | 39720 | 6532 | 25 |

- Ruff detectou uma linha de 102 caracteres no teste de correlação. Corrigido; `-Format` passou também a formatar Python antes de verificar. E2E de geração do logótipo ainda não confirmado nesta execução.
- Foram acrescentados testes de arranque, validação de contratos, restrições, autorização, erros administrativos, contabilização e CRUD/quotas em Firestore real. Executar `Test-Firebase.ps1 -Format` na raiz para unitários e integração opt-in, com relatórios `coverage-firebase.out`, `coverage-firebase.txt`, `coverage-firebase.html`. Utiliza projecto e credenciais configurados localmente; testes de armazenamento criam apenas recursos de teste aleatórios e limpam-nos. `GQR_TEST_UID` e `GQR_TEST_ID_TOKEN` são opcionais para armazenamento, necessários para a respectiva validação de identidade; sem eles, essa validação permanece pendente. Não foram executados os novos testes no ambiente de revisão.

## Quinta execução Windows — 30/11/2026

- Cobertura global incluindo Firebase: 88,4% (meta 90%; faltam 1,6 pontos percentuais). Admin 89,8%, auth 92,9%, cache 90,6%, config 98,5%, Firebase 79,2%, handlers 98,4%, qrengine 89,7%, server 89,4%, validation 97,2%, cmd/gateway 61,7%.
- TestScopedResourcesIntegration, TestReservationIntegration e TestInvalidIDTokenIntegration passaram; a pesquisa do utilizador e a verificação de ID token válido foram ignoradas porque GQR_TEST_UID e GQR_TEST_ID_TOKEN não estavam definidos. Não confundir persistência real aprovada com autenticação completa.
- GitHub Actions: Contratos aprovado (run 7); Documentação run 23 e Python run 36 aprovados após corrigir MD034 e formatação do exemplo. Go run 36 passou consistência de módulo depois de actualizar 24 checksums de go.sum com o diff exacto do CI; parou em gofmt de três ficheiros novos já formatados localmente pelo proprietário. Publicar essa formatação, executar nova CI e confirmar race. Não foram afrouxados os checks do pipeline.
- Foram acrescentadas verificações de limites por proprietário, tabela de rate limiting, cancelamento da admissão e recuperação de entradas expiradas da cache. A cobertura destes casos ainda não foi medida.

## Sexta execução Windows e CI — 30/11/2026

- Cobertura global incluindo Firestore: **90,2%**, objectivo global atingido. Admin 92,0%, auth 92,9%, cache 96,9%, config 98,5%, Firebase 79,2%, handlers 98,4%, qrengine 89,7%, server 95,3%, validation 97,2%, cmd/gateway 61,7%.
- TestReservationIntegration (5,72 s), TestScopedResourcesIntegration (13,60 s) e TestInvalidIDTokenIntegration passaram. Os dois testes com identidade válida foram ignorados porque as variáveis não estavam disponíveis no processo naquela execução.
- CI Go #40 (e779990) passou todos os checks, incluindo gofmt, go mod tidy, vet, testes, race, build e cobertura. CI Python #36, documentação #24 e contratos #7 aprovados. Cobertura CI sem Firebase: 75,9%; não confundir com cobertura integrada de 90,2%.
- O script Test-FirebaseIdentity.ps1 reutiliza a configuração administrativa e um ID Token disponível ou obtém um novo por login Email/Password da conta de teste. A autenticação válida e o E2E autenticado estão pendentes de execução local; não serão solicitadas credenciais na conversa.

## Sétima execução Windows e aceitação visual — 30/11/2026

- TestIntegration e TestIDTokenIntegration aprovados (3,340 s no pacote Firebase); identidade válida confirmada pelo SDK.
- TestLocalMotor aprovado; script E2E confirmou PNG, SVG, preview, logótipo, moldura e geração autenticada; criação, utilização, revogação e limpeza sem erro reportado.
- TestProjectNameRemainsJSONText e TestRenderLogsExcludeContentAndCredentials aprovados. Cobertura global integrada novamente 90,2%; Firestore real aprovado.
- A segunda execução ignorou os testes de identidade por restauração intencional das variáveis temporárias; não invalida a primeira execução autenticada.
- O proprietário confirmou visualmente os códigos QR gerados. Não há relatório de descodificação automatizada independente.
- CI Go #44 no commit b46796a aprovado em todas as etapas; Python #36, documentação #28 e contratos #7 anteriormente aprovados.
