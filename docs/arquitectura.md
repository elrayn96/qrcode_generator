# Arquitectura do sistema

## Componentes

- Website e portal (planeados): HTML/CSS/JS puro, ES Modules, recursos locais.
- Android (implementado, em estabilização): Kotlin, Jetpack Compose, Material 3, OkHttp para o Gateway, MapLibre para mapa e DataStore para preferências e histórico local opcional.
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

O Gateway é a entrada destinada aos consumidores. Python escuta em loopback por omissão; o endpoint interno não tem autenticação própria, pelo que isolamento de rede é obrigatório. HTTPS e autenticação interna são requisitos de um deployment futuro entre redes. Android Debug pode aceder ao Gateway local através de ADB reverse; Release requer HTTPS. Firebase remoto requer Internet; interfaces simuladas permitem testes unitários locais.

## Organização actual

`apps/android` contém o cliente nativo: `core` (design, navegação, preferências), `domain` (modelos/validação), `data` (Gateway/ficheiros) e `feature` (ecrãs). O motor de geração permanece exclusivamente no serviço Python. A implementação partilhada encontra-se em `services/api-gateway`, `services/qr-engine`, `packages/api-contracts`, `firebase`, `docs` e `.github/workflows`. Sem Docker nesta fase.

## Fluxo de geração

Validar formato de credencial e limite IP, admitir capacidade, validar corpo e canonicalizar, reservar quota e verificar autorização (se autenticado), adquirir slot de execução, renderizar no motor e devolver binário. A descodificação independente não é uma etapa da API. O contexto cancela o pedido HTTP; trabalho CPU já iniciado no Python pode continuar até terminar.
