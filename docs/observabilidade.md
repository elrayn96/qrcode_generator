# Observabilidade

Estado actual: logs estruturados do Gateway com ID do pedido e duração de renderização, sem corpo, credenciais, IP bruto ou imagens; health local e readiness do motor. O contador persistente guarda reservas e outcomes por aplicação. Métricas de fila, percentis, utilizadores e exportação de telemetria permanecem objectivos, não funcionalidades disponibilizadas. Não há plataforma externa obrigatória nem política de retenção implementada pela aplicação.

Na revisão da fase 5, a renderização regista ID e duração; o ID aleatório gerado pelo Gateway acompanha o pedido interno e a resposta do motor. Não são propagados IDs arbitrários fornecidos pelo consumidor externo. A quota persistente e os resultados são contados por aplicação e período UTC; o registo de resultado é de melhor esforço, não altera a reserva. Exportação de métricas e percentis contínuos permanece trabalho de observabilidade posterior; benchmarks locais medem latência sem utilizar Firestore real.
