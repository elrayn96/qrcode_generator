# Portal Gen QR para programadores

Aplicação HTML/CSS independente, sem dependência do editor, sem login fictício e sem chamadas de rede automáticas. Pode ser servida e publicada separadamente. Sem domínio definitivo, deployment ou emissão de chaves pela interface nesta etapa.

Na raiz do monorepositório:

```powershell
python -m http.server 9001 --bind 127.0.0.1 --directory apps/developers
```

Abra `http://127.0.0.1:9001/`. O artefacto publicável é o conteúdo de `apps/developers/` (HTML/CSS). Os exemplos apontam para Gateway local ou mesma origem; em produção configurar o encaminhamento adequado. A referência normativa é `packages/api-contracts/openapi-publica.yaml` e respectivos schemas. A gestão administrativa gráfica e a definição do domínio ficam pendentes.

Marca e ícones são SVG originais, sem biblioteca, fonte externa ou dependência de terceiros.
