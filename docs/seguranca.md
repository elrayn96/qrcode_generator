# Segurança e privacidade

## Modelo de confiança

Firebase Admin SDK verifica ID Tokens e revogação; o Gateway verifica propriedade dos recursos. Chaves públicas identificam aplicações, não autenticam fortemente a origem. CORS não é autenticação e não impede clientes HTTP de declarar Origin. Chaves privadas são exclusivas de servidores, geradas por CSPRNG, armazenadas como SHA-256 e comparadas em tempo constante; nunca devem ser registadas em logs.

| Cliente | Acesso |
|---|---|
| Website/Android próprios | Sem login; identificação pública e limites anónimos por IP/aplicação |
| Web externa | qr_pk_, origem exacta autorizada, permissões e quotas |
| Android externa | qr_pk_, identificação declarada; não constitui prova de assinatura |
| Backend externo | qr_sk_, permissões e IP opcional |
| Portal | Firebase ID Token; autorização por propriedade |

Atestação permanece fora do MVP. Chaves API nunca autorizam administração. Origem web autorizada por correspondência exacta; origem ausente é rejeitada. O código não confia em X-Forwarded-For (não há suporte para proxies autorizados nesta fase). A revogação é consultada directamente na transacção Firestore; não existe cache de credenciais. Falha de persistência deve impedir pedidos autenticados.

## Protecções

O Gateway limita os pedidos administrativos a 16 KiB e os públicos a 1 MiB, rejeita membros JSON repetidos, nulos e profundidade excessiva, e valida o contrato de conteúdo público antes da reserva. O motor mantém validação estrita de personalização e imagens. A falha do SDK na verificação de identidade deve resultar em 503, e uma identidade/credencial inválida em 401. Restrições Android declaradas não são atestação. A verificação completa TS01–TS10 permanece uma condição de conclusão.

Limitar corpo, dimensões e pixels de logótipos; rejeitar ficheiros inválidos e SVG enviado pelo utilizador no MVP; não descarregar URLs fornecidos (evita SSRF). Escapar entradas em SVG/HTML. Não incluir conteúdos, tokens ou segredos em logs. HTTPS obrigatório fora de ambiente local isolado. Configuração sensível por variáveis de ambiente, nunca no Git. Mensagens de erro não revelam detalhes internos. Limitar pedidos anónimos mesmo que o identificador público seja copiado.
