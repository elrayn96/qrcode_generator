# Validação
- Baseline Windows indicada pelo proprietário, não reproduzida nesta execução.
- `go` encontrado no ambiente não reconhece `version`; Python 3.12.14.
- `gofmt`, `pwsh`, pytest e Ruff indisponíveis; não executados testes Go/Python, vet, build, cobertura ou benchmarks.
- `git diff --no-index --check` sem diagnósticos; repetido após actualizações.
- Python/PyYAML: seis YAML analisados, 206 referências locais resolvidas. Dois templates validados com JSON Schema Draft 2020-12. Não equivale a lint OpenAPI completo.
- Sem credenciais reais, nem acesso remoto a Firebase.
