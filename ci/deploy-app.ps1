<#
  Deploys qa-training-app.jar to a local test environment:
  stops the previous deployment, copies the release files, starts the app
  and waits until /api/health reports that the app and database are UP.

  MySQL must already be running. The database password stays in the local
  application.yml in $SourceDir and is never stored in this repository.

  With -Database the app uses that database instead of the one in
  application.yml, and the database is EMPTIED first so that every test run
  starts from the same state. Only names ending in _ci are accepted.
  -SeedFile then loads extra test data into that database.
#>
param(
    [string]$SourceDir = 'C:\qa-training-app',
    [string]$DeployDir = 'C:\qa-training-app-deployed',
    [int]$Port = 8090,
    [int]$TimeoutSeconds = 120,
    [string]$Database = '',
    [string]$SeedFile = '',
    [string]$MysqlExe = 'C:\xampp\mysql\bin\mysql.exe'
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
    if ($Database -and $Database -notmatch '^[A-Za-z0-9_]+_ci$') {
        throw "Refusing to empty '$Database': the database name must end in _ci"
    }
    if ($SeedFile) {
        if (-not $Database) { throw '-SeedFile can only be used together with -Database' }
        if (-not (Test-Path $SeedFile)) { throw "$SeedFile was not found" }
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

    $dbArgument = ''
    if ($Database) {
        $settings = Get-Content (Join-Path $DeployDir 'application.yml') -Raw
        if ($settings -notmatch '(?m)^\s*url:\s*["'']?(jdbc:mysql://([^:/\s]+):(\d+)/)[^?\s"'']+(\?[^\s"'']*)?') {
            throw 'The MySQL url was not found in application.yml'
        }
        $jdbcUrl = $Matches[1] + $Database + $Matches[4]
        $dbHost = $Matches[2]
        $dbPort = $Matches[3]
        # The first username/password pair belongs to spring.datasource.
        $dbUser = [regex]::Match($settings, '(?m)^\s*username:\s*["'']?([^\s"'']+)').Groups[1].Value
        $dbPassword = [regex]::Match($settings, '(?m)^\s*password:\s*["'']?([^\s"'']+)').Groups[1].Value
        $env:MYSQL_PWD = $dbPassword
        & $MysqlExe "--host=$dbHost" "--port=$dbPort" "--user=$dbUser" -e "DROP DATABASE IF EXISTS $Database; CREATE DATABASE $Database;"
        $mysqlExit = $LASTEXITCODE
        Remove-Item Env:MYSQL_PWD
        if ($mysqlExit -ne 0) {
            throw "Could not reset $Database. Is MySQL running, and does $dbUser have all privileges on it?"
        }
        $dbArgument = " `"--spring.datasource.url=$jdbcUrl`""
        Write-Host "Database $Database is empty"
    }

    $java = 'java.exe'
    if ($env:JAVA_HOME) { $java = Join-Path $env:JAVA_HOME 'bin\java.exe' }

    # Started through WMI so the app keeps running after the Jenkins build ends.
    $result = Invoke-CimMethod -ClassName Win32_Process -MethodName Create -Arguments @{
        CommandLine      = "`"$java`" -jar `"$jar`" --server.port=$Port --logging.file.name=app.log$dbArgument"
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
                if ($SeedFile) {
                    $env:MYSQL_PWD = $dbPassword
                    # The app reports UP slightly before it has created its default accounts,
                    # and the test data needs the "user" account.
                    $accounts = '0'
                    while ($accounts -ne '1' -and (Get-Date) -lt $deadline) {
                        $accounts = & $MysqlExe "--host=$dbHost" "--port=$dbPort" "--user=$dbUser" -N -B -e "SELECT COUNT(*) FROM users WHERE username = 'user'" $Database
                        if ($accounts -ne '1') { Start-Sleep -Milliseconds 500 }
                    }
                    if ($accounts -ne '1') { Write-Host 'DEPLOYMENT FAILED: the default "user" account was not created'; exit 1 }
                    Get-Content $SeedFile | & $MysqlExe "--host=$dbHost" "--port=$dbPort" "--user=$dbUser" $Database
                    $seedExit = $LASTEXITCODE
                    Remove-Item Env:MYSQL_PWD
                    if ($seedExit -ne 0) { Write-Host "DEPLOYMENT FAILED: $SeedFile could not be loaded"; exit 1 }
                    Write-Host "Loaded test data from $SeedFile"
                }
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
