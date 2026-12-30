param(
    [string] $Deployment = '../IS4600_Group_Assignment_2026_Task3/IS4600_Group_Assignment_2026_Task3',
    [string] $MySqlHome = 'C:/Program Files/MySQL/MySQL Server 8.0',
    [string] $ChromeDriver = 'target/webdriver/chromedriver-win64/chromedriver.exe',
    [switch] $SplitSuites
)
$ErrorActionPreference = 'Stop'
Set-Location (Split-Path -Parent $PSScriptRoot)
$deploymentPath = (Resolve-Path -LiteralPath $Deployment).Path
$driverPath = (Resolve-Path -LiteralPath $ChromeDriver).Path
$jar = Join-Path $deploymentPath 'qa-training-app.jar'
$mysql = Join-Path $MySqlHome 'bin/mysql.exe'
$dump = Join-Path $MySqlHome 'bin/mysqldump.exe'
$mysqld = Join-Path $MySqlHome 'bin/mysqld.exe'
$config = Get-Content -LiteralPath (Join-Path $deploymentPath 'application.yml')
$url = ($config -match '^    url:' -replace '^    url:\s*','').Trim().Trim('"').Trim("'")
if ($url -notmatch '^jdbc:mysql://localhost:3306/qa_training_app(?:\?|$)') {
    throw 'Expected the approved source localhost:3306/qa_training_app'
}
$liveUser = ($config -match '^    username:' -replace '^    username:\s*','').Trim().Trim('"').Trim("'")
$livePassword = ($config -match '^    password:' -replace '^    password:\s*','').Trim().Trim('"').Trim("'")
$run = (Get-Date -Format 'yyyyMMdd-HHmmss') + '-' + [guid]::NewGuid().ToString('N').Substring(0,8)
$private = (New-Item -ItemType Directory -Path (Join-Path $env:LOCALAPPDATA "ITQA-Workbook-QA-$run")).FullName
$evidence = (New-Item -ItemType Directory -Force "target/workbook-qa/$run").FullName
$verification = Join-Path $evidence 'database-verification.txt'
$backup = Join-Path $private 'live-before.sql'
$data = Join-Path $private 'mysql-data'
$mysqlArgs = @('--protocol=TCP','--host=127.0.0.1','--port=13306','--user=root','--default-character-set=utf8mb4','--batch')
$dumpArgs = @('--protocol=TCP','--host=127.0.0.1','--single-transaction','--quick','--no-tablespaces',
    '--set-gtid-purged=OFF','--skip-comments','--skip-dump-date','--skip-extended-insert','--order-by-primary',
    '--default-character-set=utf8mb4','--databases','qa_training_app')
$database = $null
$app = $null
$rootSecret = $null
$beforeHash = $null
$testExit = 1
$savedEnvironment = @{}
foreach ($name in 'MYSQL_PWD','APP_BASE_URL','ADMIN_USERNAME','ADMIN_PASSWORD','WORKBOOK_BASELINE',
    'SPRING_DATASOURCE_URL','SPRING_DATASOURCE_USERNAME','SPRING_DATASOURCE_PASSWORD','APP_JWT_SECRET') {
    $savedEnvironment[$name] = [Environment]::GetEnvironmentVariable($name, 'Process')
}

function Write-Dump([int] $port, [string] $username, [string] $password, [string] $path) {
    $env:MYSQL_PWD = $password
    try {
        & $dump @dumpArgs "--port=$port" "--user=$username" "--result-file=$path"
        if ($LASTEXITCODE -ne 0 -or (Get-Item -LiteralPath $path).Length -eq 0) { throw 'Database backup failed' }
        return (Get-FileHash -LiteralPath $path).Hash
    } finally {
        Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
    }
}

function Invoke-QaSql([string] $sql) {
    if (!$database -or $database.HasExited) { throw 'Dedicated MySQL process is not running' }
    $env:MYSQL_PWD = $rootSecret
    try {
        $result = $sql | & $mysql @mysqlArgs --skip-column-names
        if ($LASTEXITCODE -ne 0) { throw 'Dedicated MySQL command failed' }
        return $result
    } finally {
        Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
    }
}

