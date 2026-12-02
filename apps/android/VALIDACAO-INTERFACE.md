# Reconstrução visual — Início e navegação

Base remota: `feat/android`, commit `81e6698f045ae11c0239b0d291892491c1522f0e`.
Esta revisão contém apenas o bootstrap Android, ao contrário da captura do
Samsung. A integração QR não existe nessa base. O editor abre um rascunho
local de Link/Wi-Fi, sem prometer geração ou exportação. Modelos, Histórico e
Perfil apresentam estados explícitos; Perfil contém preferências de aparência.

## Design

- Cinco destinos com Navigation Compose e botão Criar central circular.
- Vectores XML originais, desenhados para esta aplicação, sem recursos
  externos. O símbolo QR é uma ilustração de marca provisória, não um QR funcional.
- Tokens oficiais dos documentos de design, acrescidos de cores de superfícies
  e recipientes. Roxo de marca fixo para botões de acção e ilustração.
- Open Sans empacotada para evitar a substituição de fonte pelo Samsung;
  aviso e licença Apache 2.0 em assets/licenses.
- Tema inicial do sistema, alternância no cabeçalho e retorno ao automático
  no Perfil. Preferência local persistente.
- Insets do sistema, conteúdo deslocável e cartão adaptável à largura e
  escala de texto. Validação física ainda necessária.

## Verificação

Não houve compilação concluída no executor Linux: a tentativa de
`bash ./gradlew :app:assembleDebug --offline --console=plain` falhou durante
o bootstrap do Wrapper (Gradle 9.3.1 ausente e rede indisponível).
SDK Android e ADB não estão disponíveis. Os testes instrumentados foram
adicionados mas não executados. Não houve commit, push ou merge.

No Windows, a partir de apps/android:

```powershell
.\gradlew.bat :app:assembleDebug --offline --console=plain
.\gradlew.bat :app:testDebugUnitTest --offline --console=plain
adb devices -l
.\gradlew.bat :app:installDebug --offline --console=plain
adb shell am start -n mz.gqr.android/.MainActivity
.\gradlew.bat :app:connectedDebugAndroidTest --offline --console=plain
```

Confirmar visualmente ambos os temas, fonte, cinco destinos, editor,
botão central, navegação de retorno, escala de texto e ausência de cortes.
