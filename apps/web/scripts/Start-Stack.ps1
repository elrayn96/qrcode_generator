param([int]$WebPort = 9000)
$ErrorActionPreference = 'Stop'
$Repo = (Resolve-Path (Join-Path $PSScriptRoot '../../..')).Path
$Engine = Join-Path $Repo 'services/qr-engine'
$Gateway = Join-Path $Repo 'services/api-gateway'
$EnginePython = Join-Path $Engine '.venv/Scripts/python.exe'
if (-not (Test-Path -LiteralPath $EnginePython)) { throw 'Configure primeiro o ambiente virtual do motor conforme README.' }
if (-not (Get-Command go -ErrorAction SilentlyContinue)) { throw 'Go não está disponível.' }
Start-Process -FilePath $EnginePython -ArgumentList '-m','src.main' -WorkingDirectory $Engine
# O processo filho não utiliza as credenciais administrativas do ambiente do proprietário.
$GatewayCommand = 'Remove-Item Env:FIREBASE_PROJECT_ID,Env:GOOGLE_APPLICATION_CREDENTIALS -ErrorAction SilentlyContinue; go run ./cmd/gateway; if ($LASTEXITCODE -ne 0) { throw "Gateway falhou" }'
Start-Process -FilePath 'powershell.exe' -ArgumentList '-NoProfile','-NoExit','-Command', $GatewayCommand -WorkingDirectory $Gateway
Write-Host 'Confirme a prontidão do motor e Gateway nas respectivas janelas. Ctrl+C termina o servidor web.'
& (Join-Path $PSScriptRoot 'Start-Web.ps1') -Port $WebPort
