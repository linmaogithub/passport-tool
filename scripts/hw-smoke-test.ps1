#requires -Version 5.1
<#
    Real-card smoke / closed-loop test.

    Read-only by default:
      .\scripts\hw-smoke-test.ps1 -Yes

    Full personalization (ERASES the test card):
      .\scripts\hw-smoke-test.ps1 -Yes -Personalize -Mrz "..."

    The log is written to .\hw-logs\hw-test-<timestamp>.log
#>

[CmdletBinding()]
param(
    [string]$Jar,
    [switch]$Personalize,
    [string]$Mrz,
    [switch]$IncludeGp,
    [switch]$Yes
)

$ErrorActionPreference = 'Stop'

if (-not $Yes) {
    Write-Host 'This script accesses a card. Re-run with -Yes after confirming it is a TEST card.' -ForegroundColor Yellow
    exit 1
}

if (-not $Jar) {
    $Jar = Join-Path (Get-Location) 'target\passport-tool-jar-with-dependencies.jar'
}
if (-not (Test-Path -LiteralPath $Jar)) {
    Write-Host ('Jar not found: {0}' -f $Jar) -ForegroundColor Red
    Write-Host 'Run: mvn -B -DskipTests package' -ForegroundColor Yellow
    exit 1
}

if ($Personalize -and [string]::IsNullOrWhiteSpace($Mrz)) {
    Write-Host '-Personalize requires -Mrz "<full MRZ or 30-char BAC MRZ>".' -ForegroundColor Red
    exit 1
}

$java = (Get-Command java -ErrorAction SilentlyContinue)
if (-not $java) {
    Write-Host 'java not found in PATH.' -ForegroundColor Red
    exit 1
}

$logDir = Join-Path (Get-Location) 'hw-logs'
New-Item -ItemType Directory -Path $logDir -Force | Out-Null
$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$log = Join-Path $logDir ('hw-test-{0}.log' -f $stamp)

$script:failures = 0

function Write-Section([string]$title) {
    Add-Content -LiteralPath $log -Value ''
    Add-Content -LiteralPath $log -Value ('===== {0} =====' -f $title)
    Write-Host ''
    Write-Host ('===== {0} =====' -f $title) -ForegroundColor Cyan
}

function Invoke-Step([string]$name, [string[]]$Arguments) {
    Write-Section $name
    Write-Host ('java -jar {0} {1}' -f $Jar, ($Arguments -join ' ')) -ForegroundColor DarkGray
    Add-Content -LiteralPath $log -Value ('command: java -jar {0} {1}' -f $Jar, ($Arguments -join ' '))

    $output = & $java.Source -jar $Jar @Arguments 2>&1
    $code = $LASTEXITCODE
    $output | ForEach-Object {
        Write-Host $_
        Add-Content -LiteralPath $log -Value $_
    }
    Add-Content -LiteralPath $log -Value ('EXIT={0}' -f $code)
    Write-Host ('EXIT={0}' -f $code) -ForegroundColor $(if ($code -eq 0) { 'Green' } else { 'Red' })
    if ($code -ne 0) {
        $script:failures++
    }
}

Write-Section 'Environment'
$envLines = @(
    ('date       : {0}' -f (Get-Date -Format 'yyyy-MM-dd HH:mm:ss zzz')),
    ('os         : {0}' -f [System.Environment]::OSVersion.VersionString),
    ('java       : {0}' -f (& $java.Source -version 2>&1 | Select-Object -First 1)),
    ('jar        : {0}' -f (Resolve-Path $Jar).Path),
    ('personalize: {0}' -f $Personalize),
    ('gp info    : {0}' -f $IncludeGp)
)
$envLines | ForEach-Object { Write-Host $_; Add-Content -LiteralPath $log -Value $_ }

Invoke-Step 'version' @('--version')
if ($IncludeGp) {
    Invoke-Step 'gp --info' @('gp', '--info')
}
Invoke-Step 'read --all' @('read', '--all')
Invoke-Step 'lds parse --sod' @('lds', 'parse', '--sod')
Invoke-Step 'lds parse --efcom' @('lds', 'parse', '--efcom')
Invoke-Step 'aa do' @('aa', 'do')

if ($Personalize) {
    Invoke-Step 'applet install' @('applet', 'install')
    Invoke-Step 'init --all' @('init', '--mrz', $Mrz, '--all', '-y')
    Invoke-Step 'read --all (after init)' @('read', '--all')
    Invoke-Step 'aa install' @('aa', 'install')
    Invoke-Step 'aa do (after install)' @('aa', 'do')
}

Write-Section 'Read files'
# read --all writes read_* into workDir (.\release by default), not the current directory
$readSearch = @((Join-Path (Get-Location) 'release'), (Get-Location).Path)
$readFiles = @()
foreach ($dir in $readSearch) {
    if (-not (Test-Path -LiteralPath $dir)) { continue }
    $found = Get-ChildItem -LiteralPath $dir -Filter 'read_*' -File -ErrorAction SilentlyContinue
    if ($found) { $readFiles = $found; break }
}
if ($readFiles) {
    foreach ($file in $readFiles) {
        $hash = (Get-FileHash -LiteralPath $file.FullName -Algorithm SHA256).Hash.ToLower()
        $line = ('{0}  {1}  {2}' -f $hash, $file.Length, $file.Name)
        Write-Host $line
        Add-Content -LiteralPath $log -Value $line
    }
} else {
    Write-Host 'no read_* files'
    Add-Content -LiteralPath $log -Value 'no read_* files'
}

Write-Section 'Summary'
$summary = ('Failures: {0} / log: {1}' -f $script:failures, $log)
Write-Host $summary -ForegroundColor $(if ($script:failures -eq 0) { 'Green' } else { 'Yellow' })
Add-Content -LiteralPath $log -Value $summary

if ($script:failures -gt 0) {
    exit 1
}
exit 0
