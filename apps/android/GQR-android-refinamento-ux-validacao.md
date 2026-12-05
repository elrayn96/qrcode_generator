# Validação — refinamento UX Android

Base feat/android: e6cc99e1a7c9c06f1fc165f1d17043d80c21616b.

## Executado no executor

| Verificação | Resultado |
|---|---|
| git diff --check | Aprovado |
| git apply --check e aplicação do patch binário | Aprovado numa cópia limpa do SHA base |
| unzip -t | Aprovado |
| XML e referências drawable | 33 XML bem formados; 26 referências resolvidas |
| Tabela de indicativos | 245 ISO únicos, códigos válidos, MZ=258 |
| node --check map.js e Leaflet | Aprovado |
| Simulação JS com objecto L de teste | Movimento, toque e rejeição de coordenadas inválidas aprovados; não é teste de WebView real |
| assembleDebug, testDebugUnitTest, lintDebug, connectedDebugAndroidTest | Tentados numa invocação do Wrapper, bloqueados antes de compilar |
| Android SDK/ADB | Indisponíveis |
| Gateway/motor real | Indisponíveis (sem Go compatível e Segno) |
| Samsung Galaxy A06 | Não ligado ao executor |

Mensagem exacta do Wrapper: tentou descarregar
<https://services.gradle.org/distributions/gradle-9.3.1-bin.zip>,
falhou java.net.SocketException: Network is unreachable.
Nenhum teste Kotlin/Android passou neste executor porque não chegou
a executar. Não existe certificação de compilação, UX física ou geração
real nesta entrega.

## Testes adicionados

- UxRefinementTest: normalização de telefone e SMS com Unicode, validação
  de coordenadas e origem local, payload gradiente/olhos/logótipo.
- EditorViewModelTest: edição de número preserva mensagem, preview manual,
  alteração atómica de coordenadas.
- InterfaceInicialTest: cancelamento mapa/cor, navegação e temas prévios.
- LocalPreferencesTest: DataStore isolado em ficheiro temporário,
  persistência e exclusão Wi-Fi do histórico.
- RealGatewaySmsTest: testes opt-in instrumentados que pedem PNG real e
  descodificam SMS exacto e gradiente/logótipo com ZXing.

## Comandos Windows

Com Gateway e motor já iniciados, em apps/android:

```powershell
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

O último comando activa os testes reais do Gateway. Requer USB/ADB reverse
e serviços no PC. Não usar dados reais/sensíveis no teste.

## Checklist físico Samsung (pendente)

1. Início, cinco destinos, animação, selecção e contrastes em ambos temas.
2. Localização: coordenadas negativas, cancelar preserva anteriores,
   mapa arrastável e pinch zoom, toque, pesquisa de lugar, endereço,
   confirmação, localização actual com autorização, recusa e GPS
   desligado; desligar Internet e verificar alternativa manual.
3. Telefone/SMS: selector país, pesquisa MZ/258, número internacional,
   local/especial, inválido, contacto com vários números, cancelar,
   ausência de contactos, manter mensagem ao alterar o número.
4. SMS: gerar PNG e executar RealGatewaySmsTest. Abrir com scanner Samsung,
   outro leitor independente e aplicação SMS; comparar mensagem completa.
5. Cor: abrir swatch, arrastar HSV, HEX inválido, paleta, cancelar/aplicar,
   verificar resultado e ausência de cortes com teclado.
6. Modelos: procurar e filtrar, scroll, sem rede/retry, aplicar modelo,
   verificar conteúdo preservado, exportar e ler cada estilo, principalmente
   gradientes e logótipos. Confirmar SVG e PNG.
7. Perfil: alterar tema, formato, tamanho, auto-preview; encerrar/reabrir,
   confirmar persistência. Activar histórico, guardar texto/link fictício,
   confirmar reutilização, apagar entrada e desactivar/limpar. Confirmar
   que tipos sensíveis não podem ser adicionados.
8. Repetir geração/exportação dos oito tipos, erros de rede e limites de
   dados; rotação, teclado e fontes ampliadas.
