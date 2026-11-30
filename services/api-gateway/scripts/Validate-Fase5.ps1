param([switch] $Firebase, [switch] $Benchmarks, [switch] $Format, [switch] $Contracts, [switch] $DeferRace)
$ErrorActionPreference = 'Stop'
$gateway = Split-Path -Parent $PSScriptRoot
$root = (Resolve-Path (Join-Path $gateway '../..')).Path
function Invoke-Checked([string] $Tool, [string[]] $Arguments) {
    & $Tool @Arguments
    if ($LASTEXITCODE -ne 0) { throw "$Tool falhou (código $LASTEXITCODE)" }
}
Get-Command go, gofmt, python, git -ErrorAction Stop | Out-Null
Push-Location $root
try {
    Invoke-Checked git @('diff','--check')
    Invoke-Checked git @('status','--short')
    Set-Location $gateway
    Invoke-Checked go @('version')
    $files = Get-ChildItem -Recurse -Filter '*.go' | ForEach-Object FullName
    if ($Format) { Invoke-Checked gofmt (@('-w') + $files) }
    $unformatted = & gofmt -l @files
    if ($LASTEXITCODE -ne 0 -or $unformatted) { throw 'Formatação Go pendente; utilizar -Format e rever diff' }
    Invoke-Checked go @('test','./...','-count=1')
    if ($DeferRace) {
        Write-Warning 'Race detector ADIADO (não executado); validação parcial. Executar posteriormente com CGO e compilador C compatível ou no CI.'
    } else {
        Invoke-Checked go @('test','./...','-race','-count=1')
    }
    Invoke-Checked go @('test','./...','-coverprofile','coverage.out')
    if (-not (Test-Path -LiteralPath 'coverage.out' -PathType Leaf)) { throw 'Perfil de cobertura não encontrado' }
    $coverArgs = @('tool','cover','-func','coverage.out')
    & go @coverArgs | Set-Content -Encoding utf8 coverage.txt
    if ($LASTEXITCODE -ne 0) { throw 'Cobertura falhou' }
    Invoke-Checked go @('tool','cover','-html','coverage.out','-o','coverage.html')
    Invoke-Checked go @('vet','./...')
    Invoke-Checked go @('build','./...')
    if ($Firebase) {
        if (-not $env:FIREBASE_PROJECT_ID -or -not $env:GOOGLE_APPLICATION_CREDENTIALS -or -not (Test-Path -LiteralPath $env:GOOGLE_APPLICATION_CREDENTIALS)) { throw 'Configuração Firebase ausente' }
        $previous = $env:GQR_FIREBASE_INTEGRATION
        try { $env:GQR_FIREBASE_INTEGRATION='1'; Invoke-Checked go @('test','./internal/firebase','-run','Integration','-count=1') }
        finally { $env:GQR_FIREBASE_INTEGRATION=$previous }
    }
    if ($Benchmarks) { Invoke-Checked go @('test','./...','-run','^$','-bench','.','-benchmem','-count=5') }
    if ($Contracts) {
        Set-Location $root
        Get-Command npx -ErrorAction Stop | Out-Null
        Invoke-Checked npx @('--no-install','@redocly/cli','lint')
    }
    Set-Location (Join-Path $root 'services/qr-engine')
    Invoke-Checked python @('--version')
    Invoke-Checked python @('-m','ruff','check','.')
    Invoke-Checked python @('-m','ruff','format','--check','.')
    Invoke-Checked python @('-m','pytest')
} finally { Pop-Location }
