# Fase 7 — Navegação animada e editor inicial

## Base e manifesto

Branch `feat/android`, HEAD remoto confirmado: `81e6698f045ae11c0239b0d291892491c1522f0e`.
O ZIP anterior `GQR-android-interface.zip` foi inspeccionado e a sua implementação
local preservada. Este pacote inclui também os ficheiros dessa entrega necessários
para aplicar directamente sobre a base remota; não é um diff exclusivamente incremental.
Não sobrescrever alterações locais posteriores sem comparar os ficheiros.
Nenhum commit, push ou merge efectuado.

## Implementação

- Cinco destinos, círculos de 50 dp nos itens normais, escala de 1,10 e transição
  Compose de 220 ms. Criar permanece roxo, com anel animado quando activo.
  Área reservada de 60 dp; células de largura igual e altura mínima 84 dp.
  Sem bibliotecas de animação adicionais. A escala de duração é a do Compose/Android.
- Início aprovado preservado; tipografia Open Sans, tema claro/escuro/sistema.
- Editor: oito tipos representados; Link e Texto implementados, seis restantes
  explicitamente indisponíveis. Rascunhos por tipo em memória no ViewModel.
- `QrInput`: validação, mapeamento `url`/`text`, payload JSON conforme
  `packages/api-contracts/schemas/qr.yaml` e `personalizacao.yaml`.
- `HttpQrGateway`: OkHttp, POST `/v1/qr/preview` e `/v1/qr/generate`,
  Content-Type application/json e Accept de acordo com o formato; sem chave,
  pois o contrato e o servidor permitem acesso anónimo. Não incorpora credenciais.
  Timeouts, cancelamento da chamada, sem seguir redireccionamentos; mensagens
  para 400/401/403/413/415/422/429/503/504, MIME esperado e limite de 32 MiB.
- Preview PNG 384 px, margem 4 e correcção M; debounce 450 ms, cancelamento
  e revisão monotónica para rejeitar resultados antigos. Imagem anterior removida
  imediatamente quando os dados mudam. Decodificação do PNG fora da UI.
- Exportação PNG/SVG 1024 px, verificação de estrutura PNG (chunks, CRC,
  dimensões) ou raiz XML SVG. Storage Access Framework com MIME específico,
  nome gen-qr.png ou gen-qr.svg; releitura e comparação byte a byte após gravar.
  Partilha do URI do documento verificado, sem permissões amplas de armazenamento.
- Configuração por propriedade Gradle; HTTPS obrigatório no Release.
  HTTP apenas Debug, para loopback/IP privado e domínio permitido pela política
  de rede dessa variante. Não há integração Firebase/chaves administrativas.

## Ficheiros principais

| Caminho relativo a apps/android | Alteração |
|---|---|
| app/build.gradle.kts | BuildConfig GATEWAY_URL, versões preservadas |
| app/src/debug/AndroidManifest.xml e res/xml/ | Política de rede Debug |
| app/src/main/java/mz/gqr/android/core/navigation/GqrNavigation.kt | Navegação animada, ligação ao editor |
| app/src/main/java/mz/gqr/android/core/designsystem/GqrTheme.kt | Token de texto sobre fundo branco do QR |
| app/src/main/java/mz/gqr/android/domain/model/QrInput.kt | Tipo, formato, validação e payload |
| app/src/main/java/mz/gqr/android/data/remote/QrGateway.kt | Cliente e validação de imagem |
| app/src/main/java/mz/gqr/android/feature/editor/ | ViewModel, StateFlow, UI e SAF |
| app/src/main/res/drawable/ | 13 vectores adicionais (24 no total) |
| app/src/test/java/mz/gqr/android/ | Testes de modelo, rede simulada, ViewModel |
| app/src/androidTest/java/mz/gqr/android/InterfaceInicialTest.kt | Navegação, tema, tipo pendente |
| README.md | Estado actualizado |

Inclui os ficheiros originais de tema, Início, MainActivity, fontes, vectores
e respectivas licenças da entrega precedente. Consultar listagem do ZIP.

## Testes e resultados

| Verificação | Resultado |
|---|---|
| git diff --check | Aprovado |
| XML bem formado, todos os recursos R.drawable referenciados existem | Aprovado, 28 XML, 24 vectores, 23 referenciados |
| Integridade do ZIP anterior | Aprovada |
| assembleDebug / testDebugUnitTest / lintDebug | Tentativa conjunta bloqueada no bootstrap do Gradle Wrapper |
| MockWebServer e testes de validação/concorrência | Criados, não executados |
| Testes instrumentados | Criados/actualizados, não executados |
| Gateway/motor real, leitura do QR, exportação SAF | Não executados |
| Aprovação física/animação no Samsung | Pendente |

