# UX V4 — Validação e protocolo de aceitação

Base: 0420125d7a7f7830085dd19ffa735518edf7d6bf (feat/android).

## Execução

Tentativa real de Gradle no executor Linux:

`bash apps/android/gradlew -p apps/android :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:connectedDebugAndroidTest --console=plain`

Resultado: bloqueado antes de compilar, durante download Gradle 9.3.1 (java.net.SocketException: Network is unreachable). SDK/ADB/dispositivo indisponíveis. Portanto nenhuma compilação, teste unitário, lint, instrumentação, integração Gateway, screenshot ou leitura QR real desta V4 foi aprovada. Os testes UxV4Test foram adicionados e permanecem por executar.

## Windows — aplicar apenas um pacote

```powershell
git status --short
git branch --show-current
git rev-parse HEAD
git apply --check C:\caminho\GQR-android-ux-v4.patch
git apply C:\caminho\GQR-android-ux-v4.patch
```

Alternativamente, inspeccionar o ZIP e copiar os ficheiros relativos à raiz (não aplicar também o patch). Se SHA diferente ou alterações locais sobrepostas, parar e resolver conflitos manualmente.

```powershell
Set-Location apps/android
.\gradlew.bat :app:assembleDebug --console=plain
.\gradlew.bat :app:testDebugUnitTest --console=plain
.\gradlew.bat :app:lintDebug --console=plain
adb devices -l
.\gradlew.bat :app:installDebug --console=plain
adb shell am start -n mz.gqr.android/.MainActivity
.\gradlew.bat :app:connectedDebugAndroidTest --console=plain
adb logcat -s GqrMap GqrPerf
```

Usar Gateway e motor reais da V3, endereço LAN configurado como anteriormente, sem expor serviços publicamente. O primeiro download de novas dependências requer Internet.

## Roteiro físico pendente (todos)

1. Picker: PNG transparente, JPEG, acima de 512 KiB, acima de 2048 px, inválido, cancelar, substituir, remover e marca original. Confirmar leitura real de QR com cada logótipo e margem.
2. Preview: scroll até último controlo, teclado aberto/fechado, rotação, expansão, mudanças rápidas e ausência de rede. Confirmar que dados antigos nunca são apresentados como actuais.
3. Gradiente: 2, 3, 8 cores; impedir 9; editar/reordenar/remover; alternar sólido e preservar lista. Confirmar renderização linear/radial.
4. Mapa: abrir, verificar estilo e tiles, atribuição, pesquisa, sugestão, arrastar/tocar, localização autorizada/recusada, confirmação/cancelamento. Testar coordenadas manuais sem Internet. Capturar Logcat GqrMap e screenshot real. Para diagnosticar a V3, reproduzir numa instalação separada e recolher console WebView, dimensões e estado de rede; não concluir causa apenas por ausência de tiles.
5. Telefone/SMS: MZ e PT, nacionais/internacionais, país partilhado, inválidos, curtos, contactos sem número, cancelar. Descodificar SMS independentemente e comparar leitores preservando mensagem.
6. Email: positivos/negativos, assunto e corpo preservados; geração impedida quando inválido.
7. Wi-Fi: visibilidade, rede aberta, protegida, ausência de ligação Internet, permissão/location desactivada, SSID redigido. Nunca preencher senha automaticamente.
8. Histórico: reutilizar QR grande e pequeno; medir 10 repetições em V3 e V4 nas mesmas condições, mediana e P95, toque a editor visível e preview concluído. Verificar identidade e ficheiros associados.
9. Regressão: oito tipos, links, modelos, molduras, PNG/SVG, MediaStore, partilha, histórico e consentimento, temas, preferências, navegação e memória limitada.
10. Capturar screenshots reais de cada ecrã solicitado, claro/escuro, no Galaxy A06. Não há screenshots V4 neste pacote.

Critério de encerramento: todos os testes críticos cumpridos; mapa demonstrado em dispositivo; erros e regressões resolvidos ou formalmente aceites. Esta entrega permanece candidata não validada.
