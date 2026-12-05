# Gen QR — Android

Aplicação nativa Kotlin, Jetpack Compose e Material 3 para criação e
personalização de códigos QR estáticos através do API Gateway e QR Engine.

## Gen QR Android v1.0 — Estado da versão

Primeira versão funcional em estabilização, **não publicada**.
Versão técnica actual: `versionName = "0.1.0"`, `versionCode = 1`.
O nome v1.0 identifica o marco de produto; passar para `versionName = "1.0.0"`
e aumentar o código de versão quando necessário depende da aprovação do proprietário.

| Área | Implementado no código | Evidência de validação |
|---|---|---|
| Criação | Link, Texto, Wi-Fi, Telefone, SMS, Email, Contacto vCard, Localização | Formulários e contratos presentes; regressão integral pendente |
| Personalização | Cores sólidas, HEX/HSV/RGB, gradientes linear/radial de 2–8 cores, módulos, olhos, fundo, margem, resolução, correcção | Implementado; descodificação por estilo pendente |
| Logótipos | Gen QR e PNG/JPEG próprio, tamanho, margem inteira, substituição/remoção | Regressão V4.1 pendente |
| Modelos | Catálogo e miniaturas reais do serviço | Validação integral pendente |
| Preview | Persistente, expansível, debounce, cancelamento, erros | QA V4.1 pendente |
| Contactos | Selector nativo e libphonenumber em telefone, SMS e contacto | Teste físico V4.1 pendente |
| Localização | MapLibre/OpenFreeMap, pesquisa, posição autorizada, coordenadas manuais | Mapa confirmado no Galaxy A06 (V4) |
| Wi-Fi | SSID e segurança quando disponíveis/autorizados; senha manual | Estados e ícone V4.1 pendentes |
| Exportação | PNG/SVG, MediaStore desde API 29; selector de ficheiros nas anteriores; partilha | Regressão física pendente |
| Histórico | Local, opcional, apenas Link/Texto adicionados com consentimento; exportações associadas, reutilização/eliminação | Regressão e desempenho pendentes |
| Preferências | Tema claro/escuro/sistema, formato, tamanho, preview automático, privacidade | Testes instrumentados presentes |

Navegação Início, Modelos, Criar, Histórico e Perfil. Português é o idioma
disponível; não existe autenticação fictícia nem sincronização do histórico.

### Evidências e pendências

- V4: logs Windows comunicados pelo proprietário confirmam
  `assembleDebug`, `testDebugUnitTest` e instalação no Galaxy A06.
  O `lintDebug` falhou com dois erros e 29 avisos; a V4.1 corrigiu as
  chamadas de recurso drawable identificadas, mas falta nova execução.
- V4.1: código e testes presentes na branch. Não atribuir à revisão
  actual os resultados da V4; confirmar compilação, unitários, Lint,
  instrumentação e geração real.
- CI: execução de documentação no SHA `96b19ad` falhou por 16 ocorrências
  MD034. As referências foram formatadas; workflow Android proposto
  com build Debug, unitários, Lint e compilação do APK de instrumentação.
  Nova execução remota pendente.
- Não houve publicação na Google Play, release, tag ou deployment.

## Limitações conhecidas

- Geração requer acesso ao Gateway configurado. Mapa requer Internet
  para tiles OpenFreeMap; pesquisa depende do Geocoder Android.
- Android não fornece a palavra-passe Wi-Fi guardada por API pública;
  introduzir manualmente. Dados sensíveis não entram no histórico.
- Logótipo requer correcção H; margem em módulos inteiros (contrato 0–4,
  interface 0/1), não decimal. Capacidade e leitura dependem do conteúdo,
  correcção, dimensão e estilo. Confirmar leitura antes de partilhar.
- Guardar SVG não garante apresentação na Galeria. Histórico não é
  cópia de segurança. APK release não assinado.

## Ambiente de desenvolvimento

| Componente | Configuração |
|---|---|
| JDK | 25 (script Windows e CI proposto); AGP requer pelo menos 17 |
| Gradle Wrapper | 9.3.1, distribuição e JAR verificados |
| Android Gradle Plugin | 9.1.1 |
| Kotlin / KSP | Plugins Kotlin 2.2.21; KSP 2.3.4; Kotlin integrado no AGP |
| Android SDK | Platform 36, Build Tools 36.0.0, Platform-Tools |
| Android suportado | minSdk 23, targetSdk 36, compileSdk 36 |
| Application ID | `mz.gqr.android` |
| Bibliotecas | Compose BOM 2025.10.01, MapLibre 11.8.0, libphonenumber 9.0.45 |