Comando tentado no Linux: `bash ./gradlew :app:assembleDebug --offline
:app:testDebugUnitTest :app:lintDebug --console=plain`. O Wrapper tentou obter
Gradle 9.3.1 mas a rede não estava acessível (SocketException: Network is
unreachable). Não há distribuição em cache, Android SDK/ADB disponível,
nem Go compatível com o Gateway e Segno do motor. Não foram modificadas versões
de dependências nem simulados resultados de compilação. O código Kotlin
e os testes ainda necessitam de compilação real.

## Gateway no computador (Windows)

Em terminais separados, com dependências previamente instaladas:

```powershell
cd services/qr-engine
python -m src.main
```

```powershell
cd services/api-gateway
go run ./cmd/gateway
```

O Gateway por defeito escuta em 127.0.0.1:8080 no PC.
Não abrir portas para a Internet. Para o Samsung conectado por USB, **preferir
ADB reverse**, que mantém o Gateway no loopback do PC e dispensa exposição LAN:

```powershell
adb devices -l
adb reverse tcp:8080 tcp:8080
```

O Debug usa `http://127.0.0.1:8080` por defeito; aqui o endereço só funciona
devido ao túnel ADB. Para testar numa LAN de confiança, obter o IP privado do
PC (ipconfig), definir API_HOST para esse IP antes de iniciar o Gateway,
permitir apenas essa ligação na firewall de rede privada. Adicionar o IP
exacto à secção domain-config em
`app/src/debug/res/xml/gqr_debug_network_security.xml` e compilar com:

```powershell
.\gradlew.bat :app:installDebug --offline --console=plain "-PgqrGatewayUrl=http://192.168.1.25:8080"
```

Substituir o IP de exemplo pelo real. Para HTTPS não é necessária a autorização
de cleartext; o certificado deve ser confiável pelo Android. Release não tem
endereço predefinido, não permite HTTP e deve ser compilado com
`-PgqrGatewayUrl=https://<host-real>`. Não incluir chaves ou tokens no APK.

## Compilação e instalação

A partir de apps/android, usando o ambiente já preparado do utilizador:

```powershell
.\gradlew.bat :app:assembleDebug --offline --console=plain
.\gradlew.bat :app:testDebugUnitTest --offline --console=plain
.\gradlew.bat :app:lintDebug --offline --console=plain
adb devices -l
adb reverse tcp:8080 tcp:8080
.\gradlew.bat :app:installDebug --offline --console=plain
adb shell am start -n mz.gqr.android/.MainActivity
.\gradlew.bat :app:connectedDebugAndroidTest --offline --console=plain
```

## Validação funcional física

1. Navegar nos cinco destinos, em ambos os temas; confirmar círculos, escala,
   anel Criar, larguras estáveis e legibilidade. Verificar também com escalas
   de animação do Android a zero e texto ampliado.
2. Em Criar escolher Link, preencher `https://example.com`; esperar preview.
   Alterar rapidamente o valor; conferir que o QR antigo desaparece.
3. Introduzir link inválido, confirmar erro e ausência de preview; experimentar
   Texto com acentos e quebras de linha.
4. Desligar a ligação ao Gateway e confirmar erro; restabelecer e actualizar.
5. Seleccionar PNG, esperar geração, tocar Guardar PNG e escolher pasta.
   Repetir SVG. Confirmar estado guardado/verificado e abrir ficheiros
   numa aplicação compatível. Ler o QR de cada ficheiro com outro leitor
   e confirmar correspondência exacta ao conteúdo original.
6. Confirmar que, após alterar os dados, a exportação anterior deixa de estar
   disponível para guardar como se fosse a nova. Partilha de ficheiro previamente
   guardado permanece identificada como tal.
7. Confirmar que Wi-Fi e restantes tipos pendentes não enviam pedidos.

## Pendências e licenças

Seis tipos adicionais, modelos GET /v1/templates, histórico, autenticação,
personalização avançada, testes reais, ajustes visuais após avaliação e
validação de leitura dos ficheiros. Tamanho e correcção são valores fixos
suportados pelo contrato nesta iteração; nenhuma opção não validada é apresentada.
Vectores novos e anteriores desenhados para o projecto, sem recurso externo.
Open Sans da entrega anterior, licença Apache 2.0 e aviso em
`app/src/main/assets/licenses/`. Sem novas dependências.
