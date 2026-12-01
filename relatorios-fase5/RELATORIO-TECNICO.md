# Relatório técnico — fase 5

**Estado: implementação e validação funcional concluídas; aceite visualmente pelo proprietário em 30/11/2026.** Base `56784f6f6d1cdc82b284d61c9e47e95292b357a3`; branch `feat/api-gateway`. Não constitui deployment de produção nem certificação externa.

## Resultados reais

| Verificação | Resultado |
|---|---|
| CI Go | Aprovado: módulos, gofmt, vet, testes, race, cobertura e build |
| CI Python, documentação, contratos | Aprovados |
| Cobertura Go com Firebase real | 90,2% (objectivo global atingido) |
| Firestore | CRUD, isolamento, quota concorrente, revogação e outcomes aprovados |
| Firebase Authentication | Consulta da identidade, ID token válido e rejeição de token inválido aprovadas |
| E2E local autenticado | PNG, SVG, preview, logótipo, moldura, geração por chave, quota, revogação e limpeza aprovados |
| Validação visual | Proprietário confirmou QR correctos |
| Benchmarks | Cinco cenários Gateway–Motor e cinco benchmarks isolados aprovados; ver relatório de validação |

## Segurança e concorrência

| Critério | Evidência | Resultado |
|---|---|---|
| TS01 | TestAdmin, TestScopedResourcesIntegration | Aprovado |
| TS02 | TestAdmin, Authenticate | Aprovado |
| TS03 | TestAdministrativeErrors, TestOutputAndStyleContract | Aprovado |
| TS04 | TestReservationIntegration | Aprovado: cinco pedidos disputam uma unidade |
| TS05 | TestProjectNameRemainsJSONText | Aprovado na API; interface ainda não implementada |
| TS06 | Testes de segurança e logótipo do motor, CI Python | Aprovado |
| TS07 | TestRenderLogsExcludeContentAndCredentials | Aprovado |
| TS08 | TestReservationIntegration e E2E autenticado | Aprovado |
| TS09 | TestQueueRejectsBeforeReserve | Aprovado |
| TS10 | TestPublicAuthorization | Aprovado |

## Implementação e decisões

Persistência por recurso, índice de hash, consultas selectivas, isolamento por proprietário, autorização em estado persistente, reserva e token bucket atómicos, resultados de quota, metadados, JSON estrito, catálogo de templates e correlação de ID Go–Python. Logótipos PNG/JPEG são enviados inline em `style.logo` nos endpoints de geração e preview; não existe endpoint de armazenamento permanente de imagens. A cobertura global atinge a meta; Firebase (79,2%) e comando Gateway (61,7%) têm caminhos de erro ainda não cobertos. SDK verifica tokens revogados/desactivados; a execução real confirmou token válido e inválido, sem revogar sessões da conta do proprietário. Atestação Android não implementada. Migração de dados legados, caso existam, exige procedimento autorizado e validação isolada; não foi executada. Não efectuados deployment, alterações remotas de regras ou testes intensivos Spark.

Os resultados históricos de baseline não foram misturados com os resultados actuais. Consultar `FASE5-VALIDACAO.md` para detalhes e benchmarks, `LEIA-ME-fase5.md` para comandos e próximos passos. A entrega consolidada foi efectuada na branch por autorização do proprietário, com histórico verificável. Não efectuar merge automaticamente.
