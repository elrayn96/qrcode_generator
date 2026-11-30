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
