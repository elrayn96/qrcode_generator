# Start-GQR.ps1
# Inicia o QR Engine e o API Gateway para desenvolvimento Android.

param(
    [switch]$AdbReverse
)

$ErrorActionPreference = 'Stop'

$Repo = $PSScriptRoot
$EngineDir = Join-Path $Repo 'services\qr-engine'
$GatewayDir = Join-Path $Repo 'services\api-gateway'

function Test-Listening {
    param([int]$Port)

    return [bool](Get-NetTCPConnection `
        -LocalAddress '127.0.0.1' `
        -LocalPort $Port `
        -State Listen `
        -ErrorAction SilentlyContinue)
}

function Wait-Listening {
    param(
        [int]$Port,
        [int]$TimeoutSeconds = 60
    )

    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)

    while ((Get-Date) -lt $deadline) {
        if (Test-Listening $Port) {
            return $true
        }

        Start-Sleep -Seconds 1
    }

    return $false
}

function Start-ServiceWindow {
    param(
        [string]$Title,
        [string]$Directory,
        [string]$Command
    )

    # EncodedCommand evita problemas com aspas e caminhos com espacos.
    $script = @"
`$Host.UI.RawUI.WindowTitle = '$Title'
Set-Location -LiteralPath '$($Directory.Replace("'", "''"))'
`$ErrorActionPreference = 'Stop'
$Command
if (`$LASTEXITCODE -ne 0) {
    Write-Host 'O processo terminou com erro.' -ForegroundColor Red
}
"@

    $encoded = [Convert]::ToBase64String(
        [Text.Encoding]::Unicode.GetBytes($script)
    )

    Start-Process `
        -FilePath 'powershell.exe' `
        -ArgumentList @(
            '-NoProfile',
            '-NoExit',
            '-EncodedCommand',
            $encoded
        ) | Out-Null
}

Write-Host ''
Write-Host '====================================' -ForegroundColor Cyan
Write-Host '       GEN QR - BACKEND ANDROID     ' -ForegroundColor Cyan
Write-Host '====================================' -ForegroundColor Cyan

# Validar estrutura do repositorio.
foreach ($dir in @($EngineDir, $GatewayDir)) {
    if (-not (Test-Path -LiteralPath $dir)) {
        throw "Directorio nao encontrado: $dir"
    }
}

# Validar ferramentas.
if (-not (Get-Command python -ErrorAction SilentlyContinue)) {
    throw 'Python nao encontrado no PATH.'
}

if (-not (Get-Command go -ErrorAction SilentlyContinue)) {
    throw 'Go nao encontrado no PATH.'
}

# Resolver Python utilizado pelo projecto.
$PythonExe = (& python -c 'import sys; print(sys.executable)').Trim()

if ($LASTEXITCODE -ne 0 -or -not (Test-Path $PythonExe)) {
    throw 'Nao foi possivel localizar o executavel Python.'
}

# Validar dependencias do motor.
& $PythonExe -c 'import fastapi, uvicorn, segno, PIL'

if ($LASTEXITCODE -ne 0) {
    throw 'Dependencias Python em falta: fastapi, uvicorn, segno ou Pillow.'
}

Write-Host "`n[1/2] QR Engine" -ForegroundColor Yellow

if (Test-Listening 8001) {
    Write-Host 'Porta 8001 ja esta em uso.' -ForegroundColor Yellow
}
else {
    $engineCommand = @"
`$env:QR_ENGINE_HOST = '127.0.0.1'
& '$($PythonExe.Replace("'", "''"))' -m src.main
"@

    Start-ServiceWindow `
        -Title 'Gen QR - QR Engine' `
        -Directory $EngineDir `
        -Command $engineCommand

    if (-not (Wait-Listening -Port 8001 -TimeoutSeconds 45)) {
        throw 'QR Engine nao iniciou na porta 8001. Verifica a janela do motor.'
    }
}

Write-Host 'QR Engine: porta 8001 disponivel.' -ForegroundColor Green

Write-Host "`n[2/2] API Gateway" -ForegroundColor Yellow

if (Test-Listening 8080) {
    Write-Host 'Porta 8080 ja esta em uso.' -ForegroundColor Yellow
}
else {
    $gatewayCommand = @'
Remove-Item Env:FIREBASE_PROJECT_ID,Env:GOOGLE_APPLICATION_CREDENTIALS -ErrorAction SilentlyContinue
$env:API_HOST = '127.0.0.1'
go run ./cmd/gateway
'@

    Start-ServiceWindow `
        -Title 'Gen QR - API Gateway' `
        -Directory $GatewayDir `
        -Command $gatewayCommand

    if (-not (Wait-Listening -Port 8080 -TimeoutSeconds 90)) {
        throw 'Gateway nao iniciou na porta 8080. Verifica a janela do Gateway.'
    }
}

Write-Host 'API Gateway: porta 8080 disponivel.' -ForegroundColor Green

# Verificar endpoints de saude do Gateway.
foreach ($path in @('/healthz', '/readyz')) {
    try {
        $url = "http://127.0.0.1:8080$path"
        $response = Invoke-WebRequest `
            -Uri $url `
            -UseBasicParsing `
            -TimeoutSec 5

        Write-Host "$path : HTTP $($response.StatusCode)" -ForegroundColor Green
    }
    catch {
        Write-Warning "Verificacao $path falhou: $($_.Exception.Message)"
    }
}

# Opcional: encaminhar porta do dispositivo Android via USB.
if ($AdbReverse) {
    if (-not (Get-Command adb -ErrorAction SilentlyContinue)) {
        Write-Warning 'ADB nao encontrado no PATH.'
    }
    else {
        & adb reverse tcp:8080 tcp:8080

        if ($LASTEXITCODE -eq 0) {
            Write-Host 'ADB reverse configurado: tcp:8080.' -ForegroundColor Green
        }
        else {
            Write-Warning 'ADB reverse falhou. Verifica a ligacao USB.'
        }
    }
}

Write-Host ''
Write-Host '====================================' -ForegroundColor Cyan
Write-Host '      SERVICOS INICIADOS' -ForegroundColor Cyan
Write-Host '====================================' -ForegroundColor Cyan
Write-Host 'QR Engine   : http://127.0.0.1:8001'
Write-Host 'API Gateway : http://127.0.0.1:8080'
Write-Host ''
Write-Host 'As janelas dos servicos permanecem abertas.'
Write-Host 'Para terminar, usa Ctrl+C nas respectivas janelas.'