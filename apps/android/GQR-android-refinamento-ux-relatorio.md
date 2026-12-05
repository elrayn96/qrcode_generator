# Gen QR Android — refinamento de UX

## Base

- Repositório: elrayn96/qrcode_generator; branch de origem: feat/android.
- SHA: `e6cc99e1a7c9c06f1fc165f1d17043d80c21616b`.
- Cópia limpa separada, obtida por fast-forward. Início, marca e animação
  inferior preservados. Sem commit, push, merge ou deployment.
- Gateway, Website, portal, motor e contratos não modificados.

## Auditoria e decisões

O código actual já contém oito tipos, preview e exportação PNG/SVG,
mas apenas dois modelos remotos e personalização elementar; Histórico
era um placeholder e tema era guardado em SharedPreferences.

### Mapa e localização

O fluxo toma como referência as instruções oficiais da Yango para
[mover o marcador de recolha](https://yango.com/pt_mz/support/taxi-all-app-yango/popular-question/how-to-order/order/),
[pesquisa de lugares](https://maps.yango.com/support/en/object-search) e
[localização](https://maps.yango.com/support/en/find-my-location).
Não foram copiados gráficos proprietários.

Dialog Compose com Leaflet local, marcador central, pan/zoom, toque,
pesquisa e geocodificação inversa pelo Geocoder Android (interface
PlaceSearch), localização aproximada só a pedido, confirmação atómica
das coordenadas e alternativa manual. O centro inicial sem coordenadas
é Maputo, não uma alegação de localização do utilizador.

O WebView fica restrito a um único documento HTTPS local interceptado,
recursos locais explicitamente autorizados e tiles PNG HTTPS do OSM.
Sem JavaScriptInterface, navegação externa, ficheiros, conteúdo local,
mixed content ou execução de texto pesquisado como JavaScript.
Comunicação exclusivamente por chamadas fixas evaluateJavascript,
coordenadas numéricas validadas e leitura de JSON. O mapa é destruído
ao sair; sem localização de fundo.

Leaflet 1.6.0 disponível no ambiente, BSD-2-Clause, copiado com CSS e
imagens locais, licença em assets/licenses/leaflet.txt. A versão estável
mais recente deve ser avaliada antes da publicação (a distribuição
1.9.4 não estava disponível localmente; não se introduziu dependência
de CDN em produção). Consultar <https://leafletjs.com/reference>.

Tiles públicos <https://tile.openstreetmap.org>, atribuição visível,
User-Agent GenQR identificável, cache normal WebView, sem prefetch.
Uso de desenvolvimento e baixo volume, não garantia de disponibilidade
nem de capacidade ilimitada. Política oficial:
<https://operations.osmfoundation.org/policies/tiles/>.
Antes de distribuição pública em escala, escolher fornecedor apropriado
e adaptar endpoint, origem, CSP, atribuição, cache e política de privacidade.
A geocodificação usa o fornecedor Android, não Nominatim público;
pode estar ausente ou indisponível em alguns dispositivos. O mapa
usa Mercator, com limites ±85°; manual suporta ±90°. API 23–29 usa
última posição recente (até 2 minutos); API 30+ pede posição actual
aproximada com timeout de 15 segundos. Se não houver fix, mantém mapa/manual.

### Telefone e SMS

ACTION_PICK com Phone.CONTENT_TYPE, Activity Result API e consulta
apenas do número concedido pelo selector do sistema, sem READ_CONTACTS.
Documentação: <https://developer.android.com/guide/components/intents-common>.
Selector com pesquisa, bandeira, ISO e indicativo de 245 territórios
da metadata libphonenumber (SHA ba705e86785e3c3438d80a0a7d3d9b4fbefa5329;
fonte resources/PhoneNumberMetadata.xml; Apache 2.0, licença copiada).
Validação nacional pela PhoneNumberUtils.formatNumberToE164 do Android,
sem adicionar dependência Maven. Indicativo completo não é duplicado;
número especial/local tem modo explícito. Extensões não são silenciosamente
eliminadas: o contrato aceita string até 40 caracteres, mas a representação
tel/SMSTO não garante interpretação de extensões pelos leitores; o editor
recusa extensão e explica necessidade de número sem extensão.

SMS: campo message separado e preservado ao editar telefone. JSON usa
type=sms, data.phone e data.message, conforme schema. Gateway concatena
SMSTO:<phone>:<message> em canonical.go; mensagem não é descartada nessa
etapa. Não se alterou o contrato nem o motor. Foi criado teste instrumentado
opt-in que pede PNG real e descodifica com ZXing, comparando string exacta
com acentos, quebra de linha e símbolos. Para investigar o Samsung, executar
esse teste e comparar abertura em leitores/aplicações SMS. Se descodificar
correctamente mas a app SMS não preencher texto, é incompatibilidade do
leitor/aplicação a investigar; não há confirmação física nesta entrega.

### Editor e modelos

Diálogo de cor com área HSV táctica, matiz, sliders acessíveis, HEX,
paleta, confirmação/cancelamento. Alterações só aplicadas ao confirmar.
Controlos de gradiente linear, forma e cor dos dois olhos (em conjunto),
marca Gen QR como logótipo opcional, escala 0,15, padding 1, correcção H;
campos são exactamente os do schema de personalização. Não se oferecem
estilos falsos. 13 presets locais mais modelos remotos compatíveis.
Miniaturas do texto de exemplo Gen QR saem do Gateway usando o mesmo
QrStyle, catálogo pesquisável/filtrável, LazyColumn, máximo dois pedidos
simultâneos, cache LRU 8 MiB, retry e estado vazio/erro.
Modelo só aplicável após miniatura recebida; mantém conteúdo do editor.
Gradientes radiais, olhos exterior/interior independentes, upload de
logótipos do utilizador e molduras continuam pendentes.

### Definições e histórico

DataStore existente, migração do tema antigo, tema sistema/claro/escuro,
formato preferido (primeira opção de exportação), tamanho default,
pré-visualização automática ou manual. Perfil em secções, informação
de versão, licenças, política local, link do repositório.

Histórico opt-in, máximo 20 entradas de Link/Texto, com confirmação
individual e aviso de não guardar conteúdo privado. Tipos Wi-Fi, telefone,
SMS, contactos, localização e email excluídos. Guarda apenas conteúdo
em armazenamento privado da app, não encriptado adicionalmente, sem
sincronização. Desactivar elimina conteúdo mediante confirmação;
reutilização, eliminação individual e limpeza total. Não guarda
ficheiros QR ou estilos no histórico. A política local explica o serviço
remoto, o mapa e geocodificação; política jurídica de publicação ainda
deve ser aprovada pelo proprietário.

### Mensagens

Erros HTTP e de ligação convertidos em mensagens de uso comum; mensagens
de excepções inesperadas não são apresentadas ao utilizador. Informação
material de privacidade mantida. Sem logs com conteúdo de QR, localização
ou contactos.

## Ficheiros

Ver MANIFESTO-REFINAMENTO-UX.md incluído. Todos os novos ficheiros e
modificados encontram-se em apps/android/. Sem alteração de AGP, Kotlin,
Gradle, SDK ou dependências Maven. Assets locais com respectivas licenças.

## Aplicar no Windows

Usar apenas ZIP **ou** patch, nunca os dois. Em checkout limpo da branch:

```powershell
git switch feat/android
git pull --ff-only
git rev-parse HEAD
git status --short
git apply --check "C:\caminho\GQR-android-refinamento-ux.patch"
git apply "C:\caminho\GQR-android-refinamento-ux.patch"
git diff --check
```

O SHA deve ser o indicado acima. Se a branch avançou, rever conflitos
antes de aplicar; não substituir trabalho local. Instruções de testes
e resultados reais em GQR-android-refinamento-ux-validacao.md.

## Sugestão de commits atómicos após aprovação

1. feat(android): localização e mapa Leaflet.
2. feat(android): selector de países e contactos, preservação SMS.
3. feat(android): selector de cor e modelos criativos.
4. feat(android): definições DataStore e histórico consentido.
5. test(android): validação de contratos e leituras independentes.
6. docs(android): licenças, instruções e limitações.
