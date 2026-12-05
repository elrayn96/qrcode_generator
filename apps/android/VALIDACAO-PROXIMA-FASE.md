# Gen QR Android — evolução da fase 7

## Base e âmbito

Branch de origem: feat/android; SHA exacto:
`4934be76329309ce2f47f06c8910974dcd8c51e6`.
O remoto contém a entrega anterior e a sua integração Link/Texto. Foi usada
uma cópia separada dessa revisão, sem substituir o trabalho local existente.
Não houve commit, push, merge nem deployment. Website, portal, Gateway e
motor não foram alterados. Documentação consultada: arquitectura, API,
directrizes, sistema de design, contratos QR/personalização/administração e
implementação canonical/router do Gateway.

## Implementado (código, ainda por validar em Android)

- Marca: referências fornecidas preservadas como PNG, derivados transparentes
  aproximados, símbolo oficial no cabeçalho sem redesenhar o Início, ícone
  adaptativo com foreground/background, recurso monocromático v33 e fallback.
  A vectorização definitiva foi adiada para evitar alterar gradientes e
  contornos; os PNG não são apresentados como SVG. Consultar assets/brand/genqr.
- Navegação de cinco destinos, efeito circular e animação anterior preservados.
- Editor: todos os oito tipos ligados ao ViewModel e ao Gateway; campos
  opcionais omitidos, Wi-Fi aberto sem password, coordenadas numéricas,
  password mascarada com eye/eye-off. Os rascunhos ficam em memória.
- Personalização: módulos (cor HEX e HSV, forma square/rounded/dots), cor do
  fundo, margem 4–32, tamanho 128–2048, correcção L/M/Q/H, reposição.
  Alterações percorrem o debounce e a invalidação anteriores.
- POST /v1/qr/preview (PNG até 384 px) e /v1/qr/generate (PNG/SVG conforme
  tamanho escolhido). Conserva cliente OkHttp, validação MIME/estrutura e SAF
  com releitura byte a byte, sem segundo motor local.
- Modelos: GET /v1/templates, miniaturas reais do texto fictício Gen QR por
  preview, estados de carregamento, vazio e erro, aplicação ao editor. Apenas
  estilos representáveis pelos controlos actuais entram no catálogo.
- Perfil: tema claro/escuro/sistema, informação de idioma português,
  privacidade e versão. Sem autenticação fictícia.

## Pendências

Histórico opcional com consentimento, reutilização e eliminação; não se
persiste conteúdo actualmente. Gradientes, olhos independentes, logótipo dentro
do QR, moldura, opções de idioma efectivas e SVG de marca fiel. Modelos, oito
tipos, QR exportado, interface e launcher exigem testes reais. Não usar QR
de demonstração como substituto de geração. Evitar enviar dados sensíveis
por HTTP; usar dados fictícios no teste Debug.

## Testes

- Gradle: tentativa conjunta `bash ./gradlew :app:assembleDebug
  :app:testDebugUnitTest :app:lintDebug --offline --console=plain`; bloqueada
  no bootstrap de Gradle 9.3.1 (Network is unreachable).
- Sem SDK Android, ADB ou dispositivo neste executor. Nenhum teste Kotlin,
  MockWebServer, instrumentado ou Gateway real foi executado.
- Testes novos: oito tipos, Wi-Fi sem password, coordenadas numéricas,
  estilo, catálogo real e visibilidade de password; preservam os testes
  anteriores de rede, cancelamento, exportação estrutural e navegação.
- Verificação estática: 33 XML bem formados, 26 referências drawable
  resolvidas, 8 PNG novos verificados por Pillow; git diff --check aprovado.
  Inspecção do símbolo reduzido confirmada visualmente no executor,
  não no launcher físico.
- Patch binário verificado com `git apply --check` e aplicado numa cópia
  limpa do SHA base; integridade ZIP verificada com `unzip -t`.

## Instalar e validar no Windows

Aplicar o patch OU extrair o ZIP incremental na raiz do repo sobre o SHA
indicado; comparar primeiro com alterações locais. Iniciar os serviços em
terminais separados, com dependências já instaladas:

```powershell
cd services/qr-engine
python -m src.main
```

```powershell
cd services/api-gateway
go run ./cmd/gateway
```

Em apps/android:

```powershell
adb devices -l
adb reverse tcp:8080 tcp:8080
.\gradlew.bat :app:assembleDebug --offline --console=plain
.\gradlew.bat :app:testDebugUnitTest --offline --console=plain
.\gradlew.bat :app:lintDebug --offline --console=plain
.\gradlew.bat :app:installDebug --offline --console=plain
adb shell am start -n mz.gqr.android/.MainActivity
.\gradlew.bat :app:connectedDebugAndroidTest --offline --console=plain
```

ADB reverse encaminha o loopback do telefone para o computador. Para LAN,
consultar VALIDACAO-FASE7-EDITOR.md: propriedade gqrGatewayUrl, endereço
privado exacto e autorização Debug de cleartext. Release mantém HTTPS.

Validar: ícone normal e temático, header em ambos os temas, cinco destinos
e animação; Link/Texto e seis tipos adicionais com dados fictícios, alternar
visibilidade Wi-Fi sem alterar conteúdo, rede aberta, alterar estilo HSV/HEX,
testar erro de rede e edição rápida, abrir galeria e aplicar estilo,
guardar PNG/SVG, abrir os ficheiros e ler os QR por leitor independente,
confirmar conteúdo exacto, confirmar ausência de cortes no Galaxy A06.

## Sugestões de commits após aprovação

1. assets: integrar referências de marca e launcher adaptativo.
2. feat(android): acrescentar tipos e controlos básicos de personalização.
3. feat(android): catálogo de modelos e informações do perfil.
4. test(android): cobertura de formulários e contratos; documentação.

Recursos de marca fornecidos pelo proprietário; ícones eye-off e reset
desenhados para o projecto. Sem novas dependências Android.
O manifesto do pacote enumera os caminhos alterados.
