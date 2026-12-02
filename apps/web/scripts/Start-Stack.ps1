
param(
    [int]$WebPort = 9000
)

$ErrorActionPreference = 'Stop'

$Repo = (Resolve-Path (Join-Path $PSScriptRoot '../../..')).Path
$Engine = Join-Path $Repo 'services/qr-engine'
$Gateway = Join-Path $Repo 'services/api-gateway'

# Verificar o Python global.
if (-not (Get-Command python -ErrorAction SilentlyContinue)) {
    throw 'Python nao esta disponivel no PATH.'
}

$EnginePython = (& python -c "import sys; print(sys.executable)").Trim()

if ($LASTEXITCODE -ne 0 -or -not (Test-Path -LiteralPath $EnginePython)) {
    throw 'Nao foi possivel localizar o Python.'
}

# Verificar o Go.
if (-not (Get-Command go -ErrorAction SilentlyContinue)) {
    throw 'Go nao esta disponivel no PATH.'
}

Write-Host "`n=== AMBIENTE ===" -ForegroundColor Cyan

& $EnginePython --version
go version

Write-Host "Python: $EnginePython"

# Verificar as principais dependencias do motor QR.
& $EnginePython -c "import fastapi, uvicorn, segno, PIL"

if ($LASTEXITCODE -ne 0) {
    throw 'Existem dependencias do motor QR em falta.'
}

# Iniciar o motor QR.
Write-Host "`n=== MOTOR QR ===" -ForegroundColor Cyan

Start-Process `
    -FilePath $EnginePython `
    -ArgumentList '-m', 'src.main' `
    -WorkingDirectory $Engine

# Iniciar o Gateway sem credenciais administrativas.
Write-Host "`n=== API GATEWAY ===" -ForegroundColor Cyan

$GatewayCommand = 'Remove-Item Env:FIREBASE_PROJECT_ID,Env:GOOGLE_APPLICATION_CREDENTIALS -ErrorAction SilentlyContinue; go run ./cmd/gateway; if ($LASTEXITCODE -ne 0) { throw "Gateway falhou" }'

Start-Process `
    -FilePath 'powershell.exe' `
    -ArgumentList '-NoProfile', '-NoExit', '-Command', $GatewayCommand `
    -WorkingDirectory $Gateway

# Iniciar o servidor Web.
Write-Host "`n=== WEBSITE ===" -ForegroundColor Cyan
Write-Host "Endereco: http://127.0.0.1:$WebPort/"
Write-Host 'Confirme a prontidao do motor e Gateway.'
Write-Host 'Ctrl+C termina o servidor Web.'

& (Join-Path $PSScriptRoot 'Start-Web.ps1') -Port $WebPort
