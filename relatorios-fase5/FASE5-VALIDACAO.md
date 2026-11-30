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
