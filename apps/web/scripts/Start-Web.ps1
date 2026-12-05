param([int]$Port = 9000, [int]$GatewayPort = 8080, [string]$LanIp)
$ErrorActionPreference = 'Stop'
$WebArgs = @('--port', $Port, '--gateway-port', $GatewayPort)
if ($LanIp) { $WebArgs += @('--lan-ip', $LanIp) }
python (Join-Path $PSScriptRoot 'serve.py') @WebArgs
if ($LASTEXITCODE -ne 0) { throw "Servidor web terminou com código $LASTEXITCODE" }
