<#
  Deploys qa-training-app.jar to a local test environment:
  stops the previous deployment, copies the release files, starts the app
  and waits until /api/health reports that the app and database are UP.

  MySQL must already be running. The database password stays in the local
  application.yml in $SourceDir and is never stored in this repository.
#>
param(
    [string]$SourceDir = 'C:\qa-training-app',
    [string]$DeployDir = 'C:\qa-training-app-deployed',
    [int]$Port = 8090,
    [int]$TimeoutSeconds = 120
)

$ErrorActionPreference = 'Stop'
$jar = Join-Path $DeployDir 'qa-training-app.jar'
$pidFile = Join-Path $DeployDir 'app.pid'
$logFile = Join-Path $DeployDir 'app.log'

try {
    foreach ($name in 'qa-training-app.jar', 'application.yml') {
        if (-not (Test-Path (Join-Path $SourceDir $name))) {
            throw "$name was not found in $SourceDir"
        }
    }
    New-Item -ItemType Directory -Force $DeployDir | Out-Null

    # Stop only the app that this script started earlier.
    if (Test-Path $pidFile) {
        $oldId = [int](Get-Content $pidFile)
        $old = Get-CimInstance Win32_Process -Filter "ProcessId=$oldId"
        if ($old -and $old.CommandLine -and $old.CommandLine.Contains($jar)) {
            Write-Host "Stopping previous deployment (process $oldId)"
            Stop-Process -Id $oldId -Force
            Wait-Process -Id $oldId -Timeout 30 -ErrorAction SilentlyContinue
        }
        Remove-Item $pidFile
    }
    if (Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue) {
        throw "Port $Port is already used by another program"
    }

    Copy-Item (Join-Path $SourceDir 'qa-training-app.jar'), (Join-Path $SourceDir 'application.yml') $DeployDir -Force
    if (Test-Path $logFile) { Remove-Item $logFile }

    $java = 'java.exe'
    if ($env:JAVA_HOME) { $java = Join-Path $env:JAVA_HOME 'bin\java.exe' }

    # Started through WMI so the app keeps running after the Jenkins build ends.
    $result = Invoke-CimMethod -ClassName Win32_Process -MethodName Create -Arguments @{
        CommandLine      = "`"$java`" -jar `"$jar`" --server.port=$Port --logging.file.name=app.log"
        CurrentDirectory = $DeployDir
    }
    if ($result.ReturnValue -ne 0) { throw "The app could not be started (code $($result.ReturnValue))" }
    Set-Content $pidFile $result.ProcessId
    Write-Host "Started the app (process $($result.ProcessId)) on port $Port"

    $healthUrl = "http://localhost:$Port/api/health"
    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    while ((Get-Date) -lt $deadline) {
        if (-not (Get-Process -Id $result.ProcessId -ErrorAction SilentlyContinue)) { break }
        try {
            $health = Invoke-RestMethod $healthUrl -TimeoutSec 5
            if ($health.data.status -eq 'UP' -and $health.data.database -eq 'UP') {
                Write-Host "Health check passed: $healthUrl"
                exit 0
            }
        } catch { }
        Start-Sleep -Seconds 2
    }

    if (Test-Path $logFile) { Get-Content $logFile -Tail 30 | Write-Host }
    throw "The app did not become healthy. Is MySQL running on the port set in application.yml?"
} catch {
    Write-Host "DEPLOYMENT FAILED: $($_.Exception.Message)"
    exit 1
}
