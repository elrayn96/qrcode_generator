# Sistema de design - conceito B

Identidade moderna e expressiva, violeta/índigo, superfícies suaves e cantos arredondados. Tokens claros/escuros implementados no editor Web em `apps/web/css/tokens.css` e complementados em `redesign.css` (fundo escuro #17121F, superfície #241D31, cartões de raio 20 px). O portal documental partilha a identidade cromática sem depender dos assets do editor. Validação integral Web pendente.

| Token | Claro | Escuro |
|---|---|---|
| primary | #6D28D9 | #C4B5FD |
| on-primary | #FFFFFF | #211044 |
| background | #FAF8FF | #14111C |
| surface | #FFFFFF | #211C2D |
| text | #211A30 | #F5F0FF |
| muted | #5D536B | #C9BDD9 |

Tipografia: corpo 16 px/sp, secundário 14, títulos 20–32; não reduzir texto para encaixar. Web rem e Android sp; alvos 44 CSS px recomendados e 48 dp Android. Contraste WCAG AA: texto normal 4,5:1, grande 3:1, componentes relevantes 3:1. Validar combinações efectivas. Espaçamento base 4; raios 8/12/20 como proposta. Temas claro/escuro/automático e persistência local. QR independente do tema; margem silenciosa de quatro módulos para QR convencional. Não inverter automaticamente; avisar sobre compatibilidade. Logótipos e formas não devem comprometer padrões funcionais.

Componentes Web: cartões de tipo com radio nativo, botões primário/ghost/destrutivo, acordeões `details`, campos com label, cartão de preview e diálogos `dialog`. SVGs de ícones locais gerados por caminhos próprios; nenhuma fonte CDN. Breakpoints 768 e 1024; alvos e contraste precisam de verificação nos viewports definidos. Miniaturas de presets são amostras de estilo, não QR válidos.
