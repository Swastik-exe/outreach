# Usage: .\scripts\dev\run.ps1 -Name be-test -Minutes 12 -Command ".\mvnw.cmd -o -q test"
param(
    [Parameter(Mandatory)][string]$Name,
    [Parameter(Mandatory)][int]$Minutes,
    [Parameter(Mandatory)][string]$Command
)

$root = Split-Path (Split-Path $PSScriptRoot -Parent) -Parent
$logDir = Join-Path $root '.logs'
New-Item -ItemType Directory -Force $logDir | Out-Null
$log = Join-Path $logDir "$Name.log"
$shell = if (Get-Command pwsh -ErrorAction SilentlyContinue) { 'pwsh' } else { 'powershell' }
$p = Start-Process -FilePath $shell -ArgumentList '-NoProfile','-NonInteractive','-Command',"Set-Location '$root'; $Command *> '$log'; exit `$LASTEXITCODE" -PassThru -NoNewWindow
$null = $p.Handle
if (-not $p.WaitForExit($Minutes * 60000)) {
    & taskkill /PID $p.Id /T /F | Out-Null
    Write-Host "TIMEOUT after $Minutes min: $Name (process tree killed)"
    Get-Content $log -Tail 80
    exit 124
}
Get-Content $log -Tail 60
Write-Host "EXIT $($p.ExitCode): $Name  (full log: .logs\$Name.log)"
exit $p.ExitCode
