# Gen QR - GQR

[![CI - Python](https://github.com/elrayn96/qrcode_generator/actions/workflows/validacao-python.yml/badge.svg?branch=main)](https://github.com/elrayn96/qrcode_generator/actions/workflows/validacao-python.yml)
[![CI - Go](https://github.com/elrayn96/qrcode_generator/actions/workflows/validacao-go.yml/badge.svg?branch=main)](https://github.com/elrayn96/qrcode_generator/actions/workflows/validacao-go.yml)
[![CI - Docs](https://github.com/elrayn96/qrcode_generator/actions/workflows/validacao-documentacao.yml/badge.svg?branch=main)](https://github.com/elrayn96/qrcode_generator/actions/workflows/validacao-documentacao.yml)

> Geração e personalização gratuita de códigos QR estáticos, sem redireccionamentos proprietários.

**Estado:** motor QR, API Gateway e adaptadores Firebase implementados; Android v1.0 funcional em estabilização na branch `feat/android`, com validação final pendente. A fase 5 está implementada e funcionalmente validada. Os pipelines Go (incluindo race), Python, contratos e documentação passaram em 30/11/2026; a cobertura integrada com Firestore atingiu 90,2%. A autenticação com ID Token válido, o E2E autenticado e a validação visual pelo proprietário foram aprovados. A execução de documentação de 05/12/2026 falhou por formatação Markdown nos relatórios Android; nova validação pendente. Consultar [Android v1.0](apps/android/README.md).

## Visão e objectivos

O GQR é um projecto pessoal de engenharia de software concebido para reunir um website, uma aplicação Android, um portal de programadores e uma API REST pública. Pretende proporcionar uma experiência de criação de códigos QR simples, moderna e acessível, ao mesmo tempo que permite aprofundar conhecimentos de arquitectura, concorrência em Go, segurança de APIs, desenvolvimento multiplataforma e integração contínua.

Os códigos incorporam directamente o conteúdo original, sem marcas de água nem expiração imposta pelo GQR. A disponibilidade de um URL depende do destino original. Alterar o conteúdo exige gerar um novo código. O alojamento público não é obrigatório para a conclusão do projecto.

## Funcionalidades previstas (MVP)

- [x] URL, texto, Wi-Fi, contactos vCard, email, SMS, telefone e localização.
- [x] Personalização de módulos, olhos, fundo, cores sólidas, gradientes e logótipos.
- [x] Android: selector visual de cores por arrasto, HEX, RGB e HSV, com pré-visualização.
- [x] Catálogo inicial de modelos, margens e preservação dos padrões funcionais do QR no servidor.
- [x] Exportação PNG e SVG; testes Android de descodificação independente disponíveis, validação integral pendente.
- [x] Android: histórico local opcional de Link/Texto, reutilização e eliminação sem conta.
- [x] Android: temas claro, escuro e automático, independentes das cores do QR.
- [ ] Portal com login Google, registo de aplicações, gestão de credenciais, permissões e utilização.
- [x] API REST versionada local, quotas e limites de frequência implementados; validação final pendente.

QR dinâmico, sincronização do histórico, SDKs, gRPC, atestação completa, Docker, leitura QR pelo utilizador e PDF não fazem parte do MVP inicial.

## Arquitectura

```mermaid
flowchart TD
    W[Website] --> G[Gateway Go]
    A[Android] --> G
    E[Clientes externos] --> G
    D[Portal de programadores] --> G
    D --> F[Firebase Authentication]
    G --> F
    G --> DB[Cloud Firestore]
    G -->|REST interno| P[Motor QR Python privado]
```

O Gateway é a entrada destinada aos consumidores da API. O motor Python recebe pedidos internos e gera as imagens; deve permanecer em loopback/rede privada. No Android, o histórico opcional de texto e links e as preferências permanecem no dispositivo. O Firebase guarda identidade e metadados, nunca os conteúdos dos códigos gerados. O diagrama representa a arquitectura-alvo; o Android já utiliza o Gateway, e as restantes interfaces seguem os respectivos marcos.

| Componente | Tecnologia definida |
|---|---|
| Website e portal | HTML5, CSS3 e JavaScript puro (ES Modules) |
| Android | Kotlin, Jetpack Compose, Material 3 |
| Gateway | Go, net/http, sem framework externo de routing |
| Motor QR | Python, FastAPI, Uvicorn, Segno, Pillow |
| SVG | Biblioteca padrão Python |
| Identidade | Firebase Authentication com Google |
| Persistência | Cloud Firestore; IndexedDB no website; armazenamento privado no Android |
| Comunicação | REST, HTTP/JSON, OpenAPI |
| CI/CD | GitHub Actions |

O Android utiliza ZXing nos testes de descodificação independente; a validação integral de outros clientes e formatos permanece pendente. Docker e alojamento ficam para avaliação posterior.

## API e segurança

A API pública utiliza a versão `/v1` e está implementada para execução local. Os contratos OpenAPI público e interno estão disponíveis; consultar [API](docs/api/README.md). Não existe deployment público.

| Cliente | Modelo de acesso previsto |
|---|---|
| Website e Android oficiais | Sem login obrigatório; identificação pública e limites anónimos |
| Website externo | Chave pública `qr_pk_`, origens autorizadas, permissões e quotas |
| Android externo | Chave pública e identificação declarada; não constitui atestação |
| Backend externo | Chave privada `qr_sk_`, permissões e restrição opcional de IP |
| Portal | Firebase ID Token e autorização por propriedade |

Chaves públicas identificam aplicações, mas não comprovam a origem de pedidos fora do navegador. CORS não substitui autenticação. Chaves privadas destinam-se exclusivamente a backends; são geradas criptograficamente, armazenadas mediante SHA-256 e apresentadas uma única vez na criação. Operações administrativas exigem Firebase ID Token válido.

HTTPS é requisito de deployment futuro fora do ambiente local isolado. O código aplica limites de entradas, imagens e resolução, valida ficheiros enviados, não descarrega URLs fornecidos, verifica revogação e evita registar segredos ou conteúdos QR. Não existe persistência de conteúdos QR ou logótipos no servidor.

## Concorrência e gestão de recursos

Go gere pedidos simultâneos com goroutines, channels, semáforos de execução e admissão limitados, cancelamento por context e encerramento controlado. A fila limitada evita saturação do motor Python. O limite por IP e por aplicação utiliza Token Bucket; as quotas diárias são reservadas no Firestore. A biblioteca de cache limitada existe como componente independente, deliberadamente não utilizada para conteúdos QR ou credenciais. A revisão está sujeita à validação final.

Defaults implementados: 2 workers lógicos, fila de 8 pedidos e timeout de execução de 15 segundos. O TTL de 60 segundos pertence à biblioteca de cache, não à autorização ou renderização. A arquitectura inicial assume uma instância do Gateway; fila cheia retorna 503 e limites de utilização retornam 429.

## Experiência de utilização e internacionalização (planeada)

A identidade visual segue o conceito B: índigo e violeta, componentes arredondados, gradientes moderados e suporte aos temas claro, escuro e automático. A paleta definitiva será formalizada no sistema de design.

A Lei de Jakob orienta a navegação: padrões familiares, barra inferior Android, acção de criação destacada, gestos horizontais entre abas relacionadas e actualização por arrasto quando aplicável. Os gestos têm alternativas visíveis e não devem interferir com a navegação nativa.

A acessibilidade toma WCAG 2.2 AA como referência web: contraste, textos legíveis e escaláveis, alvos de toque adequados, navegação por teclado, suporte a leitores de ecrã e movimento reduzido. As cores do QR são independentes do tema da interface; contraste visual não substitui testes de descodificação.

O Português é o idioma inicial. Textos de interface ficam em catálogos de tradução; identificadores técnicos e códigos de erro permanecem estáveis. Recursos visuais locais evitam dependências desnecessárias de CDNs.

## Estrutura do monorepo

```text
qrcode_generator/
├── apps/
│   ├── web/
│   ├── developer-portal/
│   └── android/
├── services/
│   ├── api-gateway/
│   └── qr-engine/
├── packages/
│   ├── design-tokens/
│   ├── api-contracts/
│   └── web-components/
├── firebase/
├── docs/
├── tests/
│   ├── integration/
│   ├── e2e/
│   └── performance/
├── .github/workflows/
├── .gitignore
├── LICENSE
└── README.md
```

Os serviços Go/Python, contratos e documentação contêm implementação. Os directórios de clientes, design tokens, componentes web e testes partilhados são reservas estruturais, não aplicações prontas.

## Documentação técnica

| Documento | Conteúdo |
|---|---|
| [Índice](docs/README.md) | Organização documental |
| [Requisitos](docs/requisitos.md) | Âmbito e critérios de aceitação |
| [Arquitectura](docs/arquitectura.md) | Componentes e comunicação |
| [Modelo de dados](docs/modelo-de-dados.md) | Firebase e armazenamento local |
| [Segurança](docs/seguranca.md) | Identidade, acesso e privacidade |
| [Concorrência](docs/concorrencia.md) | Filas, cache e quotas |
| [API](docs/api/README.md) | Contratos e endpoints implementados |
| [UI/UX](docs/ui-ux/directrizes.md) | Navegação e acessibilidade |
| [Sistema de design](docs/sistema-de-design/README.md) | Identidade visual |
| [Testes](docs/testes.md) | Estratégia de validação |
| [CI/CD](docs/ci-cd.md) | Pipelines GitHub Actions |
| [Observabilidade](docs/observabilidade.md) | Logs e métricas |
| [Gestão de configuração](docs/gestao-de-configuracao.md) | Branches, commits e versões |
| [Roadmap](docs/roadmap.md) | Marcos e dependências |
| [ADRs](docs/adr/README.md) | Decisões arquitecturais |

## Ambiente de desenvolvimento

Pré-requisitos actuais: Git, Go 1.27.4, Python 3.15, dependências bloqueadas no motor e PowerShell no Windows. O race detector necessita de CGO e de um compilador C compatível. Firebase remoto exige Internet e configuração autorizada; os testes unitários utilizam interfaces simuladas. Para Android: JDK 25, Android SDK 36 e Gradle Wrapper; consultar [instalação, ADB e testes](apps/android/README.md).

Privilegiar ambientes virtuais, cache pip/Go/Gradle, pacotes locais e builds offline após a preparação inicial. Não instalar dependências antecipadamente sem necessidade. Credenciais privadas ficam fora do Git. Os dois serviços já foram executados localmente em Windows.

## Qualidade e integração contínua

GitHub Actions contém workflows de Python (lint e pytest), Go (build, vet, testes, race e cobertura), contratos, documentação e validação Android Debug (nova configuração, execução remota pendente). Pipelines de Web e release permanecem planeados. O teste E2E local é executado pelo script PowerShell. No Android há testes de descodificação independente com ZXing opt-in; resultados integrais e acessibilidade permanecem pendentes.

## Gestão de configuração

A branch `main` representa a linha estável. Criar branches temporárias por actividade a partir de uma base adequada, realizar commits atómicos em português, publicar e integrar mediante revisão e validação. Utilizar prefixos Conventional Commits, com nomes de branches em português, sem espaços ou acentos.

| Branch | Actividade |
|---|---|
| `docs/documentacao-inicial` | Documentação inicial e README |
| `chore/estrutura-monorepo` | Bootstrap e ambientes |
| `feat/contratos-api` | OpenAPI público e interno |
| `feat/motor-geracao-qr` | Motor Python |
| `feat/api-gateway` | Gateway Go |
| `feat/website` | Website público GQR (fase 6) |

Exemplo: `feat: implementar geração de códigos QR estáticos`. Versionamento semântico na série 0.x durante o desenvolvimento inicial.

## Roadmap

- [x] Planeamento arquitectural e inicialização do repositório.
- [x] Documentação inicial e revisão arquitectural.
- [x] Bootstrap do monorepo e contratos OpenAPI.
- [x] Motor Python (fase 4), Gateway Go e adaptadores Firebase (fase 5, implementação).
- [x] Validação funcional, concorrência, cobertura global, benchmarks e integração Firebase da fase 5.
- [x] Android: primeira implementação funcional; validação final e CI pendentes.
- [ ] Website e portal; desenvolvimento com mocks quando aplicável.
- [ ] Testes integrados, carga, demonstração local e release.

## Implementação actual e validação

### Motor QR Python

O motor privado suporta oito tipos de conteúdo, PNG e SVG, personalização de módulos e olhos, cores, gradientes, logótipos e molduras. A validação de logótipos limita o conteúdo descodificado a 512 KiB, dimensões a 2048 × 2048 e rejeita animações. A inclusão de logótipo exige correcção de erros H. A moldura pode aumentar as dimensões finais da imagem.

O endpoint `POST /internal/v1/render` recebe o pedido canónico; `/healthz` e `/readyz` permitem verificar o serviço. O motor escuta localmente em `127.0.0.1:8001`.

### Gateway Go

O Gateway valida e canonicaliza os pedidos públicos, encaminha-os ao motor, devolve PNG/SVG binário, identifica pedidos e utiliza erros problem+json. A pré-visualização está limitada a 512 px. O limite de corpo é 1 MiB e a resposta interna está limitada a 32 MiB. A fila e o número de workers são limitados; o encerramento é controlado.

| Endpoint | Estado |
|---|---|
| GET /healthz | Implementado |
| GET /readyz | Verifica o motor |
| POST /v1/qr/generate | Implementado |
| POST /v1/qr/preview | Implementado |
| GET /v1/templates | Catálogo estático de estilos, com autorização opcional |
| Projectos, aplicações e chaves | Operações administrativas e persistência por recurso; validação pendente |
| Utilização e quotas | Reserva diária Firestore e consulta por aplicação; validação pendente |

### Firebase

SDKs declarados: Firebase Admin v4.23.0, Firestore v1.29.2 e Google API v0.311.0. O teste remoto de consulta passou historicamente no ambiente Windows. O adaptador verifica ID tokens e revogação. A revisão da fase 5 introduz documentos por recurso, índice de hashes de chaves e reserva transaccional de quota. Os testes Go normais passaram na execução Windows comunicada; a integração real Firebase e E2E autenticado da revisão passaram. Consultar [guia da fase 5](LEIA-ME-fase5.md).

O proprietário autentica operações administrativas através de `Authorization: Bearer` com um Firebase ID Token. As aplicações web, Android e backend têm permissões distintas (`generate`, `preview`, `templates`). As chaves públicas `qr_pk_` e privadas `qr_sk_` são geradas no servidor; apenas a criação devolve o segredo completo. As restrições web usam origens exactas; Android usa identificadores declarados, não atestação; backend pode restringir IPs. O endereço utilizado é o da ligação, sem confiar em cabeçalhos de encaminhamento.

A quota inicial é de 100 operações por aplicação por dia UTC, configurável por `DAILY_QUOTA`. Pedidos rejeitados antes da reserva não consomem quota; reservas confirmadas consomem-na mesmo em caso de rejeição do motor, falha ou cancelamento. Os limites por IP e por aplicação utilizam token bucket (60 tokens, reposição de um por segundo). Não existe cache de credenciais nem de imagens; a revogação é consultada no Firestore.

Validação local e cobertura, a partir da raiz:

```powershell
.\services\api-gateway\scripts\Validate-Fase5.ps1 -Format -Benchmarks -Contracts
.\services\api-gateway\scripts\Test-EndToEnd.ps1 -Benchmarks -OpenImages
```

O segundo script inicia serviços locais isolados, confirma respostas PNG/SVG e preview, gera exemplos personalizados e guarda medições. Firebase real exige `-Firebase` e uma identidade de teste autorizada. Consultar [LEIA-ME](LEIA-ME-fase5.md) para requisitos e limites; não interpretar a baseline histórica como resultados desta revisão.

Documentação detalhada: [modelo de dados](docs/modelo-de-dados.md), [concorrência](docs/concorrencia.md), [segurança](docs/seguranca.md) e [contratos](packages/api-contracts/README.md).

### Arranque local (PowerShell)

Motor, num terminal:

```powershell
Set-Location services/qr-engine
.\.venv\Scripts\Activate.ps1
python -m src.main
```

Gateway, noutro terminal a partir da raiz:

```powershell
Set-Location services/api-gateway
go run ./cmd/gateway
```

Para activar Firebase, definir `FIREBASE_PROJECT_ID` e `GOOGLE_APPLICATION_CREDENTIALS` com o ID do projecto e o caminho local da conta de serviço. Nunca colocar o JSON de credenciais no repositório.

```powershell
Invoke-RestMethod http://127.0.0.1:8080/healthz
Invoke-RestMethod http://127.0.0.1:8080/readyz
$body = @{type='text';data=@{text='Gen QR'};output=@{format='png';size=512;margin=4}} | ConvertTo-Json -Depth 10
Invoke-WebRequest http://127.0.0.1:8080/v1/qr/generate -Method Post -ContentType 'application/json' -Body $body -OutFile qr.png
```

### Configuração Gateway

| Variável | Valor inicial |
|---|---|
| API_HOST | 127.0.0.1 |
| API_PORT | 8080 |
| QR_ENGINE_URL | `http://127.0.0.1:8001` |
| APP_ENV | development |
| LOG_LEVEL | INFO |
| WORKER_COUNT | 2 |
| QUEUE_CAPACITY | 8 |
| REQUEST_TIMEOUT_SECONDS | 15 |
| DAILY_QUOTA | 100 operações/dia UTC |
| CACHE_TTL_SECONDS | 60 |

### Resultados actuais de qualidade

- Cobertura global Go com Firestore real: **90,2%** na execução Windows de 30/11/2026.
- CI Go aprovado, incluindo race detector, vet e build; CI Python, documentação e contratos aprovados.
- Firestore real: CRUD, isolamento, quotas concorrentes, revogação e resultados aprovados. ID Token válido e E2E autenticado aprovados; reprodução com `Test-FirebaseIdentity.ps1 -EndToEnd`.
- Medições Gateway–Motor: consultar [relatório de validação](relatorios-fase5/FASE5-VALIDACAO.md).

### Resultados históricos de qualidade

- Motor: 1.026 testes aprovados na implementação da fase 4; validações formais adicionais pendentes.
- Optimização anterior: cobertura global 97,45%, 32 configurações byte-idênticas e redução de 79,11% no benchmark PNG completo 2048.
- Gateway: cobertura anterior de configuração e handlers 100%, cache e servidor 90,6%, cliente do motor 93,8%.
- Benchmark Gateway: média de 18,20 µs/op em cinco execuções Windows; não mede geração integral.
- Firebase: teste remoto aprovado em 4,76 s; cobertura unitária anterior 10%.
- Administração inicial: cobertura histórica de 71,7% com armazenamento simulado. Os testes Go actuais passaram sem race em 30/11/2026; a execução interrompeu no pré-requisito CGO do race detector. Cobertura e restantes etapas não medidas nessa saída.

## Autor e licença

Copyright © 2026 elrayn96. Todos os direitos reservados. Consultar [LICENSE](LICENSE). A visibilidade pública do código não equivale a uma licença open-source. A utilização gratuita do serviço não concede direitos de reutilização do código-fonte. Dependências de terceiros mantêm as respectivas licenças.

Repositório: [elrayn96/qrcode_generator](https://github.com/elrayn96/qrcode_generator).
