param(
    [string]$OutputPath = ""
)

$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path -Parent $PSScriptRoot
$backendDir = Join-Path $repoRoot 'backend'
$docsPoliciesDir = Join-Path $repoRoot 'docs\policies'
$bundledPoliciesDir = Join-Path $backendDir 'src\main\resources\policies'

if (Test-Path $docsPoliciesDir) {
    New-Item -ItemType Directory -Path $bundledPoliciesDir -Force | Out-Null
    Copy-Item -Path (Join-Path $docsPoliciesDir '*.md') -Destination $bundledPoliciesDir -Force
}

Push-Location $backendDir
try {
    $argsList = @('-B', '-q', 'compile', 'org.codehaus.mojo:exec-maven-plugin:3.5.0:java', '-Dexec.mainClass=com.makerly.service.chat.PolicyVectorStoreGenerator')
    if (-not [string]::IsNullOrWhiteSpace($OutputPath)) {
        $argsList += "-Dexec.args=$OutputPath"
    }
    & .\mvnw.cmd @argsList
    if ($LASTEXITCODE -ne 0) {
        exit $LASTEXITCODE
    }
} finally {
    Pop-Location
}
