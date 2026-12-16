param(
    [ValidateSet('start','stop','status')][string]$Action,
    [ValidateSet('db','backend','frontend')][string]$Service
)

$root = Split-Path (Split-Path $PSScriptRoot -Parent) -Parent
$logDir = Join-Path $root '.logs'
New-Item -ItemType Directory -Force $logDir | Out-Null

function Read-Pid {
    param([string]$Name)
    $path = Join-Path $logDir "$Name.pid"
    if (Test-Path $path) { return [int](Get-Content $path -Raw) }
    return $null
}

function Stop-Owned {
    param([string]$Name)
    $pid = Read-Pid $Name
    if ($pid) {
        try { Stop-Process -Id $pid -Force -ErrorAction Stop } catch {}
        Remove-Item (Join-Path $logDir "$Name.pid") -Force -ErrorAction SilentlyContinue
    }
}

if ($Action -eq 'stop') {
    Stop-Owned $Service
    exit 0
}

if ($Action -eq 'status') {
    $pid = Read-Pid $Service
    if ($pid) {
        $process = Get-Process -Id $pid -ErrorAction SilentlyContinue
        if ($process) { Write-Host "$Service running PID $pid"; exit 0 }
    }
    Write-Host "$Service stopped"; exit 1
}

switch ($Service) {
    'db' {
        Set-Location $root
        docker compose up -d --wait
        exit $LASTEXITCODE
    }
    'backend' {
        $env:JAVA_HOME = 'C:\Program Files\Eclipse Adoptium\jdk-25.0.5.10002-hotspot'
        $env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
        $stdout = Join-Path $logDir 'backend.stdout.log'
        $stderr = Join-Path $logDir 'backend.stderr.log'
        $p = Start-Process -FilePath (Join-Path $root 'mvnw.cmd') -ArgumentList '-q','spring-boot:run' -WorkingDirectory $root -WindowStyle Hidden -RedirectStandardOutput $stdout -RedirectStandardError $stderr -PassThru
        Set-Content (Join-Path $logDir 'backend.pid') $p.Id
        for ($i = 0; $i -lt 60; $i++) {
            try {
                $r = Invoke-WebRequest -UseBasicParsing -Uri 'http://localhost:8080/actuator/health/readiness' -TimeoutSec 2
                if ($r.StatusCode -eq 200) { Write-Host "READY backend PID $($p.Id)"; exit 0 }
            } catch { Start-Sleep -Seconds 2 }
        }
        Get-Content $stderr -Tail 80
        exit 124
    }
    'frontend' {
        $stdout = Join-Path $logDir 'frontend.stdout.log'
        $stderr = Join-Path $logDir 'frontend.stderr.log'
        Set-Location (Join-Path $root 'frontend')
        $npm = 'C:\Program Files\nodejs\npm.cmd'
        $p = Start-Process -FilePath $npm -ArgumentList 'start','--','-p','3000' -WorkingDirectory (Join-Path $root 'frontend') -WindowStyle Hidden -RedirectStandardOutput $stdout -RedirectStandardError $stderr -PassThru
        Set-Content (Join-Path $logDir 'frontend.pid') $p.Id
        for ($i = 0; $i -lt 60; $i++) {
            try {
                $r = Invoke-WebRequest -UseBasicParsing -Uri 'http://localhost:3000' -TimeoutSec 2
                if ($r.StatusCode -eq 200) { Write-Host "READY frontend PID $($p.Id)"; exit 0 }
            } catch { Start-Sleep -Seconds 2 }
        }
        Get-Content $stderr -Tail 80
        exit 124
    }
}
