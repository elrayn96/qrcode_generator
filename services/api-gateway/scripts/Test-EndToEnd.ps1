param(
    [switch] $Firebase,
    [switch] $OpenImages,
    [switch] $Benchmarks,
    [string] $Destination = (Join-Path ([System.IO.Path]::GetTempPath()) ('gqr-validation-' + [guid]::NewGuid().ToString('N'))),
    [int] $GatewayPort = 18080,
    [int] $EnginePort = 18001
)
$ErrorActionPreference = 'Stop'
$gateway = Split-Path -Parent $PSScriptRoot
$engine = (Resolve-Path (Join-Path $gateway '../qr-engine')).Path
$python = (Get-Command python -ErrorAction Stop).Source
$go = (Get-Command go -ErrorAction Stop).Source
if ($Firebase -and (-not $env:FIREBASE_PROJECT_ID -or -not $env:GQR_TEST_ID_TOKEN)) { throw 'Firebase opt-in requer projecto e ID token de uma conta de teste' }
if (Test-Path -LiteralPath $Destination) { throw 'O destino deve ser novo' }
New-Item -ItemType Directory -Path $Destination | Out-Null
$destination = (Resolve-Path $Destination).Path
$base = "http://127.0.0.1:$GatewayPort"
$engineBase = "http://127.0.0.1:$EnginePort"
$engineProcess = $null; $gatewayProcess = $null
$project = $null; $application = $null; $key = $null
$environment = @{}
foreach ($name in @('API_HOST','API_PORT','QR_ENGINE_HOST','QR_ENGINE_PORT','QR_ENGINE_URL','QR_ENGINE_WORKERS','FIREBASE_PROJECT_ID','APP_ENV','LOG_LEVEL','GQR_E2E_ENGINE_URL')) { $environment[$name] = [Environment]::GetEnvironmentVariable($name, 'Process') }
function Wait-Ready($url, $process) {
    for ($i=0; $i -lt 30; $i++) {
        if ($process.HasExited) { throw 'Serviço terminou antes de estar pronto' }
        try { $r = Invoke-RestMethod -Uri "$url/readyz" -TimeoutSec 2; if ($r.status -eq 'ok') { return } } catch { }
        Start-Sleep -Seconds 1
    }
    throw 'Serviço indisponível'
}
function Invoke-Admin($method, $resource, $data = $null) {
    $params = @{ Uri="$base$resource"; Method=$method; Headers=@{Authorization=('Bearer '+$env:GQR_TEST_ID_TOKEN)}; TimeoutSec=20 }
    if ($null -ne $data) { $params.ContentType='application/json'; $params.Body=($data | ConvertTo-Json -Depth 20 -Compress) }
    try { Invoke-RestMethod @params } catch { throw "Operação administrativa falhou ($method)" }
}
function Render($name, $format, $style, $preview = $false, $headers = @{}) {
    $body = @{type='text'; data=@{text='ntizoconnect'}; output=@{format=$format;size=512;margin=4}; options=@{errorCorrection='H'}; style=$style} | ConvertTo-Json -Depth 20 -Compress
    $route = if ($preview) { 'preview' } else { 'generate' }
    $file = Join-Path $destination "$name.$format"
    try { $r = Invoke-WebRequest -UseBasicParsing -Uri "$base/v1/qr/$route" -Method Post -ContentType 'application/json' -Body $body -Headers $headers -TimeoutSec 25 -OutFile $file -PassThru }
    catch { throw "Renderização falhou: $name" }
    if ($r.StatusCode -ne 200 -or $r.Headers['Cache-Control'] -ne 'no-store' -or -not $r.Headers['X-Request-ID']) { throw "Cabeçalhos inválidos: $name" }
    $expected = if ($format -eq 'png') { 'image/png' } else { 'image/svg+xml' }
    if (-not ([string]$r.Headers['Content-Type']).StartsWith($expected)) { throw "Content-Type inválido: $name" }
    if ($format -eq 'png') {
        $bytes = [IO.File]::ReadAllBytes($file)
        if ($bytes.Length -lt 8 -or [Convert]::ToBase64String($bytes[0..7]) -ne 'iVBORw0KGgo=') { throw 'PNG inválido' }
    } else { if (-not (Get-Content -LiteralPath $file -Raw).Contains('<svg')) { throw 'SVG inválido' } }
    Write-Host "Validado: $name"
    if ($OpenImages) { Start-Process -FilePath $file | Out-Null }
}
try {
    foreach ($port in @($GatewayPort,$EnginePort)) {
        $probe = New-Object System.Net.Sockets.TcpClient
        try { $probe.Connect('127.0.0.1',$port); throw "Porta $port ocupada" } catch [System.Net.Sockets.SocketException] { } finally { $probe.Dispose() }
    }
    $env:API_HOST='127.0.0.1'; $env:API_PORT=[string]$GatewayPort
    $env:QR_ENGINE_HOST='127.0.0.1'; $env:QR_ENGINE_PORT=[string]$EnginePort
    $env:QR_ENGINE_URL=$engineBase; $env:QR_ENGINE_WORKERS='1'; $env:APP_ENV='development'; $env:LOG_LEVEL='INFO'
    if (-not $Firebase) { Remove-Item Env:FIREBASE_PROJECT_ID -ErrorAction SilentlyContinue }
    $binary = Join-Path $destination 'gateway.exe'
    Push-Location $gateway
    try { & $go build -o $binary ./cmd/gateway; if ($LASTEXITCODE -ne 0) { throw 'Compilação falhou' } } finally { Pop-Location }
    $engineProcess = Start-Process -FilePath $python -ArgumentList @('-m','src.main') -WorkingDirectory $engine -PassThru -RedirectStandardOutput (Join-Path $destination 'engine.stdout.log') -RedirectStandardError (Join-Path $destination 'engine.stderr.log')
    Wait-Ready $engineBase $engineProcess
    $env:GQR_E2E_ENGINE_URL=$engineBase
    Push-Location $gateway
    try {
        & $go test ./internal/server -run '^TestLocalMotor$' -count=1
        if ($LASTEXITCODE -ne 0) { throw 'Integração Gateway-Motor falhou' }
        if ($Benchmarks) {
            & $go test ./internal/server -run '^$' -bench '^BenchmarkLocalMotor$' -benchtime 5x -benchmem -count=3 | Tee-Object -FilePath (Join-Path $destination 'benchmark-e2e.txt')
            if ($LASTEXITCODE -ne 0) { throw 'Benchmark E2E falhou' }
        }
    } finally { Pop-Location }
    $gatewayProcess = Start-Process -FilePath $binary -WorkingDirectory $gateway -PassThru -RedirectStandardOutput (Join-Path $destination 'gateway.stdout.log') -RedirectStandardError (Join-Path $destination 'gateway.stderr.log')
    Wait-Ready $base $gatewayProcess
    if ((Invoke-RestMethod "$base/healthz").status -ne 'ok') { throw 'Health inválido' }
    if (@(Invoke-RestMethod "$base/v1/templates").Count -lt 1) { throw 'Catálogo vazio' }
    Render 'png' 'png' @{}
    Render 'svg' 'svg' @{}
    Render 'preview' 'png' @{modules=@{shape='rounded';color='#183A59'}} $true
    # Pass Python via stdin to preserve quoting on Windows PowerShell 5.1.
    $logoSource = @'
import base64
import io

from PIL import Image

with io.BytesIO() as buffer:
    Image.new('RGB', (80, 40), '#183A59').save(buffer, format='PNG')
    print(base64.b64encode(buffer.getvalue()).decode('ascii'))
'@
    $logo = $logoSource | & $python -
    if ($LASTEXITCODE -ne 0) { throw 'Logótipo de teste não gerado' }
    Render 'logo' 'png' @{logo=@{mediaType='image/png';base64=$logo;scale=0.1;padding=1}}
    Render 'frame' 'svg' @{frame=@{label='Leia o QR';position='bottom'}}
    if ($Firebase) {
        $project = Invoke-Admin POST '/v1/projects' @{name=('gqr-test-' + [guid]::NewGuid().ToString('N'))}
        $application = Invoke-Admin POST "/v1/projects/$($project.id)/applications" @{name='gqr-test';type='backend';permissions=@('generate','preview','templates')}
        $key = Invoke-Admin POST "/v1/applications/$($application.id)/keys" @{name='gqr-test'}
        $headers = @{'X-API-Key'=$key.key}
        Render 'authenticated' 'png' @{} $false $headers
        $usage = Invoke-Admin GET "/v1/applications/$($application.id)/usage"
        if ($usage.used -ne 1) { throw 'Quota não corresponde à reserva' }
        Invoke-Admin DELETE "/v1/keys/$($key.id)" | Out-Null
        $rejected = $false
        try { Invoke-WebRequest -UseBasicParsing -Uri "$base/v1/templates" -Headers $headers -TimeoutSec 20 | Out-Null }
        catch { if ($_.Exception.Response -and [int]$_.Exception.Response.StatusCode -eq 401) { $rejected=$true } }
        if (-not $rejected) { throw 'Revogação não confirmada' }
        Write-Host 'Firebase: criação, geração, quota e revogação verificadas'
    }
    Write-Host "Validação automática terminada. Descodificar os QR manualmente: $destination"
} finally {
    try {
        if ($key -and $key.id) { Invoke-Admin DELETE "/v1/keys/$($key.id)" | Out-Null }
        if ($application -and $application.id) { Invoke-Admin DELETE "/v1/applications/$($application.id)" | Out-Null }
        if ($project -and $project.id) { Invoke-Admin DELETE "/v1/projects/$($project.id)" | Out-Null }
    } finally {
        foreach ($process in @($gatewayProcess,$engineProcess)) { if ($process -and -not $process.HasExited) { Stop-Process -Id $process.Id -ErrorAction SilentlyContinue; $process.WaitForExit() } }
        foreach ($name in $environment.Keys) { [Environment]::SetEnvironmentVariable($name,$environment[$name],'Process') }
    }
}
