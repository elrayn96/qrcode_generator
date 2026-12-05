# Identidade Gen QR

Referências aprovadas fornecidas pelo proprietário em 02/12/2026. Os uploads
eram WebP, apesar da extensão PNG, com quadriculado incorporado. Os ficheiros
`*-reference.png` conservam os pixels descodificados. Os PNG sem sufixo são
derivados com máscara de cromaticidade e remoção do fundo, sem redesenhar a
curva, os módulos ou a tipografia. A máscara é aproximada nas extremidades;
não equivale a um original com transparência. Não usar o símbolo como QR legível.

- Website/portal: usar `genqr-logo-horizontal.png` em cabeçalhos claros e
  `genqr-symbol.png` em áreas compactas, sobre superfície clara. Verificar
  contraste e bordos antes da publicação.
- Android: cópias reduzidas em drawable-nodpi, ícone adaptativo com fundo claro,
  foreground centralizado em 46 dp dos 108 dp (dentro do círculo seguro de 66 dp), variante monocromática API 33
  e fallback raster para API 23–25.
- SVG definitivo pendente: a referência tem gradientes e detalhes que não
  devem ser substituídos por uma aproximação de baixa qualidade. Não há
  PNG encapsulado em SVG.

Os recursos foram fornecidos pelo titular do projecto para integração. Não
se presume uma licença pública distinta da política do repositório.
O script opcional de preparação usa Pillow, NumPy e SciPy fora do build Android.
