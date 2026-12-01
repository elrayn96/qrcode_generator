param(
    [switch] $SignIn,
    [switch] $EndToEnd,
    [switch] $OpenImages
)
$ErrorActionPreference = 'Stop'
$gateway = Split-Path -Parent $PSScriptRoot
if (-not $env:FIREBASE_PROJECT_ID -or -not $env:GOOGLE_APPLICATION_CREDENTIALS -or -not (Test-Path -LiteralPath $env:GOOGLE_APPLICATION_CREDENTIALS -PathType Leaf)) {
    throw 'Firebase configuration missing: FIREBASE_PROJECT_ID and GOOGLE_APPLICATION_CREDENTIALS are required.'
}
Get-Command go -ErrorAction Stop | Out-Null

$previousToken = $env:GQR_TEST_ID_TOKEN
$previousUid = $env:GQR_TEST_UID
$previousIntegration = $env:GQR_FIREBASE_INTEGRATION
$key = $null
$password = $null
$plain = $null
$body = $null
$session = $null
$ptr = [IntPtr]::Zero

try {
    if ($SignIn -or -not $env:GQR_TEST_ID_TOKEN) {
        $key = $env:GQR_FIREBASE_WEB_API_KEY
        if (-not $key) { $key = Read-Host 'Firebase Web API Key (Project settings)' }
        if (-not $key) { throw 'Firebase Web API Key missing.' }
        $email = Read-Host 'Email of the existing Firebase test account'
        if (-not $email) { throw 'Test account email missing.' }
        $password = Read-Host 'Password of the Firebase test account' -AsSecureString
        if ($password.Length -eq 0) { throw 'Test account password missing.' }
        try {
            $ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($password)
            $plain = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr)
            $body = @{ email=$email; password=$plain; returnSecureToken=$true } | ConvertTo-Json -Compress
            $uri = 'https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key=' + [Uri]::EscapeDataString($key)
            try {
                $session = Invoke-RestMethod -Uri $uri -Method Post -ContentType 'application/json' -Body $body -TimeoutSec 30 -MaximumRedirection 0 -ErrorAction Stop
            } catch {
                throw 'Firebase sign-in failed. Check Web API Key, test account and Email/Password provider. Sensitive response details suppressed.'
            }
        } finally {
            if ($ptr -ne [IntPtr]::Zero) {
                [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr)
                $ptr = [IntPtr]::Zero
            }
            $body = $null
            $plain = $null
            if ($password) { $password.Dispose(); $password = $null }
        }
        if (-not $session.idToken -or -not $session.localId) { throw 'Firebase did not return an ID token and UID.' }
        if ($previousUid -and $session.localId -ne $previousUid) { throw 'Authenticated UID does not match GQR_TEST_UID.' }
        $env:GQR_TEST_ID_TOKEN = [string]$session.idToken
        $env:GQR_TEST_UID = [string]$session.localId
        $session = $null
    }

    $env:GQR_FIREBASE_INTEGRATION = '1'
    Push-Location $gateway
    try {
        # These are the identity-only tests. Storage and benchmarks are not repeated.
        $testArgs = @('test','./internal/firebase','-run','^(TestIntegration|TestIDTokenIntegration)$','-count=1','-v')
        & go @testArgs
        if ($LASTEXITCODE -ne 0) { throw 'Identity verification failed. If reusing an expired token, run again with -SignIn.' }
    } finally { Pop-Location }

    Write-Host 'Firebase ID token verified by the Admin SDK.'
    if ($EndToEnd) {
        & (Join-Path $PSScriptRoot 'Test-EndToEnd.ps1') -Firebase -OpenImages:$OpenImages
    }
} finally {
    # Restore the caller's environment; do not persist newly issued tokens or passwords.
    $env:GQR_TEST_ID_TOKEN = $previousToken
    $env:GQR_TEST_UID = $previousUid
    $env:GQR_FIREBASE_INTEGRATION = $previousIntegration
    $previousToken = $null
    $session = $null
    $plain = $null
    $body = $null
    $password = $null
    $key = $null
}
