# Directrizes UI/UX

Estado: editor web em implementação na fase 6 (`apps/web`), com rotas, oito formulários, temas, personalização, adaptador Gateway e histórico local. O redesign introduz navegação destacada, cartões numerados, acordeões com ícones e preview compacto. A aceitação integral depende dos critérios de validação. O portal documental independente encontra-se em `apps/developers`; Android é tratado separadamente.

Aplicar Lei de Jakob: padrões familiares de Instagram, YouTube, e-Mola e Super Movitel como referências, sem copiar marcas. Navegação inferior Android: Início, Modelos, Criar (centro destacado), Histórico, Perfil (preferências locais). Ícones com rótulos e estado seleccionado. Respeitar áreas seguras e gesto nativo de voltar. Pull-to-refresh apenas em conteúdo actualizável; deslizar entre abas relacionadas, sempre com alternativa visível. Bottom sheets para opções contextuais; pressão prolongada suplementar. Preservar edição ao navegar; confirmar eliminação e perda de alterações.

Editor: conteúdo, estilo, pré-visualização e exportação. Selector visual HSV por arrasto, HEX/RGB sincronizado, cor de fundo e módulos independentes, gradientes e transparência quando segura. Debounce e cancelamento de previews obsoletos; não enviar pedido por cada pixel do arrasto. Pré-visualização local de cor pode ser imediata sem gerar nova matriz.

Estados obrigatórios: carregamento, vazio, erro, offline, quota excedida, sucesso. Histórico e preferências offline; geração precisa de acesso ao servidor (local ou remoto). Não esconder informação com cor única. Teclado, foco visível, TalkBack, redução de movimento, texto ampliado e layout responsivo. Testar contraste e leitura do QR final; contraste WCAG isolado não certifica leitura QR.

Na Web utiliza-se navegação hash, editor de dois painéis, preview antes da personalização no mobile e diálogo nativo. As opções não persistem conteúdo sensível; Wi-Fi e logótipo excluem o histórico. O [README Web](../../apps/web/README.md) apresenta execução, estado e limites. O benchmarking desktop anterior é referência de interacção, não certificação de acessibilidade ou leitura.
