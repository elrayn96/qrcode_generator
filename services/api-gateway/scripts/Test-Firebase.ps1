param([switch] $Format)
$ErrorActionPreference = 'Stop'
$gateway = Split-Path -Parent $PSScriptRoot
if (-not $env:FIREBASE_PROJECT_ID -or -not $env:GOOGLE_APPLICATION_CREDENTIALS -or -not (Test-Path -LiteralPath $env:GOOGLE_APPLICATION_CREDENTIALS -PathType Leaf)) {
    throw 'Firebase configuration missing. Set FIREBASE_PROJECT_ID and GOOGLE_APPLICATION_CREDENTIALS.'
}
Get-Command go -ErrorAction Stop | Out-Null
if (-not $env:GQR_TEST_UID) { Write-Warning 'GQR_TEST_UID not set: Firebase user lookup will be skipped.' }
if (-not $env:GQR_TEST_ID_TOKEN) { Write-Warning 'GQR_TEST_ID_TOKEN not set: real ID token verification will be skipped.' }
$previous = $env:GQR_FIREBASE_INTEGRATION
Push-Location $gateway
try {
    if ($Format) {
        & go fmt ./...
        if ($LASTEXITCODE -ne 0) { throw 'Go formatting failed' }
    }
    $env:GQR_FIREBASE_INTEGRATION = '1'
    $testArgs = @('test','./...','-count=1','-coverprofile','coverage-firebase.out','-v')
    & go @testArgs
    if ($LASTEXITCODE -ne 0) { throw 'Firebase or unit tests failed' }
    if (-not (Test-Path -LiteralPath 'coverage-firebase.out' -PathType Leaf)) { throw 'Coverage profile missing' }
    $coverArgs = @('tool','cover','-func','coverage-firebase.out')
    & go @coverArgs | Tee-Object -FilePath 'coverage-firebase.txt'
    if ($LASTEXITCODE -ne 0) { throw 'Coverage report failed' }
    $htmlArgs = @('tool','cover','-html','coverage-firebase.out','-o','coverage-firebase.html')
    & go @htmlArgs
    if ($LASTEXITCODE -ne 0) { throw 'HTML coverage failed' }
    Write-Host 'Storage tests and coverage finished; check any SKIP messages for identity validation.'
} finally {
    $env:GQR_FIREBASE_INTEGRATION = $previous
    Pop-Location
}
