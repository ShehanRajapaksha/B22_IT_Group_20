<#
.SYNOPSIS
    Read-only dry-run preview script for reorganizing QA test files into the
    standard module-and-layer-separated folder structure.

.DESCRIPTION
    Scans src/test/java and src/test/resources, classifies each file according
    to the team's target structure, checks for destination conflicts, and prints
    a summary report. NEVER deletes, edits, or moves any files.

.PARAMETER RepoRoot
    Path to the repository root (defaults to current directory).

.PARAMETER BasePackagePath
    Optional relative Java base package path (e.g. "com/sparkz/qa_automation").
    Auto-detected from existing files under src/test/java if omitted.
#>
param(
    [string]$RepoRoot = ".",
    [string]$BasePackagePath = ""
)

$ErrorActionPreference = "Stop"
$root = (Resolve-Path $RepoRoot).Path
$testRoot = Join-Path $root "src\test"
$javaRoot = Join-Path $testRoot "java"
$resRoot = Join-Path $testRoot "resources"

if (-not (Test-Path $testRoot)) {
    Write-Error "Directory not found: $testRoot"
    exit 1
}

function Get-RelativeUnixPath([string]$basePath, [string]$fullPath) {
    $rel = $fullPath.Substring($basePath.Length).TrimStart('\', '/')
    return ($rel -replace '\\', '/')
}

function Get-ModuleFolder([string]$relativePath, [string]$fileName) {
    if ($fileName -match '(?i)(?:^|[^a-z0-9])(m\d+)(?:[^a-z0-9]|$)') {
        return $Matches[1].ToLower()
    }
    if ($fileName -match '(?i)^(m\d+)[A-Z_]') {
        return $Matches[1].ToLower()
    }
    if ($relativePath -match '(?i)/(m\d+)(?:/|$)') {
        return $Matches[1].ToLower()
    }
    return $null
}

# Auto-detect base package from known marker files or first file in src/test/java
if ([string]::IsNullOrWhiteSpace($BasePackagePath) -and (Test-Path $javaRoot)) {
    $marker = Get-ChildItem -Path $javaRoot -Recurse -File -Filter "*.java" |
        Where-Object { $_.Name -in @("BasePage.java", "ApiClient.java", "Hooks.java", "TestContext.java", "DriverManager.java", "TestConfig.java") } |
        Select-Object -First 1

    if ($marker) {
        $rel = Get-RelativeUnixPath $javaRoot $marker.FullName
        $parts = $rel -split '/'
        $knownDirs = @("api", "config", "context", "hooks", "pages", "runners", "steps")
        $stopIdx = -1
        for ($i = 0; $i -lt $parts.Length - 1; $i++) {
            if ($knownDirs -contains $parts[$i].ToLower()) {
                $stopIdx = $i
                break
            }
        }
        if ($stopIdx -gt 0) {
            $BasePackagePath = ($parts[0..($stopIdx - 1)] -join '/')
        } else {
            $BasePackagePath = ($parts[0..($parts.Length - 2)] -join '/')
        }
    } else {
        $firstJava = Get-ChildItem -Path $javaRoot -Recurse -File -Filter "*.java" | Select-Object -First 1
        if ($firstJava) {
            $rel = Get-RelativeUnixPath $javaRoot $firstJava.FullName
            $parts = $rel -split '/'
            if ($parts.Length -ge 3) {
                $BasePackagePath = ($parts[0..2] -join '/')
            }
        }
    }
}

$results = [System.Collections.Generic.List[object]]::new()
$plannedTargets = @{}

function Add-Plan([string]$srcRel, [string]$dstRel, [string]$status, [string]$reason) {
    $finalStatus = $status
    $finalReason = $reason

    if ($status -eq "TO_MOVE") {
        if ($srcRel -eq $dstRel) {
            $finalStatus = "ALREADY_ORGANIZED"
            $finalReason = "Already at target location"
        } else {
            $dstFull = Join-Path $root ($dstRel -replace '/', '\')
            if (Test-Path $dstFull) {
                $finalStatus = "CONFLICT"
                $finalReason = "Destination file already exists (will not overwrite)"
            } elseif ($plannedTargets.ContainsKey($dstRel)) {
                $finalStatus = "CONFLICT"
                $finalReason = "Collides with another planned move: $($plannedTargets[$dstRel])"
            } else {
                $plannedTargets[$dstRel] = $srcRel
            }
        }
    }

    $results.Add([PSCustomObject]@{
        Status      = $finalStatus
        Source      = $srcRel
        Destination = $(if ($dstRel) { $dstRel } else { "-" })
        Reason      = $finalReason
    })
}

# Classify Java files
if (Test-Path $javaRoot) {
    $javaFiles = Get-ChildItem -Path $javaRoot -Recurse -File | Sort-Object FullName
    foreach ($f in $javaFiles) {
        $srcRel = Get-RelativeUnixPath $root $f.FullName
        if ($f.Extension -ine ".java") {
            Add-Plan $srcRel "" "MANUAL_REVIEW" "Non-Java file under src/test/java"
            continue
        }
        $javaRel = Get-RelativeUnixPath $javaRoot $f.FullName
        $name = $f.Name
        $pkgPrefix = "src/test/java/$BasePackagePath"

        $target = $null
        $reason = ""

        if ($name -match '(?i)Endpoints\.java$') {
            $target = "$pkgPrefix/api/endpoints/$name"; $reason = "API endpoints constants"
        } elseif ($name -match '(?i)(DataSeeder|Seeder)\.java$') {
            $target = "$pkgPrefix/api/$name"; $reason = "API data seeder"
        } elseif ($name -match '(?i)Api(Client|Helper)\.java$') {
            $target = "$pkgPrefix/api/$name"; $reason = "Shared API helper/client"
        } elseif ($name -match '(?i)^(CucumberSpringConfig|DriverManager|TestConfig)\.java$' -or $name -match '(?i)Config\.java$') {
            $target = "$pkgPrefix/config/$name"; $reason = "Test configuration / driver"
        } elseif ($name -match '(?i)Context\.java$') {
            $target = "$pkgPrefix/context/$name"; $reason = "Scenario context"
        } elseif ($name -match '(?i)Hooks?\.java$') {
            $target = "$pkgPrefix/hooks/$name"; $reason = "Cucumber lifecycle hooks"
        } elseif ($name -ieq "BasePage.java") {
            $target = "$pkgPrefix/pages/$name"; $reason = "Shared Page Object base"
        } elseif ($name -match '(?i)^Admin.*(Page|Component)\.java$') {
            $target = "$pkgPrefix/pages/admin/$name"; $reason = "Admin App Page Object"
        } elseif ($name -match '(?i)^Client.*(Page|Component)\.java$') {
            $target = "$pkgPrefix/pages/client/$name"; $reason = "Client App Page Object"
        } elseif ($name -match '(?i)(Test|TestRunner|Runner)\.java$') {
            $target = "$pkgPrefix/runners/$name"; $reason = "Test runner"
        } elseif ($name -match '(?i)(Steps|StepDefs|StepDefinitions)\.java$') {
            $mod = Get-ModuleFolder $javaRel $name
            if ($mod) {
                $target = "$pkgPrefix/steps/$mod/$name"; $reason = "Step definitions ($mod)"
            } else {
                Add-Plan $srcRel "" "MANUAL_REVIEW" "Step file has no detectable module id (m<N>)"
                continue
            }
        } else {
            Add-Plan $srcRel "" "MANUAL_REVIEW" "Unrecognized Java file category"
            continue
        }

        Add-Plan $srcRel $target "TO_MOVE" $reason
    }
}

# Classify non-Java files under src/test/resources
if (Test-Path $resRoot) {
    $resFiles = Get-ChildItem -Path $resRoot -Recurse -File | Sort-Object FullName
    foreach ($f in $resFiles) {
        $srcRel = Get-RelativeUnixPath $root $f.FullName
        $resRel = Get-RelativeUnixPath $resRoot $f.FullName
        $name = $f.Name

        if ($name -ieq "junit-platform.properties") {
            Add-Plan $srcRel "src/test/resources/$name" "TO_MOVE" "JUnit platform config"
        } elseif ($name -match '(?i)\.properties$') {
            Add-Plan $srcRel "src/test/resources/config/$name" "TO_MOVE" "Test properties config"
        } elseif ($name -match '(?i)\.feature$') {
            $mod = Get-ModuleFolder $resRel $name
            if ($mod) {
                Add-Plan $srcRel "src/test/resources/features/$mod/$name" "TO_MOVE" "Feature file ($mod)"
            } else {
                Add-Plan $srcRel "" "MANUAL_REVIEW" "Feature file has no detectable module id (m<N>)"
            }
        } else {
            Add-Plan $srcRel "" "MANUAL_REVIEW" "Unrecognized resource file"
        }
    }
}

# Keep every file under src/test in the inventory, including files outside the
# recognized Java and resources roots.
$javaPrefix = $javaRoot.TrimEnd('\') + '\'
$resPrefix = $resRoot.TrimEnd('\') + '\'
$otherTestFiles = Get-ChildItem -Path $testRoot -Recurse -File |
    Where-Object {
        -not $_.FullName.StartsWith($javaPrefix, [System.StringComparison]::OrdinalIgnoreCase) -and
        -not $_.FullName.StartsWith($resPrefix, [System.StringComparison]::OrdinalIgnoreCase)
    } |
    Sort-Object FullName
foreach ($f in $otherTestFiles) {
    $srcRel = Get-RelativeUnixPath $root $f.FullName
    Add-Plan $srcRel "" "MANUAL_REVIEW" "File is outside src/test/java and src/test/resources"
}

Write-Host "=== QA Structure Reorganization Preview (READ-ONLY) ===" -ForegroundColor Cyan
Write-Host "Repo Root    : $root"
Write-Host "Base Package : $BasePackagePath"
Write-Host ""

$results | Format-Table -Wrap -AutoSize Status, Source, Destination, Reason | Out-String -Width 4096 | Write-Host

$total = $results.Count
$toMove = ($results | Where-Object Status -eq "TO_MOVE").Count
$ok = ($results | Where-Object Status -eq "ALREADY_ORGANIZED").Count
$conflicts = ($results | Where-Object Status -eq "CONFLICT").Count
$review = ($results | Where-Object Status -eq "MANUAL_REVIEW").Count

Write-Host "=== Summary ===" -ForegroundColor Cyan
Write-Host "Total files scanned : $total"
Write-Host "To move             : $toMove"
Write-Host "Already organized   : $ok"
Write-Host "Conflicts (skipped) : $conflicts"
Write-Host "Manual review       : $review"
Write-Host ""
Write-Host "No files were moved, edited, or deleted." -ForegroundColor Green
