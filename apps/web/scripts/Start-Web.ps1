param([int]$Port = 9000, [int]$GatewayPort = 8080)
$ErrorActionPreference = 'Stop'
python (Join-Path $PSScriptRoot 'serve.py') --port $Port --gateway-port $GatewayPort
if ($LASTEXITCODE -ne 0) { throw "Servidor web terminou com código $LASTEXITCODE" }
