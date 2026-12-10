param(
    [Parameter(Mandatory = $true)]
    [string]$BackendUrl,

    [string]$AdminEmail = $env:ADMIN_EMAIL,

    [string]$AdminPassword = $env:ADMIN_PASSWORD
)

$ErrorActionPreference = 'Stop'
$base = $BackendUrl.Trim().TrimEnd('/')
$failures = 0

function Pass([string]$label, [string]$detail = '') {
    if ($detail) {
        Write-Host "[PASS] $label - $detail" -ForegroundColor Green
    } else {
        Write-Host "[PASS] $label" -ForegroundColor Green
    }
}

function Fail([string]$label, [string]$detail) {
    Write-Host "[FAIL] $label - $detail" -ForegroundColor Red
    $script:failures++
}

# 1. Health check
try {
    $health = Invoke-RestMethod -Method Get -Uri "$base/api/health" -TimeoutSec 20
    if ($health.status -eq 'UP' -and $health.database -eq 'UP') {
        Pass 'Health check' "status=$($health.status), database=$($health.database)"
    } else {
        Fail 'Health check' "Unexpected health payload: $($health | ConvertTo-Json -Compress)"
    }
} catch {
    Fail 'Health check' $_.Exception.Message
}

# 2. Public feed check
try {
    $feed = Invoke-RestMethod -Method Get -Uri "$base/api/feed?limit=5" -TimeoutSec 20
    if ($null -ne $feed.PSObject.Properties['items']) {
        $count = if ($feed.items) { $feed.items.Count } else { 0 }
        Pass 'Public feed' "items=$count"
    } else {
        Fail 'Public feed' 'Response did not contain items array'
    }
} catch {
    Fail 'Public feed' $_.Exception.Message
}

# 3. Admin login check
if ([string]::IsNullOrWhiteSpace($AdminEmail)) {
    $AdminEmail = Read-Host 'Enter ADMIN_EMAIL'
}
if ([string]::IsNullOrWhiteSpace($AdminPassword)) {
    $sec = Read-Host 'Enter ADMIN_PASSWORD' -AsSecureString
    $bstr = [System.Runtime.InteropServices.Marshal]::SecureStringToBSTR($sec)
    try {
        $AdminPassword = [System.Runtime.InteropServices.Marshal]::PtrToStringAuto($bstr)
    } finally {
        [System.Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)
    }
}

try {
    $loginBody = @{ email = $AdminEmail; password = $AdminPassword } | ConvertTo-Json -Compress
    $loginResp = Invoke-WebRequest -Method Post -Uri "$base/api/auth/login" -ContentType 'application/json' -Body $loginBody -TimeoutSec 20 -UseBasicParsing
    $loginJson = $loginResp.Content | ConvertFrom-Json
    $setCookie = $loginResp.Headers['Set-Cookie']
    if (-not [string]::IsNullOrWhiteSpace($loginJson.accessToken) -and $loginJson.user.role -eq 'ADMIN') {
        $cookieInfo = if ($setCookie -match 'makerly_refresh') { 'refresh cookie set' } else { 'no refresh cookie header' }
        Pass 'Admin login' "role=$($loginJson.user.role), $cookieInfo"
    } else {
        Fail 'Admin login' 'Missing accessToken or ADMIN role in response'
    }
} catch {
    Fail 'Admin login' $_.Exception.Message
}

# 4. Off-topic chatbot refusal check
try {
    $chatBody = @{ question = 'What is the capital of France?' } | ConvertTo-Json -Compress
    $chat = Invoke-RestMethod -Method Post -Uri "$base/api/chat" -ContentType 'application/json' -Body $chatBody -TimeoutSec 20
    if ($chat.refused -eq $true -and $chat.intent -eq 'OFF_TOPIC') {
        Pass 'Chatbot off-topic refusal' "intent=$($chat.intent), answer=$($chat.answer)"
    } else {
        Fail 'Chatbot off-topic refusal' "Expected refused=true & OFF_TOPIC, got: $($chat | ConvertTo-Json -Compress)"
    }
} catch {
    Fail 'Chatbot off-topic refusal' $_.Exception.Message
}

if ($failures -gt 0) {
    Write-Host "`nSmoke test finished with $failures failure(s)." -ForegroundColor Red
    exit 1
}

Write-Host "`nAll smoke checks passed." -ForegroundColor Green
exit 0
