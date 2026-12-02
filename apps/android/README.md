# Gen QR — Android

Aplicação nativa Kotlin/Jetpack Compose. A iteração do editor acrescenta navegação animada, pré-visualização Link/Texto e exportação PNG/SVG pelo Gateway; a validação física permanece pendente. Modelos, histórico, autenticação e personalização avançada não estão implementados.

Para instalar sem Android Studio e configurar o Gateway, consulta [VALIDACAO-FASE7-EDITOR.md](VALIDACAO-FASE7-EDITOR.md).

## Preparação Windows

Instalar Android Studio compatível com AGP 8.13 (Otter 2025.2.1 ou posterior compatível), JDK 17 ou JBR 21, SDK Platform 36, Build Tools 35.0.0, Platform-Tools. Emulador e imagem API 36 Google APIs x86_64 apenas se necessário. Sem NDK/CMake. Se houver SDK noutro local, configurar ANDROID_HOME ou `local.properties` localmente. Usar a mesma JDK e GRADLE_USER_HOME na IDE e terminal.

A partir da pasta `apps/android`, com Internet:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\Preparar-Ambiente.ps1
```

O script instala os três ficheiros oficiais do Wrapper 8.13 ausentes, verifica o SHA-256 do JAR, e executa assembleDebug, assembleDebugAndroidTest, testDebugUnitTest, lintDebug e assembleRelease. A distribuição Gradle é validada pelo Wrapper. Abrir `apps/android` (pasta com `settings.gradle.kts`) no Android Studio e sincronizar. Não aceitar actualizações automáticas de dependências nesta etapa.

Confirmar a cache depois, idealmente sem ligação à Internet:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\Preparar-Ambiente.ps1 -Offline
```

Antes de ficar offline, instalar imagem de emulador se pretendida e executar uma vez a aplicação. Testes instrumentados requerem dispositivo:

```powershell
.\gradlew.bat :app:connectedDebugAndroidTest --offline
```

A compilação offline não garante que futuras bibliotecas ou ferramentas estejam em cache. A geração QR futura depende do Gateway, que pode funcionar localmente. Sem credenciais privadas ou Firebase Admin no APK. HTTPS obrigatório em produção; configurar acesso local de desenvolvimento de forma isolada numa etapa posterior.

## Versões e validação

Versões fixas no Gradle. Identificador `mz.gqr.android` proposto e reversível antes da publicação. API mínima 23, compile/target 36. O ambiente de entrega não possui Android SDK/Gradle e a compilação deve ser confirmada no Windows. O APK release desta base não está assinado.

Referências: [AGP 8.13](https://developer.android.com/build/releases/agp-8-13-0-release-notes), [Gradle checksums](https://gradle.org/release-checksums/), [Compose BOM](https://developer.android.com/develop/ui/compose/bom).
