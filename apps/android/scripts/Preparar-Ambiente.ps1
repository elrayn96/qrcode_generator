[CmdletBinding()]
param(
    [switch]$ApenasWrapper,
    [switch]$Offline
)

$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'

if ($ApenasWrapper -and $Offline) {
    throw 'Escolhe ApenasWrapper ou Offline.'
}

$root = Split-Path -Parent $PSScriptRoot

Push-Location $root

try {
    Write-Host "`n=== JAVA 25 ===" -ForegroundColor Cyan

    $candidatos = @(
        $env:JAVA_HOME,
        "$env:ProgramFiles\Android\Android Studio\jbr",
        "$env:LOCALAPPDATA\Programs\Android Studio\jbr"
    )

    $jdk = $null

    foreach ($candidato in $candidatos) {
        if (-not $candidato) {
            continue
        }

        $javaExe = Join-Path $candidato 'bin\java.exe'

        if (-not (Test-Path $javaExe)) {
            continue
        }

        $versao = & $javaExe --version |
            Out-String

        if ($versao -match '25(\.|\s)') {
            $jdk = $candidato
            break
        }
    }

    if (-not $jdk) {
        throw 'JDK 25 nao encontrado.'
    }

    $env:JAVA_HOME = $jdk
    $env:Path = "$jdk\bin;$env:Path"

    & java --version

    if ($LASTEXITCODE -ne 0) {
        throw 'Falha ao executar Java.'
    }

    Write-Host "`n=== GRADLE WRAPPER ===" -ForegroundColor Cyan

    $gradleVersion = '9.3.1'

    $wrapperHash = 'b3a875ddc1f044746e1b1a55f645584505f4a10438c1afea9f15e92a7c42ec13'

    $jar = 'gradle\wrapper\gradle-wrapper.jar'

    $files = @(
        'gradlew',
        'gradlew.bat',
        'gradle/wrapper/gradle-wrapper.jar'
    )

    $actualizar = $false

    foreach ($file in $files) {
        if (-not (Test-Path -LiteralPath $file)) {
            $actualizar = $true
        }
    }

    if (Test-Path $jar) {
        $actual = (
            Get-FileHash $jar -Algorithm SHA256
        ).Hash.ToLowerInvariant()

        if ($actual -ne $wrapperHash) {
            $actualizar = $true
        }
    }

    if ($actualizar -and $Offline) {
        throw 'Wrapper ausente ou desactualizado. Executa primeiro online.'
    }

    if ($actualizar) {
        foreach ($file in $files) {
            $url = "https://raw.githubusercontent.com/gradle/gradle/v$gradleVersion/$file"

            $tmp = "$file.download"

            try {
                Write-Host "A descarregar $file..."

                Invoke-WebRequest `
                    -UseBasicParsing `
                    -Uri $url `
                    -OutFile $tmp

                if ($file.EndsWith('.jar')) {
                    $hash = (
                        Get-FileHash $tmp -Algorithm SHA256
                    ).Hash.ToLowerInvariant()

                    if ($hash -ne $wrapperHash) {
                        throw 'Checksum do Wrapper invalido.'
                    }
                }

                Move-Item `
                    -LiteralPath $tmp `
                    -Destination $file `
                    -Force

            } finally {
                if (Test-Path -LiteralPath $tmp) {
                    Remove-Item -LiteralPath $tmp
                }
            }
        }
    }

    $hash = (
        Get-FileHash $jar -Algorithm SHA256
    ).Hash.ToLowerInvariant()

    if ($hash -ne $wrapperHash) {
        throw 'Checksum final do Wrapper invalido.'
    }

    Write-Host 'Wrapper verificado.' -ForegroundColor Green

    if ($ApenasWrapper) {
        return
    }

    Write-Host "`n=== ANDROID SDK ===" -ForegroundColor Cyan

    $sdk = $env:ANDROID_HOME

    if (-not $sdk) {
        $sdk = $env:ANDROID_SDK_ROOT
    }

    if (-not $sdk) {
        $sdk = Join-Path $env:LOCALAPPDATA 'Android\Sdk'
    }

    if (-not (Test-Path $sdk)) {
        throw "Android SDK nao encontrado: $sdk"
    }

    $componentes = @(
        'platforms\android-36',
        'build-tools\36.0.0',
        'platform-tools'
    )

    foreach ($componente in $componentes) {
        if (-not (Test-Path (Join-Path $sdk $componente))) {
            throw "Componente SDK em falta: $componente"
        }

        Write-Host "OK: $componente" -ForegroundColor Green
    }

    if (-not (Test-Path 'local.properties')) {
        $escaped = $sdk.Replace('\', '/').Replace(':', '\:')

        Set-Content `
            -LiteralPath 'local.properties' `
            -Encoding ASCII `
            -Value "sdk.dir=$escaped"
    }

    Write-Host "`n=== COMPILACAO E TESTES ===" -ForegroundColor Cyan

    $argsGradle = @(
        ':app:assembleDebug',
        ':app:assembleDebugAndroidTest',
        ':app:testDebugUnitTest',
        ':app:lintDebug',
        ':app:assembleRelease',
        '--console=plain',
        '--stacktrace'
    )

    if ($Offline) {
        $argsGradle += '--offline'
    }

    & .\gradlew.bat @argsGradle

    if ($LASTEXITCODE -ne 0) {
        throw "Gradle falhou (codigo $LASTEXITCODE)."
    }

    Write-Host "`nAmbiente Android preparado." -ForegroundColor Green

} finally {
    Pop-Location
}
