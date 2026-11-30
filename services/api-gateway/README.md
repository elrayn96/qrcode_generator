# GQR — API Gateway

Servidor Go com `net/http`, intermediação REST entre clientes, Firebase e o motor privado Python. Executável localmente; validação funcional da fase 5 aprovada.

## Funcionalidades implementadas

- Geração e preview (128–512 px no preview), canonicalização dos oito tipos de conteúdo e catálogo inicial de templates.
- Administração de projectos, aplicações e chaves, com Firebase ID Token e isolamento de propriedade.
- Chaves `qr_pk_`/`qr_sk_`, hash SHA-256, permissões e restrições, revogação consultada no Firestore.
- Reserva diária transaccional por aplicação, limites de frequência, fila e slots limitados, timeout e cancelamento HTTP.
- Transporte privado para o motor, PNG/SVG, `no-store`, limite de resposta de 32 MiB e IDs de pedido correlacionados.

## Execução local

Go 1.27.4, Git e motor Python 3.15 com dependências instaladas. No terminal do Gateway:

```powershell
go run ./cmd/gateway
```

O endereço predefinido é `127.0.0.1:8080`, motor `http://127.0.0.1:8001`. Sem Firebase configurado, apenas os endpoints anónimos são úteis; pedidos autenticados falham fechados. Para Firebase real, definir `FIREBASE_PROJECT_ID` e `GOOGLE_APPLICATION_CREDENTIALS` com credenciais externas ao repositório. Nunca guardar tokens ou chaves em ficheiros versionados.

| Configuração | Default |
|---|---|
| `WORKER_COUNT` | 2 |
| `QUEUE_CAPACITY` | 8 |
| `REQUEST_TIMEOUT_SECONDS` | 15 |
| `DAILY_QUOTA` | 100 por aplicação/dia UTC |
| `CACHE_TTL_SECONDS` | 60; biblioteca independente, não aplicada a conteúdos ou credenciais |

## API

Consulte [endpoints e contratos](../../docs/api/README.md), [modelo de dados](../../docs/modelo-de-dados.md) e [segurança](../../docs/seguranca.md).

## Qualidade e execução dos testes

Na pasta do Gateway:

```powershell
go test ./... -count=1
go vet ./...
go build ./...
go test ./... -coverprofile=coverage.out
go tool cover -func=coverage.out
go tool cover -html=coverage.out -o=coverage.html
```

O detector de corridas no Windows exige CGO habilitado e um compilador C compatível. Confirmar `go env CGO_ENABLED` e `Get-Command gcc`. Se o compilador estiver disponível, definir `$env:CGO_ENABLED='1'` e executar `go test -race ./... -count=1`. Caso contrário, instalar/configurar o compilador apropriado ou validar no CI Linux; não contabilizar o teste não executado como aprovado.

Na raiz, `scripts/Validate-Fase5.ps1` na pasta deste serviço reúne qualidade, cobertura e benchmarks. `scripts/Test-EndToEnd.ps1` inicia serviços locais, gera imagens e verifica integração; `-Firebase` é opt-in. Ver [guia completo](../../LEIA-ME-fase5.md).

Estado em 30/11/2026: cobertura global integrada de 90,2%, Firestore real aprovado, CI Go com race, vet e build aprovado, benchmarks locais aprovados. Identidade Firebase válida, E2E autenticado e validação visual também aprovados.

Na raiz, executar `./services/api-gateway/scripts/Test-FirebaseIdentity.ps1 -EndToEnd` em PowerShell. Reutiliza ID Token já disponível ou solicita a Web API Key e login da conta de teste localmente, sem guardar segredos. Consultar o [guia completo](../../LEIA-ME-fase5.md).
