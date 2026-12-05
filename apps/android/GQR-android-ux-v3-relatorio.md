# Gen QR Android — UX V3

**Origem:** feat/android, `e6cc99e1a7c9c06f1fc165f1d17043d80c21616b`.
Revisão remota confirmada. A entrega anterior não estava aplicada; o
patch de refinamento foi verificado e aplicado numa nova worktree limpa.
Esta entrega é consolidada sobre o SHA acima, não sobre o ZIP anterior.
Sem commit, push, merge, deployment ou alteração dos serviços.

## Auditoria e matriz de paridade

Comparação com o Website candidato recuperado (feat/website, 2334e24)
e os schemas do Gateway/motor. A coluna Android indica código nesta
entrega, não aprovação funcional em dispositivo.

| Funcionalidade | Web candidato | Android V3 |
|---|---|---|
| Oito tipos / formulários | Sim | Sim |
| Link sem esquema | Botão de normalização | Normalização automática e indicação do resultado |
| Telefone/SMS | Campos simples | Selecção internacional e contacto nativo |
| Localização | Coordenadas | Coordenadas + mapa Leaflet, a validar |
| Módulos e olhos | Três formas e olhos separados | Três formas e olhos separados |
| Cores | Independentes, HSV/HEX/RGB/alpha | HSV/HEX/RGB, recentes; sólido nos olhos/fundo |
| Gradientes | Linear/radial, até 8 stops | Linear/radial, 2 ou 3 cores nos módulos |
| Logótipo | Upload PNG/JPEG | Marca Gen QR, escala e margem; upload próprio pendente |
| Moldura/etiqueta | Sim | Cor, posição, texto, margem |
| Modelos | 17 locais + remoto | Catálogo remoto + 17 locais; previews reais |
| Pré-visualização | Sticky desktop | Compacta superior, expansão, scroll |
| Exportação | PNG/SVG download | PNG/SVG MediaStore; SAF em Android antigo |
| Histórico | IndexedDB | DataStore opt-in, QR lógico e exportações |
| Tema | Claro/escuro/sistema | Claro/escuro/sistema |
| Idioma | PT/EN parcial | PT; tradução EN pendente |
| Definições | Formato, resolução, preview, privacidade | Equivalentes locais, sem conta |

## Decisões de produto

Editor: considerámos painel fixo com QR e área de scroll, ou cartão
compacto no topo que acompanha o scroll. Escolhido o segundo, para não
ocupar a área do teclado nem esconder campos em ecrãs pequenos.
O cartão tem estado, actualizar e expandir. Personalização dividida
em secções seleccionáveis (Cores, Formas, Logótipo, Moldura, Avançado)
em vez de todos os controlos simultâneos. Mantém a navegação de cinco
destinos e marca. Home expõe tipos rápidos, modelos, registos e dica.
Não foram criadas métricas fictícias, paywall ou conta simulada.

Mapa: o repositório privado NtizoConnect foi identificado via GitHub.
A clonagem HTTPS não tinha credencial disponível; o conector
permitiu consultar a implementação Web em
`src/main/resources/static/js/cliente/solicitar-servico.js` na revisão
`4b9af708c9a35355d038105761e60dd48c69e958`. Identificámos inicialização
Leaflet, marcador arrastável, clique, actualização de endereço,
localização actual e invalidateSize em resize. Não localizámos uma
branch Android ou ficheiro Android equivalente nos repositórios
consultados. Não inventamos acesso à implementação mobile.

No Gen QR, a versão anterior inicializava o mapa antes de existir
garantia de medida do WebView. V3 acrescenta ResizeObserver,
invalidateSize quando há dimensões positivas, callback de layout
nativo e verificação explícita da função JS antes de considerar
pronto. Preserva CSP, origem local interceptada, lista de assets,
tiles HTTPS, ausência de bridge JS ampla e permissões a pedido.
A hipótese de dimensões/lifecycle está corrigida no código, mas
não confirmada como causa única do mapa em branco. Consola, rede,
tiles e WebView de Android real continuam por verificar.

Telefone: mantém os 245 territórios da metadata libphonenumber e
PhoneNumberUtils do Android; selector integrado no campo, contacto
por ACTION_PICK limitado ao número escolhido, região inferida quando
indicativo identifica univocamente um território. SMS mantém corpo
separado. Contrato SMSTO preservado, teste opt-in ZXing anterior mantido.