try {
    if (Get-NetTCPConnection -State Listen -LocalPort 13306,18080 -ErrorAction SilentlyContinue) {
        throw 'Dedicated ports 13306 and 18080 must be free'
    }
    $beforeHash = Write-Dump 3306 $liveUser $livePassword $backup
    "Live backup SHA-256: $beforeHash" | Set-Content $verification
    "Backup retained in $private"
    $init = Start-Process -FilePath $mysqld -ArgumentList "--no-defaults --initialize-insecure --basedir=`"$MySqlHome`" --datadir=`"$data`" --console" -WindowStyle Hidden -RedirectStandardError (Join-Path $private 'mysql-init.log') -PassThru -Wait
    if ($init.ExitCode -ne 0) { throw "Dedicated MySQL initialization failed. See $private/mysql-init.log" }
    $database = Start-Process -FilePath $mysqld -ArgumentList "--no-defaults --basedir=`"$MySqlHome`" --datadir=`"$data`" --bind-address=127.0.0.1 --port=13306 --mysqlx=OFF --console" -WindowStyle Hidden -RedirectStandardError (Join-Path $private 'mysql.log') -PassThru
    $ready = $false
    for ($i = 0; $i -lt 30; $i++) {
        if ($database.HasExited) { break }
        if (Test-NetConnection 127.0.0.1 -Port 13306 -InformationLevel Quiet -WarningAction SilentlyContinue) {
            $ready = $true
            break
        }
        Start-Sleep -Seconds 1
    }
    if (!$ready) { throw "Dedicated MySQL did not start. See $private/mysql.log" }
    $newRootSecret = 'QaRoot1!' + [guid]::NewGuid().ToString('N')
    Invoke-QaSql "ALTER USER 'root'@'localhost' IDENTIFIED BY '$newRootSecret';"
    $rootSecret = $newRootSecret
    Invoke-QaSql ('source ' + $backup.Replace('\','/'))
    $restoredHash = Write-Dump 13306 root $rootSecret (Join-Path $private 'restore-check.sql')
    "Restored backup SHA-256: $restoredHash" | Add-Content $verification
    if ($beforeHash -ne $restoredHash) { throw 'Restored database dump differs from the live backup' }

    Invoke-QaSql 'SELECT id, HEX(name), parent_id, created_at FROM qa_training_app.categories WHERE id IN (16,17,18,22) ORDER BY id;' |
        Set-Content (Join-Path $evidence 'excluded-categories-before.tsv')
    $transaction = Invoke-QaSql @'
USE qa_training_app;
START TRANSACTION;
SET @safe = (
    (SELECT COUNT(*) FROM categories) = 17
    AND (SELECT COUNT(*) FROM categories WHERE
           (id=16 AND BINARY name='Greenhouse' AND parent_id IS NULL)
        OR (id=17 AND BINARY name='Ferns' AND parent_id=3)
        OR (id=18 AND BINARY name='Her' AND parent_id IS NULL)
        OR (id=22 AND BINARY name='APIBase26' AND parent_id=2)) = 4
    AND (SELECT COUNT(*) FROM categories WHERE parent_id IN (16,17,18,22)) = 0
    AND (SELECT COUNT(*) FROM plants WHERE category_id IN (16,17,18,22)) = 0
);
DELETE FROM categories WHERE @safe AND id IN (16,17,18,22);
SET @removed = ROW_COUNT();
SET @decision = IF(@removed=4
    AND (SELECT GROUP_CONCAT(id ORDER BY id) FROM categories)='1,2,3,7,8,9,10,11,12,13,14,15,21'
    AND (SELECT GROUP_CONCAT(id ORDER BY id) FROM categories WHERE parent_id=2)='8,10'
    AND (SELECT COUNT(*) FROM categories WHERE parent_id IS NULL AND name IN ('Greenhouse','Her'))=0
    AND (SELECT COUNT(*) FROM plants WHERE id=1 AND category_id=8)=1
    AND (SELECT COUNT(*) FROM plants)=1, 'COMMIT', 'ROLLBACK');
PREPARE decision FROM @decision;
EXECUTE decision;
DEALLOCATE PREPARE decision;
SELECT @decision, @removed;
'@
    $transaction | Add-Content $verification
    if ($transaction -ne "COMMIT`t4") { throw 'Dedicated modification did not commit exactly four exclusions' }
    $snapshotSql = @'
START TRANSACTION READ ONLY;
SELECT id,HEX(name),parent_id,created_at FROM qa_training_app.categories ORDER BY id;
SELECT id,HEX(name),category_id,price,quantity,created_at FROM qa_training_app.plants ORDER BY id;
SELECT id,plant_id,customer_id,quantity,unit_price,total_price,sold_at FROM qa_training_app.sales ORDER BY id;
ROLLBACK;
'@
    $prepared = Invoke-QaSql $snapshotSql
    $prepared | Set-Content (Join-Path $evidence 'qa-before.tsv')
    $env:SPRING_DATASOURCE_PASSWORD = 'QaApp1!' + [guid]::NewGuid().ToString('N')
    Invoke-QaSql "CREATE USER 'workbook_runner'@'127.0.0.1' IDENTIFIED BY '$env:SPRING_DATASOURCE_PASSWORD'; GRANT SELECT,INSERT,UPDATE,DELETE ON qa_training_app.* TO 'workbook_runner'@'127.0.0.1';"
    $env:SPRING_DATASOURCE_URL = 'jdbc:mysql://127.0.0.1:13306/qa_training_app'
    $env:SPRING_DATASOURCE_USERNAME = 'workbook_runner'
    $env:APP_JWT_SECRET = [guid]::NewGuid().ToString('N') + [guid]::NewGuid().ToString('N')
    $env:APP_BASE_URL = 'http://127.0.0.1:18080'
    $admin = [regex]::Match(($config -join "`n"),'(?m)^    admin:\n      username:[ \t]*([^\n]+)\n      password:[ \t]*([^\n]+)')
    if (!$admin.Success) { throw 'Could not read the local Admin configuration' }
    $env:ADMIN_USERNAME = $admin.Groups[1].Value.Trim().Trim('"').Trim("'")
    $env:ADMIN_PASSWORD = $admin.Groups[2].Value.Trim().Trim('"').Trim("'")
    $env:WORKBOOK_BASELINE = 'true'
    $app = Start-Process -FilePath (Get-Command java.exe).Source -ArgumentList "-jar `"$jar`" --server.address=127.0.0.1 --server.port=18080 --spring.flyway.enabled=false --spring.jpa.hibernate.ddl-auto=validate" -WorkingDirectory $private -WindowStyle Hidden -RedirectStandardOutput (Join-Path $evidence 'application.log') -RedirectStandardError (Join-Path $evidence 'application-error.log') -PassThru
    $ready = $false
    for ($i = 0; $i -lt 90; $i++) {
        if ($app.HasExited) { break }
        try {
            $health = Invoke-RestMethod "$env:APP_BASE_URL/api/health" -TimeoutSec 2
            if ($health.data.database -eq 'UP') { $ready = $true; break }
        } catch {}
        Start-Sleep -Seconds 1
    }
    if (!$ready) { throw "Dedicated app did not become healthy. See $evidence/application.log" }
    $suites = if ($SplitSuites) { [ordered]@{ API = '@original_api'; UI = '@original_ui' } }
        else { [ordered]@{ Overall = '@original_api or @original_ui' } }
    $testExit = 0
    foreach ($suite in $suites.Keys) {
        $folder = if ($SplitSuites) { (New-Item -ItemType Directory -Path (Join-Path $evidence $suite)).FullName }
            else { $evidence }
        "Running the $suite original suite. Evidence: $folder"
        $reportBefore = (Get-Item target/cucumber.json -ErrorAction SilentlyContinue).LastWriteTimeUtc
        & mvn -l (Join-Path $folder 'maven.log') test "-Dwebdriver.chrome.driver=$driverPath" "-Dcucumber.filter.tags=$($suites[$suite])"
        $suiteExit = $LASTEXITCODE
        if ($suiteExit -ne 0) { $testExit = $suiteExit }
        $resultReport = Get-Item target/cucumber.json -ErrorAction SilentlyContinue
        if (!$resultReport -or !$resultReport.Length -or $resultReport.LastWriteTimeUtc -eq $reportBefore) {
            throw "Maven produced no new Cucumber results. See $folder/maven.log"
        }
        Copy-Item -LiteralPath target/cucumber-report.html,target/cucumber.json,target/cucumber.xml,target/surefire-reports -Destination $folder -Recurse -Force
        "$suite Maven exit: $suiteExit" | Add-Content $verification
        $after = Invoke-QaSql $snapshotSql
        $after | Set-Content (Join-Path $folder 'qa-after.tsv')
        if (($after -join "`n") -cne ($prepared -join "`n")) { throw "Dedicated scenario data differs from the prepared baseline after $suite" }
        "Dedicated category, plant and sales rows match the prepared baseline after $suite." | Add-Content $verification
    }
} finally {
    try {
        if ($app -and !$app.HasExited) { Stop-Process -Id $app.Id }
        if ($database -and !$database.HasExited) {
            $env:MYSQL_PWD = $rootSecret
            & (Join-Path $MySqlHome 'bin/mysqladmin.exe') --protocol=TCP --host=127.0.0.1 --port=13306 --user=root shutdown
            if (!$database.WaitForExit(5000)) { Stop-Process -Id $database.Id }
        }
        if ($beforeHash) {
            $afterHash = Write-Dump 3306 $liveUser $livePassword (Join-Path $private 'live-after.sql')
            "Live after SHA-256: $afterHash" | Add-Content $verification
            if ($beforeHash -ne $afterHash) { throw 'Live backup fingerprint changed during verification' }
            'Live before and after dumps are byte-for-byte identical.' | Add-Content $verification
        }
    } finally {
        foreach ($name in $savedEnvironment.Keys) {
            [Environment]::SetEnvironmentVariable($name, $savedEnvironment[$name], 'Process')
        }
    }
}
exit $testExit
