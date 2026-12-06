# API REST v1

O [portal independente para programadores](../../apps/developers/README.md) apresenta a introdução, guia rápido, referência e exemplos de integração. Os contratos OpenAPI permanecem a fonte normativa; não foi definido domínio de produção.

Contratos OpenAPI v1 e Gateway implementado, em validação final. JSON para pedidos, PNG/SVG binário para respostas. Erros `application/problem+json` com `type`, `title`, `status`, `code` e `requestId`; localização no cliente é futura. Cabeçalho `X-API-Key` para aplicações, `Authorization: Bearer` para administração. Nunca usar chaves API como credencial administrativa.

| Método | Caminho | Acesso |
|---|---|---|
| GET | /v1/templates | Aplicação ou anónimo limitado |
| POST | /v1/qr/generate | Aplicação ou anónimo limitado |
| POST | /v1/qr/preview | Igual a geração, resolução limitada |
| GET/POST | /v1/projects | Programador |
| GET/PATCH/DELETE | /v1/projects/{id} | Proprietário |
| GET/POST | /v1/projects/{id}/applications | Proprietário |
| GET/PATCH/DELETE | /v1/applications/{id} | Proprietário |
| GET/POST | /v1/applications/{id}/keys | Proprietário |
| DELETE | /v1/keys/{id} | Proprietário |
| GET | /v1/applications/{id}/usage | Proprietário |

Interno Go–Python: `POST /internal/v1/render`, recebe conteúdo canónico e estilo; `GET /healthz` e `GET /readyz`. Sem acesso externo. 400 entrada inválida, 401 credencial ausente/inválida quando exigida, 403 sem permissão, 404 recurso não encontrado ou alheio, 409 conflito, 413 corpo excessivo, 415 formato de pedido, 422 validação, 429 limite, 503 saturação/dependência, 504 timeout. IDs de pedido são propagados do Gateway para o motor. Consultar os contratos em `packages/api-contracts`.