Link: HTTP(S) somente, HTTPS inferido apenas em domínios com ponto,
sem credenciais; endereços locais/IP devem explicitar esquema.
IDN convertido para ASCII, caminho, query, fragmento e porta
preservados. O Android mostra o resultado; equivalência total com
Website depende da sua entrega V3.

Personalização: gradientes e olhos independentes utilizam campos
existentes no contrato; não simulam distribuição especial de
módulos. Moldura e etiqueta suportadas. O validador PNG admite os
limites dimensionais derivados da moldura do motor (núcleo 2048,
padding 2x16 e etiqueta floor(2048/6)). Logótipo da marca com
5–20% e margem UI 0–1 módulo, correcção H. O motor pode rejeitar
combinações que intersectem padrões funcionais; leitura não garantida.
Paleta rápida, recentes locais, comparação e RGB/HSV/HEX com
cancelamento. Modelos incluem Aurora radial tricolor, Oceano
Profundo, Neon, Executivo com moldura e Pôr do Sol radial.
Miniaturas reais geradas pelo Gateway, não static mock; testar
leitura e rejeições antes de afirmar qualidade de todos os presets.

Exportação: em API >=29 usa MediaStore.Images para PNG em
Pictures/Gen QR, e MediaStore.Downloads para SVG em Download/Gen QR.
Esta opção segue armazenamento partilhado apropriado a documentos,
sem afirmar que SVG aparece na Galeria. IS_PENDING só é limpo após
escrita e releitura byte-a-byte; elimina item incompleto se falhar.
Nome com data/hora local + sufixo UUID. Abrir/partilhar por URI.
API 23–28 conserva SAF sem permissões amplas. Não oferece JPEG porque
o Gateway suporta PNG/SVG. A gravação moderna é mantida no ViewModel
para resistir à navegação/rotação depois de iniciada.

Histórico: UUID do QR lógico, criado ao iniciar Novo ou quando se
altera conteúdo/estilo após geração; resolução e formato não mudam
identidade. Reutilizar restaura estilo/id. Registo guarda datas,
miniatura real PNG reduzida, formato, tamanho, URI e data por
exportação. Até 20 registos e 30 exportações por registo. Consentimento
por exportação; somente Link e Texto, nunca Wi-Fi, contacto, SMS,
telefone, email ou localização. Ficheiros exportados não dependem
de consentimento de histórico. Eliminar metadados não elimina
ficheiros por defeito; opção separada tenta eliminar URIs autorizados,
falhas mantêm o registo. Não contorna autorização do sistema.
Ficheiros removidos externamente podem deixar URI indisponível.
Sem sincronização nem acesso universal a ficheiros.

## Referências técnicas

- <https://developer.android.com/training/data-storage/shared/media>
- <https://developer.android.com/develop/ui/views/layout/webapps/load-local-content>
- <https://developer.android.com/guide/components/intents-common>
- <https://leafletjs.com/reference>
- <https://operations.osmfoundation.org/policies/tiles/>

Mantidas as dependências e versões Gradle. A versão Leaflet 1.6.0
bundled da entrega anterior permanece; política OSM e actualização
da distribuição devem ser avaliadas antes de publicação.
Não foi possível recuperar e inspeccionar o vídeo/transcrição nesta
execução; os princípios visualmente descritos pelo utilizador foram
aplicados, sem alegar análise do vídeo.

## Pendências

Compilação e testes instrumentados reais, screenshots antes/depois,
diagnóstico físico definitivo do mapa, teste Meta/OSM/Gateway,
legibilidade de todos os presets, upload de imagens próprias,
gradientes dos olhos e do fundo, transparência, 4–8 stops, idioma
EN completo, refinamento visual iterativo no A06 e autorização
de eliminação para ficheiros não pertencentes à app.

## Integração

Usar ZIP ou patch, nunca os dois. Em Windows:

```powershell
git switch feat/android
git pull --ff-only
git rev-parse HEAD
git status --short
git apply --check "C:\caminho\GQR-android-ux-v3.patch"
git apply "C:\caminho\GQR-android-ux-v3.patch"
git diff --check
```

Se a branch avançou, rever antes de aplicar. Não resetar a branch.
Ver GQR-android-ux-v3-validacao.md para comandos de build/ADB.

## Commits sugeridos após validação

1. feat(android): integrar refinamento anterior
2. fix(android): inicialização e dimensionamento do mapa
3. feat(android): editor compacto, normalização e telefone
4. feat(android): estilos avançados e modelos
5. feat(android): exportação automática e histórico lógico
6. test(android): testes de contratos, MediaStore e armazenamento
7. docs(android): matriz, decisões e validação
