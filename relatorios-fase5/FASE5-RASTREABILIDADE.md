# Rastreabilidade

Estado actualizado em 30/11/2026: testes Go normais aprovados no Windows, race bloqueado por CGO. As validações específicas e critérios de aceitação pendentes não foram confirmados apenas por essa execução.

| Requisito | Estado inicial | Resultado |
|---|---|---|
| 6.1 | SDK com VerifyIDTokenAndCheckRevoked | Separação reforçada e classificação de indisponibilidade; integração pendente |
| 6.2 | Documento único por proprietário | Subcolecções e índice transaccionais, consultas selectivas; integração/migração pendentes |
| 6.3 | 13 operações iniciais | Uso adicionado; testar as 14 operações e validação estrita |
| 6.4–6.5 | Hash existente, sem autorização pública | Política e router integrados; regressão Firebase pendente |
| 6.6 | Sem quota | Reserva Firestore, limite configurável e outcomes; concorrência opt-in não executada |
| 6.7 | Sem token bucket | Bucket por IP e persistente por aplicação; cache e ciclo de vida a rever |
| 6.8 | Motor privado existente | Correlação de ID Go–Python; regressão não executada |
| 6.9 | Lista vazia | Dois templates estáticos; validação contrato parcial |
| 6.10 | TS documentados | TS01–10 ainda não validados nesta execução |
| 7–8 | Baseline histórica | Testes Go normais aprovados; race, cobertura e benchmarks pendentes |
| 9–10 | Scripts e docs iniciais | Scripts de validação e E2E, documentação actualizada; execução e revisão final pendentes |