Instalar Android Studio compatível com AGP 9.1.1, ou SDK Command-line
Tools e JDK 25 sem IDE. Configurar `JAVA_HOME`, `ANDROID_HOME` e
Platform-Tools no PATH; `local.properties` local se necessário.
Abrir `apps/android` no Android Studio. Não aceitar upgrades automáticos.
Instalar componentes no SDK Manager e aceitar licenças; emulador opcional.

Na raiz do repositório, em PowerShell:

```powershell
Set-Location apps/android
java --version
.\gradlew.bat --version
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\Preparar-Ambiente.ps1
```

O script existente verifica JDK 25, Wrapper e SDK; compila Debug e
Release, APK de instrumentação, executa unitários e Lint. Preparar a
cache online; depois usar `-Offline` ou `--offline` no Gradle.

## Gateway e QR Engine locais

Requisitos: Go 1.27.4, Python 3.15 e dependências bloqueadas.
Consultar [QR Engine](../../services/qr-engine/README.md) e
[Gateway](../../services/api-gateway/README.md).

Na raiz:

```powershell
Set-Location services/qr-engine
python -m venv .venv
.\.venv\Scripts\Activate.ps1
python -m pip install -r requirements-dev.txt -c requirements-lock.txt
python -m pip check
Set-Location ../..
.\Start-GQR.ps1
```

O script inicia serviços em loopback: QR Engine 8001 e Gateway 8080,
sem Firebase para desenvolvimento anónimo. Manter janelas abertas.
Confirmar `/healthz` e `/readyz`; não reutilizar portas ocupadas por
serviços desconhecidos.

### Dispositivo físico ligado por USB

Activar depuração USB, autorizar a ligação e executar na raiz:

```powershell
adb devices -l
adb reverse tcp:8080 tcp:8080
adb reverse --list
Set-Location apps/android
.\gradlew.bat :app:installDebug --console=plain
adb shell am start -n mz.gqr.android/.MainActivity
```

Debug usa `http://127.0.0.1:8080` por omissão. A ligação acima encaminha
a porta do dispositivo para o computador. Sem reverse o loopback é o
próprio dispositivo. Para LAN privada, ler
[guia local](VALIDACAO-FASE7-EDITOR.md) e configurar
`-PgqrGatewayUrl=...` antes de compilar, respeitando a política de rede
Debug. Release aceita apenas HTTPS; não incluir segredos no APK.

## Testes

Em `apps/android`:

```powershell
.\gradlew.bat :app:assembleDebug --console=plain
.\gradlew.bat :app:testDebugUnitTest --console=plain
.\gradlew.bat :app:lintDebug --console=plain
.\gradlew.bat :app:assembleDebugAndroidTest --console=plain
```

O runner CI sem emulador executa as quatro tarefas. Para instrumentação,
ligar dispositivo/AVD:

```powershell
.\gradlew.bat :app:connectedDebugAndroidTest --console=plain
```

Com Gateway acessível, integração real opt-in usa ZXing para comparar
conteúdo descodificado, incluindo SMS longos e emails personalizados:

```powershell
.\gradlew.bat :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.gqrRealGateway=true --console=plain
```

Resultados: `app/build/reports/tests/`, `app/build/test-results/`,
`app/build/reports/lint-results-debug.html` e relatório textual Lint.
`assembleDebugAndroidTest` não executa testes instrumentados.

Relatórios históricos: [UX V3](GQR-android-ux-v3-relatorio.md),
[UX V4](GQR-android-ux-v4-relatorio.md),
[validação V4](GQR-android-ux-v4-validacao.md).
Referências a funcionalidades pendentes nesses relatórios são históricas.

Referências oficiais: [AGP 9.1](https://developer.android.com/build/releases/agp-9-1-0-release-notes),
[Gradle checksums](https://gradle.org/release-checksums/),
[Compose BOM](https://developer.android.com/develop/ui/compose/bom).
