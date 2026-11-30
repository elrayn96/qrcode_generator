# Relatório técnico — checkpoint fase 5

**Estado: fase não concluída; código alterado mas não compilado.** Base `56784f6f6d1cdc82b284d61c9e47e95292b357a3`. Branch pretendida `feat/api-gateway`.

## Resultados reais

| Verificação | Resultado |
|---|---|
| Integridade da base | ZIP identificado pelo comentário do commit |
| YAML | 6 ficheiros analisados |
| Referências de esquemas | 206 referências locais resolvidas |
| Templates | 2 validados com JSON Schema Draft 2020-12 |
| Diff whitespace | Sem diagnósticos |
| Compilação, testes Go, race, vet, cobertura | Não executados: toolchain indisponível |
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

## Próximo ponto de retoma

1. Validar com Go 1.27.4 e gofmt, com as versões originais de dependências; corrigir incompatibilidades e correr suites.
2. Rever transacções Firestore e custos de leitura administrativa, validação da migração e limites Spark.
3. Completar testes faltantes, classificação de indisponibilidade, métricas e scripts E2E; medir cobertura, concorrência e desempenho.
4. Actualizar documentação completa e commits coerentes, verificar manifesto e gerar o pacote de conclusão apenas após Definition of Done.

Consultar `LEIA-ME-fase5.md`, os quatro registos de checkpoint e o manifesto para os caminhos e instruções de retoma. Nenhum ficheiro da base foi eliminado.
