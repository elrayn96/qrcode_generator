# Gestão de configuração

Monorepo elrayn96/qrcode_generator. main estável, branches temporárias por funcionalidade, PR e validação antes de integrar. Nomes e mensagens em português, sem acentos em branches; prefixos Conventional Commits mantidos por convenção técnica. Commits atómicos, sem misturar refactor e funcionalidade. Exemplos: docs/documentacao-inicial; chore/estrutura-monorepo; feat/contratos-api; feat/motor-geracao-qr; feat/gateway-api. Mensagem: docs: definir requisitos e critérios de aceitação.

Versionar contratos, configurações de exemplo e dependências fixadas. Não versionar .env, credenciais Firebase, caches ou binários locais. SemVer para releases, API /v1. Alterações arquitecturais por ADR; evitar reescrever histórico partilhado. Rever conflitos entre branches paralelas; contratos partilhados têm responsável explícito. README actualizado após cada marco.

## Quotas da fase 5

`DAILY_QUOTA=100` limita reservas por aplicação em UTC; intervalo aceite de 1 a 10.000. Todos os gateways ligados ao mesmo projecto devem utilizar o mesmo valor. Não elevar o limite sem medir leituras/escritas do plano Spark. Os testes locais não necessitam de credenciais. Firebase real e ID token de teste são opt-in; nunca colocar segredos nos argumentos de processos, logs ou ficheiros versionados.
