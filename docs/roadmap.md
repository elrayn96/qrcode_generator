# Roadmap

## Marcos gerais

| Marco | Actividades | Dependências | Estado |
|---|---|---|---|
| 1 | Documentação inicial | Decisões confirmadas | Concluído |
| 2A | Bootstrap monorepo e ambientes | 1 | Concluído |
| 2B | Contratos OpenAPI público e interno | 1; paralelo a 2A | Concluído |
| 3A | Motor Python e validação QR | 2A/2B | Implementado (fase 4; baseline histórica aprovada) |
| 3B | Gateway Go | 2A/2B | Implementado; testes Go normais aprovados |
| 3C | Firebase e modelo de acesso | 2A/2B | Implementado; autenticação e Firestore reais aprovados |
| 3D | Tokens de design e protótipos | 1; paralelo | Conceito documentado; implementação pendente |
| 4 | Integração, concorrência e quotas | 3A/3B/3C | Implementado; integração autenticada aprovada |
| 5A | Website | 2B/3D; mocks até 4 | Pendente |
| 5B | Portal | 2B/3C/3D | Pendente |
| 5C | Android | 2B/3D; mocks até 4 | Primeira versão funcional implementada; CI e regressão final pendentes |
| 6 | Testes integrados, carga e release | 4/5A/5B/5C | Pendente |

## Progresso detalhado do motor (marco 3A)

- [x] Ambiente, configuração, saúde, prontidão e erros estruturados.
- [x] Schemas, matriz e identificação dos padrões funcionais.
- [x] Geometria, escala, margens e renderização PNG/SVG.
- [x] Cores, formas, olhos, gradientes e fundos.
- [x] Camada de serviços, testes de renderização e segurança.
- [x] Composição raster optimizada, composição regional e simetria radial.
- [x] Avaliação experimental, cobertura e documentação da fase 4.8.7.

| Fase | Actividade | Estado |
|---|---|---|
| 4.9 | Logótipos personalizados | Implementado |
| 4.10 | Molduras e legendas | Implementado |
| 4.11 | Endpoint interno | Implementado |
| 4.12 | Validação integral | Baseline Windows: 1.026 testes aprovados; CI Python posterior aprovado |
| 5 | API Gateway | Implementado e funcionalmente validado em 30/11/2026; cobertura 90,2% e confirmação visual |
| 6 | Website | Implementação inicial em `apps/web`; validação real e critérios UX pendentes |

## Referência de validação

26/11/2026: 903/903 testes, 97,45% de cobertura global, 32/32 ficheiros binariamente idênticos, 10/10 leituras manuais e redução de 79,11% no PNG completo a 2048 px.

## Dívida técnica

- Descodificação automatizada e análise de contraste.
- Harmonização das restrições dos gradientes com os contratos OpenAPI.
- Investigação das duas metas temporais não atingidas e regressões residuais.
- Revisão das lacunas de cobertura e do aviso de depreciação do Starlette.
- Benchmarks reproduzíveis, memória e concorrência.
- Regressão de segurança de logótipos e integração HTTP; não são funcionalidades por implementar.

Próximo marco Android: validação CI, regressão física e aprovação da v1.0 antes de PR. Ver [estado Android](../apps/android/README.md). Preservar os contratos, a segurança e os resultados da fase 5; Web e Portal mantêm os próprios marcos.

## Directrizes

CI acompanha cada etapa, não apenas o fim. Docker e gRPC são experiências posteriores. Alojamento não obrigatório; demonstração local e artefactos de portefólio no final. Não fixar prazos sem disponibilidade do autor.
