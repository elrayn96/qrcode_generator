# Testes — implementação e validação

| Área | Verificação | Ferramenta |
|---|---|---|
| Python | matriz, exportação, estilo, validação limites | pytest |
| Go | handlers, autorização, cache, quota, filas | testing, httptest, race detector |
| Contratos | lint OpenAPI e integração HTTP | Redocly, testes Go/Python |
| QR | descodificar PNG e rasterização SVG, comparar conteúdo | descodificador independente a seleccionar |
| Web (planeado) | editor, teclado, temas, histórico, erros | browser; automação a seleccionar |
| Android (planeado) | navegação, estado, tema, acessibilidade | JUnit, Compose UI Testing, lint |
| Segurança | acesso cruzado, chave revogada, inputs maliciosos | testes negativos |
| Carga | saturação, latência, memória, cancelamento | cliente Go de teste |

Utilizar conteúdos fictícios, interfaces simuladas em testes unitários e Firebase real apenas opt-in. Testes de QR incluem URLs directos, Unicode, Wi-Fi, estilos extremos e fundos invertidos. Em 30/11/2026 os testes Go normais passaram na execução Windows comunicada; race interrompeu por CGO desactivado. Cobertura, vet/build, Python, contratos e E2E da revisão ainda precisam de resultados. Consultar [guia fase 5](../LEIA-ME-fase5.md). A validação de interfaces e a descodificação automatizada independente não estão concluídas.
