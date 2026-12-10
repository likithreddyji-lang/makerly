$ErrorActionPreference = 'Stop'

$tidbHost = (Read-Host 'TiDB host (e.g. gateway01.ap-southeast-1.prod.aws.tidbcloud.com)').Trim()
if ([string]::IsNullOrWhiteSpace($tidbHost)) {
    Write-Error 'TiDB host is required.'
    exit 1
}

$tidbPort = (Read-Host 'TiDB port [4000]').Trim()
if ([string]::IsNullOrWhiteSpace($tidbPort)) {
    $tidbPort = '4000'
}

$tidbDb = (Read-Host 'Database name [makerly]').Trim()
if ([string]::IsNullOrWhiteSpace($tidbDb)) {
    $tidbDb = 'makerly'
}

$tidbUser = (Read-Host 'TiDB username (e.g. <prefix>.root)').Trim()
if ([string]::IsNullOrWhiteSpace($tidbUser)) {
    Write-Error 'TiDB username is required.'
    exit 1
}

$securePass = Read-Host 'TiDB password' -AsSecureString
$bstr = [System.Runtime.InteropServices.Marshal]::SecureStringToBSTR($securePass)
try {
    $plainPass = [System.Runtime.InteropServices.Marshal]::PtrToStringAuto($bstr)
} finally {
    [System.Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)
}

if ([string]::IsNullOrWhiteSpace($plainPass)) {
    Write-Error 'TiDB password is required.'
    exit 1
}

$jdbcUrl = "jdbc:mysql://${tidbHost}:${tidbPort}/${tidbDb}?sslMode=VERIFY_IDENTITY"

# Set overrides for this PowerShell session only (real env vars win over .env)
$env:SPRING_PROFILES_ACTIVE = 'dev'
$env:DB_URL = $jdbcUrl
$env:DB_USERNAME = $tidbUser
$env:DB_PASSWORD = $plainPass
$plainPass = $null

Write-Host "Starting Makerly backend (dev profile) against $jdbcUrl as '$tidbUser' (Qdrant & other settings from .env)..." -ForegroundColor Cyan

$repoRoot = Split-Path -Parent $PSScriptRoot
$backendDir = Join-Path $repoRoot 'backend'

Push-Location $backendDir
try {
    & .\mvnw.cmd spring-boot:run
    exit $LASTEXITCODE
} finally {
    Pop-Location
}
