# Modelo de dados

| Colecção | Campos principais |
|---|---|
| developers | uid, displayName, email, createdAt |
| projects | id, ownerId, name, status, createdAt |
| applications | id, projectId, type, name, allowedOrigins, allowedIPs, permissions, status, revision |
| api_keys | id, applicationId, kind, publicId, secretHash, status, createdAt, expiresAt |
| usage | applicationId, period, admitted, completed, failed, rejected |

IDs gerados pelo servidor; datas UTC; referências validadas. Projectos pertencem a um programador; aplicações pertencem a um projecto; cada aplicação pode ter várias chaves. Operações administrativas passam pelo Go, que verifica propriedade. Firestore nega acesso directo a clientes por omissão; Admin SDK ignora regras e requer IAM restrito. Contadores de quota usam transacções ou reservas atómicas.

## Local

## Persistência proposta nesta revisão da fase 5

`gateway_owners_v2/{sha256(uid)}` identifica o proprietário e serializa alterações administrativas. As subcolecções `projects`, `applications`, `keys` e `usage` armazenam documentos individuais. `gateway_key_index/{sha256(chave)}` aponta para o proprietário e ID da chave, sem segredo em texto. A reserva lê o índice, chave, aplicação e quota numa transacção; alterações administrativas modificam apenas documentos alterados. Os limites são 100 projectos, 100 aplicações e 200 chaves por proprietário. Consultas administrativas individuais lêem directamente o documento; listagens e eliminações de descendentes usam igualdade em `ProjectID` ou `ApplicationID` com limites. Criações consultam a colecção relevante para impor o limite global. Não são necessários índices compostos para estas consultas; manter os índices automáticos de campo único. Medir o consumo real no Spark antes de aumentar limites.

Metadados privados incluem datas UTC de criação/actualização, revisão da aplicação e instante de revogação. `usage` guarda `Used`, `Limit`, `ResetAt`, tokens e reposição, além de contadores `Completed` e `Failed`. A resposta pública preserva o schema `Usage` (`used`, `limit`, `resetAt`).

### Migração (não executada)

O esquema anterior `gateway_owners/{sha256(uid)}` não é apagado. O novo adaptador recusa proprietários legados sem documento v2. Antes de activar o Gateway para dados existentes, parar as escritas antigas, efectuar backup administrativamente por procedimento autorizado, inventariar IDs e relações, copiar projectos, aplicações e chaves (incluindo hashes e revogação) e respectivos índices para a estrutura v2, verificar contagens e relações, e criar o marcador v2 apenas após validação. Revogar e recriar chaves se a integridade dos hashes não puder ser garantida. Não executar migração em produção com este pacote sem validação num projecto isolado. Preservar a origem para rollback; não publicar regras remotamente.

Web: IndexedDB para histórico; preferências locais. Android: armazenamento privado, com tecnologia concreta a escolher (Room/DataStore propostos). Registo: id, tipo, conteúdo, estilo, data e referência ao ficheiro local. Permitir eliminação individual e total. Conteúdos sensíveis (Wi-Fi) não entram no histórico por omissão; evitar backups não intencionais. Nenhum conteúdo QR, logótipo ou imagem gerada no Firestore.
