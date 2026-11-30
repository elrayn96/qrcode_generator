# CI/CD - GitHub Actions

Workflows existentes: `validacao-python.yml`, `validacao-go.yml`, `validacao-contratos.yml` e `validacao-documentacao.yml`. São activados por push/PR conforme filtros definidos. Workflows de Web, Android, integração, segurança autónoma e release permanecem planeados; não existe check agregador obrigatório implementado.

Python: dependências fixadas, Ruff e pytest. Go: verificação de módulo, gofmt, vet, testes, race, cobertura e build. Contratos: Redocly lint. Documentação: ficheiros obrigatórios e Markdownlint. Artefactos de testes/cobertura são regeneráveis. Firebase real não é exigido no CI normal. Localmente, `Validate-Fase5.ps1` e `Test-EndToEnd.ps1` executam a validação; race no Windows exige CGO e compilador C compatível. Web, Android e release por tag são trabalhos futuros. Sem deployment automático obrigatório.
