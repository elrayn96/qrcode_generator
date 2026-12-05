# Testes — implementação e validação

| Área | Verificação | Ferramenta |
|---|---|---|
| Python | matriz, exportação, estilo, validação limites | pytest |
| Go | handlers, autorização, cache, quota, filas | testing, httptest, race detector |
| Contratos | lint OpenAPI e integração HTTP | Redocly, testes Go/Python |
| QR | descodificar PNG e rasterização SVG, comparar conteúdo | ZXing nos testes Android PNG; validação integral pendente |
| Web (planeado) | editor, teclado, temas, histórico, erros | browser; automação a seleccionar |
| Android | payloads, validação, cancelamento, rede simulada, navegação, preferências, MediaStore, descodificação Gateway real opt-in | JUnit, MockWebServer, Compose UI Testing, lint, ZXing |
| Segurança | acesso cruzado, chave revogada, inputs maliciosos | testes negativos |
| Carga | saturação, latência, memória, cancelamento | cliente Go de teste |

Utilizar conteúdos fictícios, interfaces simuladas em testes unitários e Firebase real apenas opt-in. Testes de QR incluem URLs directos, Unicode, Wi-Fi, estilos extremos e fundos invertidos. Em 30/11/2026 os testes Go normais passaram na execução Windows comunicada; race interrompeu por CGO desactivado. Cobertura, vet/build, Python, contratos e E2E da revisão ainda precisam de resultados. Consultar [guia fase 5](../LEIA-ME-fase5.md). A validação de interfaces e a descodificação automatizada independente não estão concluídas.

## Android

Build Debug, testes JVM e Lint não necessitam de dispositivo ou Gateway
real. Compilar o APK de instrumentação não equivale a executar testes.
Executar os instrumentados num AVD ou aparelho ligado, e os testes
reais apenas com o argumento `gqrRealGateway=true` e serviços locais
acessíveis. Ver comandos e evidências no [README Android](../apps/android/README.md).
Resultados V4 anteriores não certificam a V4.1 ou o CI.
