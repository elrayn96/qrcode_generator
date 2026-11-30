# Modelo de ameaças

Fronteiras da implementação actual: clientes HTTP → Gateway → motor privado; Gateway → Firebase. As interfaces Web/Portal/Android e autenticação entre serviços em redes separadas permanecem planeadas. A tabela apresenta controlos, não certificação de segurança.

| STRIDE | Ameaça | Controlo |
|---|---|---|
| S | Identidade falsa | Token verificado |
| T | Alteração de parâmetros | Validação estrita |
| R | Repúdio | ID de pedido e auditoria sem conteúdo |
| I | Fuga de dados | Sem persistência ou logs de conteúdo |
| D | Saturação | Limites e fila |
| E | Escalada | Propriedade e permissões no servidor |
