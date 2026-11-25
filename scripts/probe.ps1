#requires -Version 5.1
<#
    probe.ps1 - acceptance probe for a personalised ePassport test card.

    It does four things:
      1. runs the reference reader (ePassApi2TestTool --headless) against the card
         (or replays a previous run with -Replay);
      2. reads the facts that run produced (result.json + trace.log);
      3. asserts them against the expected DG set and the sample files on disk;
      4. prints PASS/FAIL per assertion and exits 0 or 1.

    The reference reader stays the judge: this script never re-implements a
    cryptographic check, it only compares the reader's own verdicts with what
    the project says should be there.

    Examples:
        .\scripts\probe.ps1 -Secret "CSCA32732010<2901178<8108038<2"
        .\scripts\probe.ps1 -Replay out\test-01          # offline regression

    Exit codes: 0 = all assertions passed, 1 = at least one failed,
                2 = could not run the fixture at all.
#>
[CmdletBinding()]
param(
    # Reference reader project (contains bin\Release\net7.0-windows\ePassApi2TestTool.exe)
    [string]$Fixture = '',
    # BAC secret: TD3 MRZ as one line (88 chars, CR/LF stripped) or the 30-char CS/CD string
    [string]$Secret = '',
    # Sample directory that was written to the card
    [string]$Samples = '',
    # Output directory for result.json / trace.log
    [string]$Out = '',
    # Replay an existing output directory instead of touching the card
    [string]$Replay = '',
    [int]$TimeoutSeconds = 120,
    [string]$Reader = '',
    # Regex of validation names whose "Suspicious" verdict is tolerated (PA / certificate only).
    # Empty means: no Suspicious verdict is tolerated at all.
    [string]$AllowSuspicious = ''
)

$ErrorActionPreference = 'Stop'
$repo = Split-Path -Parent $PSScriptRoot
if (-not $Fixture) { $Fixture = Join-Path $repo 'ePassApi2TestTool.net7.0' }
if (-not $Samples) { $Samples = Join-Path $repo 'releaseCS' }

$checks = New-Object System.Collections.Generic.List[object]
function Add-Check([string]$name, [bool]$ok, [string]$detail) {
    $checks.Add([pscustomobject]@{ Name = $name; Ok = $ok; Detail = $detail })
}

