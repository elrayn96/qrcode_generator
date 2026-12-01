# Rastreabilidade

Estado em 30/11/2026: implementação e validação funcional aprovadas; cobertura global 90,2%, CI e E2E autenticado verdes, confirmação visual pelo proprietário. Ver [relatório técnico](RELATORIO-TECNICO.md).

| Requisito | Resultado validado |
|---|---|
| 6.1 | Firebase SDK, identidade válida e inválida, separação de credenciais; revogação/desactivação de ID Tokens delegadas ao SDK |
| 6.2–6.3 | Persistência por recurso, consultas limitadas, 14 operações, isolamento e limpeza Firestore real |
| 6.4–6.5 | Chaves, permissões, restrições, revogação e autorização pública aprovadas; identificadores Android declarados |
| 6.6 | Cinco reservas concorrentes disputando uma unidade; quota e outcomes aprovados |
| 6.7 | Admissão limitada, token bucket, cancelamento e race detector aprovados |
| 6.8 | Motor privado, PNG/SVG, preview, logótipos, molduras, E2E e confirmação visual aprovados |
| 6.9 | Dois templates válidos; catálogo e permissão testados |
| 6.10 | TS01–TS10 aprovados no âmbito do servidor, com limitações descritas |
| 7–8 | Testes, vet/build, CI, cobertura 90,2% e benchmarks executados |
| 9–10 | Scripts Windows, identidade, E2E e documentação actualizados |
| 12–16 | Commits publicados na branch; não efectuado merge ou deployment |

Limitações: cobertura por pacote não é uniforme; migração legada se aplicável e validação de interface futura não foram executadas. Atestação Android e descodificação automatizada independente não implementadas.
