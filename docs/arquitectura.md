# Arquitectura do sistema

## Componentes

- Website e portal (planeados): HTML/CSS/JS puro, ES Modules, recursos locais.
- Android (planeado): Kotlin, Jetpack Compose, Material 3.
- Gateway Go (implementado): net/http, validação, autorização, admissão e execução limitadas, quotas e encaminhamento; cache genérica separada, não utilizada para credenciais ou imagens.
- Motor Python: FastAPI, Uvicorn, Segno, Pillow; SVG com biblioteca padrão.
- Firebase Authentication e Firestore: identidade e metadados de aplicações.

```mermaid
flowchart TD
 W[Website] --> G[Gateway Go]
 A[Android] --> G
 E[Integrações externas] --> G
 P[Portal] --> G
 P --> F[Firebase Auth]
 G --> F
 G --> D[Firestore]
 G -->|HTTP JSON| Q[Motor Python privado]
```

## Limites e execução

O Gateway é a entrada destinada aos consumidores. Python escuta em loopback por omissão; o endpoint interno não tem autenticação própria, pelo que isolamento de rede é obrigatório. HTTPS e autenticação interna são requisitos de um deployment futuro entre redes. Android físico e website/portal ainda são planeados. Firebase remoto requer Internet; interfaces simuladas permitem testes unitários locais.

## Organização actual

`apps/`, `packages/design-tokens`, `packages/web-components` e `tests/` partilhados são reservas estruturais. A implementação encontra-se em `services/api-gateway`, `services/qr-engine`, `packages/api-contracts`, `firebase`, `docs` e `.github/workflows`. Sem Docker nesta fase.

## Fluxo de geração

Validar formato de credencial e limite IP, admitir capacidade, validar corpo e canonicalizar, reservar quota e verificar autorização (se autenticado), adquirir slot de execução, renderizar no motor e devolver binário. A descodificação independente não é uma etapa da API. O contexto cancela o pedido HTTP; trabalho CPU já iniciado no Python pode continuar até terminar.
