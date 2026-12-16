param([switch]$Fast)

$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent
Set-Location $root
$env:JAVA_HOME = 'C:\Program Files\Eclipse Adoptium\jdk-25.0.5.10002-hotspot'
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
$env:CI = '1'
$env:NEXT_TELEMETRY_DISABLED = '1'

$steps = @(
    @{Name='backend-test'; Command={ & .\mvnw.cmd '-Doutreach.buildDir=target-cli' -o -ntp -q test }}
)
if (-not $Fast) {
    $steps += @{Name='frontend-lint'; Command={ Set-Location (Join-Path $root 'frontend'); $env:PATH='C:\Program Files\nodejs;'+$env:PATH; & 'C:\Program Files\nodejs\npm.cmd' run lint }}
    $steps += @{Name='frontend-types'; Command={ Set-Location (Join-Path $root 'frontend'); $env:PATH='C:\Program Files\nodejs;'+$env:PATH; & 'C:\Program Files\nodejs\npx.cmd' --yes tsc --noEmit }}
    $steps += @{Name='frontend-test'; Command={ Set-Location (Join-Path $root 'frontend'); $env:PATH='C:\Program Files\nodejs;'+$env:PATH; & 'C:\Program Files\nodejs\npm.cmd' test }}
    $steps += @{Name='frontend-build'; Command={ Set-Location (Join-Path $root 'frontend'); $env:PATH='C:\Program Files\nodejs;'+$env:PATH; & 'C:\Program Files\nodejs\npm.cmd' run build }}
}

$started = Get-Date
foreach ($step in $steps) {
    Set-Location $root
    $gateStart = Get-Date
    & $step.Command
    if ($LASTEXITCODE -ne 0) {
        Write-Host "FAIL $($step.Name)"
        exit $LASTEXITCODE
    }
    Write-Host "PASS $($step.Name) $([int]((Get-Date)-$gateStart).TotalSeconds)s"
}
Write-Host "PASS verify.ps1 $([int]((Get-Date)-$started).TotalSeconds)s"