# ---------------------------------------------------------------- 1. run (or replay)
if ($Replay) {
    $outAbs = (Resolve-Path $Replay).Path
    $exitCode = 0
}
else {
    if (-not $Secret) { Write-Host '-Secret is required unless -Replay is used' -ForegroundColor Red; exit 2 }
    if (-not $Out) { $Out = Join-Path $repo ('probe-out\' + (Get-Date -Format 'yyyyMMdd-HHmmss')) }

    $exe = Join-Path $Fixture 'bin\Release\net7.0-windows\ePassApi2TestTool.exe'
    if (-not (Test-Path $exe)) {
        Write-Host "fixture not built: $exe" -ForegroundColor Red
        Write-Host "run: cd `"$Fixture`"; dotnet build ePassApi2TestTool.csproj -c Release" -ForegroundColor Yellow
        exit 2
    }

    New-Item -ItemType Directory -Force -Path $Out | Out-Null
    $outAbs = (Resolve-Path $Out).Path
    $argLine = '--headless --secret "' + $Secret + '" --timeout ' + $TimeoutSeconds + ' --out "' + $outAbs + '"'
    if ($Reader) { $argLine = '--reader "' + $Reader + '" ' + $argLine }

    $psi = New-Object System.Diagnostics.ProcessStartInfo
    $psi.FileName = $exe
    $psi.Arguments = $argLine
    $psi.UseShellExecute = $false
    $psi.RedirectStandardOutput = $true
    $psi.RedirectStandardError = $true

    $proc = [System.Diagnostics.Process]::Start($psi)
    $null = $proc.StandardOutput.ReadToEnd()
    $stderr = $proc.StandardError.ReadToEnd()
    $null = $proc.WaitForExit(($TimeoutSeconds + 60) * 1000)
    $exitCode = $proc.ExitCode

    if ($stderr) { Write-Host $stderr -ForegroundColor DarkRed }
}

$resultPath = Join-Path $outAbs 'result.json'
$tracePath = Join-Path $outAbs 'trace.log'

if (-not (Test-Path $resultPath)) {
    Write-Host "no result.json in $outAbs (fixture exit $exitCode)" -ForegroundColor Red
    exit 2
}

$r = Get-Content $resultPath -Raw -Encoding UTF8 | ConvertFrom-Json

# ---------------------------------------------------------------- 2. basic
Add-Check 'reader found' ($r.reader -ne $null -and $r.reader -ne '') ([string]$r.reader)
Add-Check 'process completed' ($r.complete.result -eq 'OK') ('result=' + $r.complete.result + ' ex=' + $r.complete.exception)

if ($r.complete.result -ne 'OK') {
    $checks | ForEach-Object { '  {0,-38} {1,-5} {2}' -f $_.Name, $(if ($_.Ok) { 'PASS' } else { 'FAIL' }), $_.Detail }
    exit 1
}

# ---------------------------------------------------------------- 3. size of every file read
$sizes = @{}
$current = $null
foreach ($line in Get-Content $tracePath) {
    if ($line -match 'Select File: (\w+) - succeded') { $current = $Matches[1] }
    elseif ($line -match 'Read (\d+) bytes' -and $current) {
        $sizes[$current] = [int]$Matches[1]
        $current = $null
    }
}

$fileMap = @{
    'COM'  = 'ef.com.bin'; 'SOD' = 'sod.bin'
    'DG01' = 'dg1.bin'; 'DG02' = 'dg2.bin'; 'DG03' = 'dg3.bin'; 'DG04' = 'dg4.bin'
    'DG05' = 'dg5.bin'; 'DG06' = 'dg6.bin'; 'DG07' = 'dg7.bin'; 'DG08' = 'dg8.bin'
    'DG09' = 'dg9.bin'; 'DG10' = 'dg10.bin'; 'DG11' = 'dg11.bin'; 'DG12' = 'dg12.bin'
    'DG13' = 'dg13.bin'; 'DG14' = 'dg14.bin'; 'DG15' = 'dg15.bin'; 'DG16' = 'dg16.bin'
}

$expected = @{}
foreach ($label in $fileMap.Keys) {
    $sample = Join-Path $Samples $fileMap[$label]
    if (Test-Path $sample) { $expected[$label] = (Get-Item $sample).Length }
}

foreach ($label in ($expected.Keys | Sort-Object)) {
    $want = $expected[$label]
    $got = $sizes[$label]
    Add-Check ('size ' + $label) ($got -eq $want) ('expected ' + $want + ', read ' + $(if ($null -eq $got) { 'nothing' } else { $got }))
}

foreach ($label in ($sizes.Keys | Sort-Object)) {
    if (-not $expected.ContainsKey($label) -and $fileMap.ContainsKey($label)) {
        Add-Check ('unexpected ' + $label) $false ('read ' + $sizes[$label] + ' bytes, no sample file')
    }
}

# ---------------------------------------------------------------- 4. verdicts
$v = @{}
foreach ($entry in $r.validations) { $v[$entry.fullname] = $entry.resultEnum }

foreach ($label in ($expected.Keys | Where-Object { $_ -like 'DG*' } | Sort-Object)) {
    $name = 'ChipDataAuthenticity_PA_HashCompare_' + $label
    Add-Check $name ($v[$name] -eq 'Valid') ([string]$v[$name])
}

Add-Check 'ChipAccess_BAC' ($v['ChipAccess_BAC'] -eq 'Valid') ([string]$v['ChipAccess_BAC'])
Add-Check 'ChipAuthenticity_AA' ($v['ChipAuthenticity_AA'] -eq 'Valid') ([string]$v['ChipAuthenticity_AA'])
Add-Check 'CrossCheckDatagroups_COM_SOD' ($v['CrossCheckDatagroups_COM_SOD'] -eq 'Valid') ([string]$v['CrossCheckDatagroups_COM_SOD'])

# ---------------------------------------------------------------- 5. no data-class Suspicious
$dataClass = '^(CrossCheckDatagroups|CrossCheckMRZ|ChipDataAuthenticity_PA_(HashCompare|Content|Presence)|ChipDataAuthenticity_Content|ChipDataAuthenticity_Presence|ChipAccess)'
$bad = @()
foreach ($entry in $r.validations) {
    if ($entry.resultEnum -eq 'Suspicious') {
        if ($AllowSuspicious -and $entry.fullname -match $AllowSuspicious) { continue }
        if ($entry.fullname -match $dataClass) { $bad += $entry.fullname }
    }
}
Add-Check 'no data-class Suspicious' ($bad.Count -eq 0) ($(if ($bad.Count -eq 0) { 'none' } else { $bad -join ', ' }))

# ---------------------------------------------------------------- 6. EF.COM tag set (from the card, via trace)
$efcomHex = $null
foreach ($line in Get-Content $tracePath) {
    if ($line -match 'Data EFCOM:\s*([0-9A-Fa-f]+)') { $efcomHex = $Matches[1]; break }
}
if (-not $efcomHex) {
    $efcom = Join-Path $Samples 'ef.com.bin'
    if (Test-Path $efcom) {
        $bytes = [IO.File]::ReadAllBytes($efcom)
        $efcomHex = (($bytes | ForEach-Object { '{0:X2}' -f $_ }) -join '')
    }
}

if (-not $efcomHex) {
    Add-Check 'ef.com tag set' $false 'EF.COM not found in trace or samples'
}
else {
    $b = @()
    for ($i = 0; $i -lt $efcomHex.Length; $i += 2) { $b += [Convert]::ToByte($efcomHex.Substring($i, 2), 16) }
    $idx = -1
    for ($i = 0; $i -lt $b.Length - 1; $i++) { if ($b[$i] -eq 0x5C) { $idx = $i; break } }
    if ($idx -lt 0) {
        Add-Check 'ef.com tag set' $false 'no 0x5C tag list in EF.COM'
    }
    else {
        $count = $b[$idx + 1]
        $tags = @()
        for ($j = 0; $j -lt $count; $j++) { $tags += $b[$idx + 2 + $j] }

        # expected: every DG that exists in the sample set, plus SOD (0x77); COM (0x60) is optional
        $dgTags = @{ 1 = 0x61; 2 = 0x75; 3 = 0x63; 4 = 0x76; 5 = 0x65; 6 = 0x66; 7 = 0x67; 8 = 0x68
                     9 = 0x69; 10 = 0x6A; 11 = 0x6B; 12 = 0x6C; 13 = 0x6D; 14 = 0x6E; 15 = 0x6F; 16 = 0x70 }
        $expectTags = @()
        foreach ($label in $expected.Keys) {
            if ($label -like 'DG*') { $expectTags += $dgTags[[int]($label -replace 'DG', '')] }
        }
        $expectTags += 0x77

        $missing = @($expectTags | Where-Object { $tags -notcontains $_ })
        $extra   = @($tags | Where-Object { $expectTags -notcontains $_ -and $_ -ne 0x60 })

        $detail = 'tags=' + (($tags | ForEach-Object { '{0:X2}' -f $_ }) -join ' ')
        if ($missing.Count) { $detail += ' missing=' + (($missing | ForEach-Object { '{0:X2}' -f $_ }) -join ' ') }
        if ($extra.Count)   { $detail += ' unexpected=' + (($extra | ForEach-Object { '{0:X2}' -f $_ }) -join ' ') }
        Add-Check 'ef.com tag set' (($missing.Count -eq 0) -and ($extra.Count -eq 0)) $detail
    }
}

# ---------------------------------------------------------------- report
Write-Host ''
Write-Host ('probe: ' + $outAbs) -ForegroundColor Cyan
Write-Host ('reader: ' + $r.reader + '   host: ' + $r.machine) -ForegroundColor DarkGray
Write-Host ''
$failed = 0
foreach ($c in $checks) {
    if (-not $c.Ok) { $failed++ }
    Write-Host ('  {0,-38} {1,-5} {2}' -f $c.Name, $(if ($c.Ok) { 'PASS' } else { 'FAIL' }), $c.Detail) -ForegroundColor $(if ($c.Ok) { 'Green' } else { 'Red' })
}
Write-Host ''
if ($failed -eq 0) {
    Write-Host ('RESULT: PASS (' + $checks.Count + ' assertions)') -ForegroundColor Green
    exit 0
}
Write-Host ('RESULT: FAIL (' + $failed + ' of ' + $checks.Count + ' assertions failed)') -ForegroundColor Red
exit 1
