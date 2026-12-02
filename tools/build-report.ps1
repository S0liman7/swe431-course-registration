# Builds the submission results in docs/results:
#   1. runs "mvn clean verify" (JUnit tests + JaCoCo coverage)      - skip with -SkipBuild
#   2. copies the JUnit results and the JaCoCo report into docs/results
#   3. applies the colorful theme to the JaCoCo pages
#   4. writes docs/results/report-data.js, which the dashboard (docs/results/index.html) reads
#
# Run from the project folder:
#   powershell -ExecutionPolicy Bypass -File tools\build-report.ps1
#   powershell -ExecutionPolicy Bypass -File tools\build-report.ps1 -SkipBuild   (reuse target/ from the last build)

param([switch]$SkipBuild)

$ErrorActionPreference = 'Stop'
$root    = Split-Path -Parent $PSScriptRoot
$results = Join-Path $root 'docs\results'
$theme   = Join-Path $PSScriptRoot 'report-theme'

function Find-Maven {
    $cmd = Get-Command mvn -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    $local = Get-ChildItem 'C:\Dev\tools' -Directory -Filter 'apache-maven-*' -ErrorAction SilentlyContinue |
             Sort-Object Name -Descending | Select-Object -First 1
    if ($local) { return (Join-Path $local.FullName 'bin\mvn.cmd') }
    throw 'Maven (mvn) was not found. Install Maven 3.8+ or add it to PATH.'
}

# ---------- 1. build ----------
if (-not $SkipBuild) {
    $mvn = Find-Maven
    Write-Host "Running: mvn clean verify" -ForegroundColor Cyan
    Push-Location $root
    try {
        & $mvn -B clean verify
        if ($LASTEXITCODE -ne 0) { throw "mvn clean verify failed (exit code $LASTEXITCODE)" }
    } finally { Pop-Location }
}

$surefire = Join-Path $root 'target\surefire-reports'
$jacoco   = Join-Path $root 'target\site\jacoco'
if (-not (Test-Path (Join-Path $jacoco 'jacoco.csv'))) { throw "No coverage report in $jacoco. Run without -SkipBuild first." }

# ---------- 2. copy results ----------
foreach ($pair in @(@($surefire, 'surefire-reports'), @($jacoco, 'coverage'))) {
    $dest = Join-Path $results $pair[1]
    if (Test-Path $dest) { Remove-Item $dest -Recurse -Force }
    Copy-Item $pair[0] $dest -Recurse
}

# ---------- 3. theme the JaCoCo pages ----------
Copy-Item (Join-Path $theme 'report.css')   (Join-Path $results 'coverage\jacoco-resources\report.css')   -Force
Copy-Item (Join-Path $theme 'prettify.css') (Join-Path $results 'coverage\jacoco-resources\prettify.css') -Force

# add a "Dashboard" link to the breadcrumb bar of every JaCoCo page
$coverageDir = Join-Path $results 'coverage'
$utf8 = New-Object Text.UTF8Encoding($false)
foreach ($page in (Get-ChildItem $coverageDir -Recurse -Filter '*.html')) {
    $relative = $page.FullName.Substring($coverageDir.Length + 1)
    $depth = ($relative -split '\\').Count - 1
    $href = ('../' * ($depth + 1)) + 'index.html'
    $html = [IO.File]::ReadAllText($page.FullName, $utf8)
    if ($html -notmatch 'el_dashboard') {
        $html = ([regex]'<span class="info">').Replace($html, "<span class=`"info`"><a href=`"$href`" class=`"el_dashboard`">&#8592; Dashboard</a>", 1)
        [IO.File]::WriteAllText($page.FullName, $html, $utf8)
    }
}

# ---------- 4. data for the dashboard ----------
function New-Counter($missed, $covered) {
    [ordered]@{ missed = [int]$missed; covered = [int]$covered }
}

$classes = @()
foreach ($row in (Import-Csv (Join-Path $results 'coverage\jacoco.csv'))) {
    $classes += [ordered]@{
        name        = $row.CLASS
        instruction = New-Counter $row.INSTRUCTION_MISSED $row.INSTRUCTION_COVERED
        branch      = New-Counter $row.BRANCH_MISSED      $row.BRANCH_COVERED
        line        = New-Counter $row.LINE_MISSED        $row.LINE_COVERED
        complexity  = New-Counter $row.COMPLEXITY_MISSED  $row.COMPLEXITY_COVERED
        method      = New-Counter $row.METHOD_MISSED      $row.METHOD_COVERED
    }
}

$suites = @()
$javaVersion = ''
foreach ($file in (Get-ChildItem (Join-Path $results 'surefire-reports') -Filter 'TEST-*.xml' | Sort-Object Name)) {
    [xml]$xml = Get-Content $file.FullName -Raw -Encoding UTF8
    $s = $xml.testsuite
    if (-not $javaVersion) {
        $p = $s.properties.property | Where-Object { $_.name -eq 'java.version' } | Select-Object -First 1
        if ($p) { $javaVersion = $p.value }
    }
    $cases = @()
    foreach ($tc in @($s.testcase)) {
        $status = 'passed'
        if ($tc.failure) { $status = 'failed' } elseif ($tc.error) { $status = 'error' } elseif ($tc.skipped) { $status = 'skipped' }
        $cases += [ordered]@{ name = $tc.name; time = [double]$tc.time; status = $status }
    }
    $suites += [ordered]@{
        name     = ($s.name -split '\.')[-1]
        tests    = [int]$s.tests
        failures = [int]$s.failures
        errors   = [int]$s.errors
        skipped  = [int]$s.skipped
        time     = [double]$s.time
        cases    = $cases
    }
}

$pom = Get-Content (Join-Path $root 'pom.xml') -Raw
function Get-PomValue($tag) { if ($pom -match "<$tag>([^<]+)</$tag>") { $Matches[1] } else { '' } }

$data = [ordered]@{
    generated   = (Get-Date).ToString('yyyy-MM-dd HH:mm')
    javaVersion = $javaVersion
    javaRelease = Get-PomValue 'maven.compiler.release'
    junit       = Get-PomValue 'junit.version'
    jacoco      = Get-PomValue 'jacoco.version'
    classes     = $classes
    suites      = $suites
}

$json = $data | ConvertTo-Json -Depth 8
$js = "// Generated by tools/build-report.ps1 - do not edit by hand.`r`nwindow.REPORT_DATA = $json;`r`n"
[IO.File]::WriteAllText((Join-Path $results 'report-data.js'), $js, (New-Object Text.UTF8Encoding($false)))

$total = 0; $failed = 0
foreach ($s in $suites) { $total += $s.tests; $failed += $s.failures + $s.errors }
Write-Host ""
Write-Host "Tests: $total run, $failed failed" -ForegroundColor $(if ($failed -eq 0) { 'Green' } else { 'Red' })
Write-Host "Dashboard: $(Join-Path $results 'index.html')" -ForegroundColor Green
