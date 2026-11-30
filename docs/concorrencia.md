# Concorrência, cache e quotas

Go usa goroutines HTTP e worker pool limitado para controlar pressão sobre Python. Fila buffered, context com prazo total, select para cancelamento, WaitGroup no encerramento. Resposta síncrona; não existe fila persistente de trabalhos. Fila cheia devolve 503; limite de frequência/quota devolve 429 e Retry-After quando determinável.

## Política inicial proposta (ajustável após testes)

2 workers Go, fila de 8, prazo total 15 s, 2 processos Python quando recursos permitirem. Token Bucket por aplicação e por IP anónimo; capacidade e taxa configuráveis. Não assumir que mais goroutines aumentam capacidade CPU. Cache em memória limitada, TTL proposto 60 s, RWMutex e invalidação na alteração/revogação. Não guardar conteúdos QR.

Quota diária UTC por aplicação, reserva atómica antes de execução; pedidos aceites consomem quota mesmo se cancelados para impedir abuso. Rejeições anteriores à admissão não consomem quota. Separar contadores de utilização de quota. Firestore mantém quota persistente; reservas em blocos são optimização posterior, exigem análise de falhas. No modo simulado, reinício pode perder quota. MVP assume um gateway; múltiplas réplicas exigem coordenação distribuída.

## Aceitação

Revisão fase 5: quota inicial de 100 reservas/dia UTC por aplicação (`DAILY_QUOTA`); limites por IP e por aplicação de 60 tokens e reposição de 1/s, mapa de IP limitado a 10.000 endereços. O bucket de aplicação é actualizado na mesma transacção da quota. A ausência de cache de autorização evita aceitar estados revogados. A reserva ocorre depois da admissão e validação canónica, antes da execução no motor. Rejeições de validação que só o motor conhece consomem quota, tal como falhas e cancelamentos após reserva. Um callback de uso único tenta contabilizar conclusão/falha no mesmo período (prazo adicional de 2 s); não reembolsa quota, não recria documentos eliminados nem altera períodos novos. Erros de contabilização são registados sem segredos. Custo normal de um pedido autenticado: quatro leituras na reserva, uma escrita de quota e uma leitura/escrita adicional de resultado, sujeito a retries. As medições desta revisão estão pendentes.

Sem data races; nunca ultrapassar número de operações admitidas; fila limitada; cancelamento não bloqueia workers; revogação local imediata; quota consistente sob concorrência. Medir p50/p95, throughput, CPU, RAM e rejeições.
