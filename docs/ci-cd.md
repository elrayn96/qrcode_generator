# CI/CD - GitHub Actions

Workflows: `validacao-python.yml`, `validacao-go.yml`, `validacao-contratos.yml`, `validacao-documentacao.yml` e nova configuração `validacao-android.yml`. Activados por push/PR conforme filtros definidos. Web, integração, segurança autónoma e release permanecem planeados; não existe check agregador obrigatório implementado.

Python: dependências fixadas, Ruff e pytest. Go: verificação de módulo, gofmt, vet, testes, race, cobertura e build. Contratos: Redocly lint. Documentação: ficheiros obrigatórios e Markdownlint. Artefactos de testes/cobertura são regeneráveis. Firebase real não é exigido no CI normal. Localmente, `Validate-Fase5.ps1` e `Test-EndToEnd.ps1` executam a validação; race no Windows exige CGO e compilador C compatível. Web e release por tag são trabalhos futuros. Sem deployment automático obrigatório.

## Android Debug

- Push em `feat/android` e `main`, PR para estas branches, com filtro
  de alterações Android/workflow; execução manual disponível.
- Ubuntu 24.04, Temurin 25, cache Gradle do setup-java e SDK 36.
- Wrapper 9.3.1 verificado, execução por Bash (não depende do bit executável).
- Build Debug, unitários, Lint e compilação do APK de instrumentação.
- Relatórios publicados mesmo quando falha uma etapa; sem ignorar erros.
- Permissão `contents: read`, nenhum segredo de produção; instrumentação
  física/AVD e Gateway real são validações separadas.

Em 05/12/2026 a execução de documentação no SHA `96b19ad` falhou na
etapa Markdown por 16 violações MD034 em cinco relatórios Android.
Foi corrigida a formatação, sem desactivar a regra. Verificar a nova
execução e o primeiro CI Android após integração autorizada.
Comandos locais e limites: [README Android](../apps/android/README.md).
