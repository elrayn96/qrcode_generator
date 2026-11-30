# Directrizes UI/UX

Estado: especificação de design para fases posteriores. Nenhuma das interfaces cliente está implementada nesta branch; o Gateway e motor fornecem a base de API.

Aplicar Lei de Jakob: padrões familiares de Instagram, YouTube, e-Mola e Super Movitel como referências, sem copiar marcas. Navegação inferior Android: Início, Modelos, Criar (centro destacado), Histórico, Perfil (preferências locais). Ícones com rótulos e estado seleccionado. Respeitar áreas seguras e gesto nativo de voltar. Pull-to-refresh apenas em conteúdo actualizável; deslizar entre abas relacionadas, sempre com alternativa visível. Bottom sheets para opções contextuais; pressão prolongada suplementar. Preservar edição ao navegar; confirmar eliminação e perda de alterações.

Editor: conteúdo, estilo, pré-visualização e exportação. Selector visual HSV por arrasto, HEX/RGB sincronizado, cor de fundo e módulos independentes, gradientes e transparência quando segura. Debounce e cancelamento de previews obsoletos; não enviar pedido por cada pixel do arrasto. Pré-visualização local de cor pode ser imediata sem gerar nova matriz.

Estados obrigatórios: carregamento, vazio, erro, offline, quota excedida, sucesso. Histórico e preferências offline; geração precisa de acesso ao servidor (local ou remoto). Não esconder informação com cor única. Teclado, foco visível, TalkBack, redução de movimento, texto ampliado e layout responsivo. Testar contraste e leitura do QR final; contraste WCAG isolado não certifica leitura QR.
