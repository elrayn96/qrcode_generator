# Validação Android UX V3

Base: feat/android `e6cc99e1a7c9c06f1fc165f1d17043d80c21616b`.

## Executado

| Verificação | Resultado |
|---|---|
| Integridade do ZIP anterior | Aprovada |
| Aplicação do patch anterior | Aprovada em worktree limpa |
| git diff --check | Aprovado |
| Parse XML / referências drawable | 33 XML, 26 referências resolvidas |
| node --check map.js / leaflet.js | Aprovado |
| Simulação JS do Leaflet | Resize, toque e rejeição de coordenadas inválidas aprovados |
| Gradle assembleDebug/testDebugUnitTest/lintDebug/connectedDebugAndroidTest | Bloqueados no bootstrap |
| SDK/ADB/dispositivo | Indisponíveis |
| Gateway + motor | Não executados |
| Screenshots e QA visual Android | Não executados |

Execução conjunta do Wrapper:
`bash apps/android/gradlew -p apps/android :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:connectedDebugAndroidTest --offline --console=plain`.
Falhou ao obter Gradle 9.3.1 de services.gradle.org com
`java.net.SocketException: Network is unreachable`. Não há
distribuição em cache nem SDK/ADB disponível. Nenhum teste Kotlin
foi executado; não há certificação de compilação ou UI.

## Testes adicionados/preservados

- UxV3Test: links inferidos, IDN, URLs perigososas/locais, portas,
  gradientes radiais e três cores, olhos independentes e moldura.
- MediaStoreExportTest: fixture PNG/SVG, MIME, releitura byte a byte e
  remoção somente dos ficheiros de teste (API 29+).
- LocalPreferencesTest: dois formatos no mesmo UUID e QR distinto
  com igual conteúdo, exclusão Wi-Fi, limpeza.
- RealGatewaySmsTest: opt-in, descodificação independente do SMS e
  modelo com gradiente/logótipo, da entrega anterior.
- Testes anteriores de oito tipos, autorização de histórico, mapa,
  telefone, cancelamento e navegação.

## Windows / Galaxy A06

Com Gateway e motor já iniciados no PC:

```powershell
cd apps/android
adb devices -l
adb reverse tcp:8080 tcp:8080
.\gradlew.bat :app:assembleDebug --offline --console=plain
.\gradlew.bat :app:testDebugUnitTest --offline --console=plain
.\gradlew.bat :app:lintDebug --offline --console=plain
.\gradlew.bat :app:installDebug --offline --console=plain
adb shell am start -n mz.gqr.android/.MainActivity
.\gradlew.bat :app:connectedDebugAndroidTest --offline --console=plain
.\gradlew.bat :app:connectedDebugAndroidTest --offline --console=plain "-Pandroid.testInstrumentationRunnerArguments.gqrRealGateway=true"
```

Checklist pendente: mapa com rede, abrir/fechar e rodar, teclado,
pesquisa, toque, zoom, permissão recusada e localização actual;
contactos múltiplos e cancelamento; SMS com acentos e quebra de linha
em vários leitores; links sem esquema; oito tipos; PNG/SVG visíveis
no destino correcto, falta de espaço, nome único, partilhar e abrir;
histórico opt-in, dois formatos e resoluções unidos, Novo separado,
reutilização e eliminação individual; gradientes/logo/moldura e
leitura externa; ambos os temas, acessibilidade, capturas reais de
Home, editor, mapa, modelos, histórico, perfil.
