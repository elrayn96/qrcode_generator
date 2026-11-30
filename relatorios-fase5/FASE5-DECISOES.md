# Decisões
- Preservar base intacta e não realizar operações remotas.
- Quota diária inicial 100 por aplicação, UTC; falhar fechado sem persistência.
- Não usar cache de credenciais; validar estado e revogação no momento da reserva.
- Não migrar dados v1 automaticamente; bloquear proprietário legado e preservar dados.
- Catálogo estático de estilos; não armazenar conteúdos nem imagens em Firestore.
