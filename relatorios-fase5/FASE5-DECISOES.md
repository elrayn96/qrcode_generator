# Decisões

Decisões da implementação e revisão; manter o histórico e não efectuar deployment ou alteração remota ao Firebase nesta fase.

- Preservar base intacta e não realizar operações remotas.
- Quota diária inicial 100 por aplicação, UTC; falhar fechado sem persistência.
- Não usar cache de credenciais; validar estado e revogação no momento da reserva.
- Não migrar dados v1 automaticamente; bloquear proprietário legado e preservar dados.
- Catálogo estático de estilos; não armazenar conteúdos nem imagens em Firestore.
- Consultas por ID e filtro parent; criação necessita da lista limitada correspondente para verificar o limite.
- Quota diária configurável, estado de outcome opcional e não reexceptível; não executar migração nem transacções remotas automaticamente.
- Aceitar identificador de pedido interno apenas com formato aleatório limitado; propagar o ID gerado pelo Gateway e não o fornecido pelo cliente público.
