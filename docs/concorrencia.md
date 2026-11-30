# Concorrência, cache e quotas

Go usa goroutines HTTP e semáforos por channels para limitar admissão e execução. Não existe um conjunto fixo de goroutines worker nem FIFO garantida. `select` permite cancelar a espera; `http.Server.Shutdown` coordena encerramento. Resposta síncrona, sem fila persistente. Fila cheia devolve 503; frequência/quota devolve 429 e Retry-After.

## Política implementada

2 slots Go, fila de 8, timeout de execução 15 s, motor Python com 1 processo por omissão. Capacidade dos slots/fila/timeout configurável; token bucket actualmente fixo em 60 tokens e 1/s por IP e aplicação. Biblioteca de cache em memória com mutex, limite de bytes/entradas e TTL configurável de 60 s, não ligada à renderização ou autorização. Não guardar conteúdos QR.

Quota diária UTC por aplicação, reserva atómica antes da execução; pedidos reservados consomem quota mesmo se cancelados. Rejeições anteriores à reserva não consomem quota. Firestore mantém reservas e resultados; a aplicação do limite IP local não é distribuída. Sem Firebase, apenas acesso anónimo limitado; não existe persistência simulada em produção. MVP assume um Gateway.

## Aceitação

Revisão fase 5: quota inicial de 100 reservas/dia UTC por aplicação (`DAILY_QUOTA`); limites por IP e por aplicação de 60 tokens e reposição de 1/s, mapa de IP limitado a 10.000 endereços. O bucket de aplicação é actualizado na mesma transacção da quota. A ausência de cache de autorização evita aceitar estados revogados. A reserva ocorre depois da admissão e validação canónica, antes da execução no motor. Rejeições de validação que só o motor conhece consomem quota, tal como falhas e cancelamentos após reserva. Um callback de uso único tenta contabilizar conclusão/falha no mesmo período (prazo adicional de 2 s); não reembolsa quota, não recria documentos eliminados nem altera períodos novos. Erros de contabilização são registados sem segredos. Custo normal de um pedido autenticado: quatro leituras na reserva, uma escrita de quota e uma leitura/escrita adicional de resultado, sujeito a retries. As medições desta revisão estão pendentes.

Sem data races; nunca ultrapassar número de operações admitidas; fila limitada; cancelamento não bloqueia workers; revogação local imediata; quota consistente sob concorrência. Medir p50/p95, throughput, CPU, RAM e rejeições.
