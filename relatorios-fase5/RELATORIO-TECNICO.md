# Relatório técnico — revisão consolidada fase 5

**Estado: fase em validação, ainda não concluída.** Base `56784f6f6d1cdc82b284d61c9e47e95292b357a3`. Branch `feat/api-gateway`. Testes Go normais aprovados na evidência Windows comunicada em 30/11/2026; race bloqueado pela configuração CGO.

## Resultados reais

| Verificação | Resultado |
|---|---|
| Integridade da base | ZIP identificado pelo comentário do commit |
| YAML | 6 ficheiros analisados |
| Referências de esquemas | 218 referências locais resolvidas |
| Templates | 2 validados com JSON Schema Draft 2020-12 |
| Identificação de pedidos | 4 casos de smoke test aprovados em Python 3.12 |
| Diff whitespace | Sem diagnósticos |
| Testes Go normais | Aprovados na saída Windows do proprietário; não executados no ambiente de revisão |
| Race | Não executado: CGO desactivado no Windows |
| Build, vet, cobertura | Ainda sem evidência actual |
| Python, Ruff e pytest | Não executados: Python 3.12.14 e ferramentas ausentes |
| Firebase e E2E | Não executados |
| Benchmarks | Não executados; não existem medições novas |

Baseline histórica comunicada: 1.026 testes Python, oito pacotes Go, vet e build aprovados antes das alterações. O ficheiro PowerShell não estava no conjunto de anexos materializados desta execução. Nenhuma percentagem de cobertura histórica foi convertida em resultado actual.

## Segurança e concorrência

| Critério | Evidência disponível | Estado |
|---|---|---|
| TS01 | TestAdmin, isolamento | Não executado |
| TS02 | Authenticate rejeita prefixos API | Não executado |
| TS03 | Canonicalização/admin e campos desconhecidos | Não executado |
| TS04 | TestReservationIntegration, cinco pedidos | Não executado |
| TS05 | Respostas JSON; sem UI nesta fase | Revisão pendente |
| TS06 | Testes do motor existentes | Não executado |
| TS07 | Logs do router apenas ID e duração | Teste de captura pendente |
| TS08 | TestPolicy e TestReservationIntegration | Não executado |
| TS09 | TestQueueRejectsBeforeReserve | Não executado |
| TS10 | TestPublicAuthorization | Não executado |

Decisões: recurso por documento, índice de hash, reserva com verificação do estado actual no Firestore, quotas UTC e token buckets. Não houve teste de carga remoto, leitura de credenciais, deployment, mudança de regras ou commits. Não assumir região Firebase exacta sem consulta autorizada.

## Alterações da retoma

O checkpoint 077423d foi publicado na branch de trabalho. Esta revisão acrescenta consultas selectivas, classificação de indisponibilidade Auth, metadados, quotas configuráveis, contabilização de resultados, validação JSON estrita e correlação de ID com o motor. Os scripts Windows cobrem validação de qualidade, contratos e integração local; Firebase opt-in cria e limpa recursos de teste. Novos testes de política, seleção de recursos, autorização, identidade e motor e benchmarks estão preparados mas não executados. O manifesto identifica os ficheiros alterados relativamente à base; não inclui caches nem dependências.

## Próximo ponto de retoma

1. Validar com Go 1.27.4 e gofmt, com as versões originais de dependências; corrigir incompatibilidades e correr suites.
2. Validar transacções Firestore, custos de leitura administrativa, migração e limites Spark.
3. Executar testes, métricas e scripts E2E; medir cobertura, concorrência e desempenho. Corrigir falhas e completar lacunas observadas.
4. Actualizar documentação completa e commits coerentes, verificar manifesto e gerar o pacote de conclusão apenas após Definition of Done.

Consultar `LEIA-ME-fase5.md`, os quatro registos de checkpoint e o manifesto para os caminhos e instruções de retoma. Nenhum ficheiro da base foi eliminado.
