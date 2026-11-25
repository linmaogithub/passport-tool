#requires -Version 5.1
<#
    hw-regression.ps1 - real-card regression for the v0.1.0-alpha build.

    Covers everything that was NOT re-run after the 2026-11-26 connection-layer
    change, and checks the results instead of trusting exit codes:

      1. applet status / install
      2. init --all            -> read --all, byte-compare every DG with release/
      3. aa install / aa do    -> signature must be reported Valid
      4. init --with-com       -> EF.COM must be 27 B and list 0x60
      5. restore standard      -> EF.COM must be 26 B and not list 0x60
      6. init --force          -> legacy delete+reinstall path still works
      7. probe.ps1             -> 19 assertions against the reference reader

    THIS SCRIPT WRITES TO THE CARD (and deletes the applet in step 6).
    Only run it with a TEST card. -Yes is required.

    Examples:
        .\scripts\hw-regression.ps1 -Yes
        .\scripts\hw-regression.ps1 -Yes -WorkDir ..\test-workdir -SkipForce
        .\scripts\hw-regression.ps1 -Yes -Plan        # print steps, touch nothing

    Output: hw-logs\hw-regression-<timestamp>.log / .json
    Exit: 0 = every assertion passed, 1 = at least one failed, 2 = could not start.
#>

[CmdletBinding()]
param(
    [switch]$Yes,
    [switch]$Plan,
    [string]$Jar = '',
    [string]$WorkDir = '',
    [string]$Fixture = '',
    [string]$Mrz = '',
    [int]$StepTimeoutSeconds = 180,
    [switch]$SkipForce,
    [switch]$SkipProbe
)

$ErrorActionPreference = 'Stop'

# ------------------------------------------------------------------ locations
$scriptDir = $PSScriptRoot
$repo = Split-Path -Parent $scriptDir

if (-not $WorkDir) {
    if (Test-Path (Join-Path (Get-Location) 'passport-tool.json')) { $WorkDir = (Get-Location).Path }
    elseif (Test-Path (Join-Path $repo '..\test-workdir\passport-tool.json')) { $WorkDir = (Resolve-Path (Join-Path $repo '..\test-workdir')).Path }
    elseif (Test-Path (Join-Path $repo 'passport-tool.json')) { $WorkDir = $repo }
}
if (-not $WorkDir) {
    Write-Host 'Cannot find a work dir with passport-tool.json. Pass -WorkDir.' -ForegroundColor Red
    exit 2
}
$WorkDir = (Resolve-Path $WorkDir).Path

if (-not $Jar) {
    $candidates = @(
        (Join-Path $repo 'target\passport-tool-jar-with-dependencies.jar'),
        (Join-Path $repo '..\release-assets\passport-tool-jar-with-dependencies.jar'),
        (Join-Path $repo 'release-assets\passport-tool-jar-with-dependencies.jar')
    )
    foreach ($c in $candidates) { if (Test-Path $c) { $Jar = (Resolve-Path $c).Path; break } }
}
if (-not $Jar -or -not (Test-Path $Jar)) {
    Write-Host 'Jar not found. Build it (mvn -B -DskipTests package) or pass -Jar.' -ForegroundColor Red
    exit 2
}

if (-not $Fixture) {
    $candidates = @(
        (Join-Path $repo 'ePassApi2TestTool.net7.0'),
        (Join-Path $repo '..\reference\ePassApi2TestTool.net7.0')
    )
    foreach ($c in $candidates) { if (Test-Path (Join-Path $c 'bin\Release\net7.0-windows\ePassApi2TestTool.exe')) { $Fixture = (Resolve-Path $c).Path; break } }
}

$samples = Join-Path $WorkDir 'release'
if (-not $Mrz) {
    $mrzFile = Join-Path $samples 'mrz.txt'
    if (Test-Path $mrzFile) { $Mrz = (Get-Content $mrzFile -Raw).Trim() }
}
if (-not $Mrz) {
    Write-Host 'No MRZ. Pass -Mrz or provide <workdir>\release\mrz.txt.' -ForegroundColor Red
    exit 2
}

$java = Get-Command java -ErrorAction SilentlyContinue
if (-not $java) { Write-Host 'java not found in PATH.' -ForegroundColor Red; exit 2 }

if (-not $Plan -and -not $Yes) {
    Write-Host 'This script ERASES and rewrites the card and deletes/reinstalls the applet.' -ForegroundColor Yellow
    Write-Host 'Confirm it is a TEST card, then re-run with -Yes (or use -Plan to preview).' -ForegroundColor Yellow
    exit 2
}

# ------------------------------------------------------------------ logging
$logDir = Join-Path $WorkDir 'hw-logs'
New-Item -ItemType Directory -Path $logDir -Force | Out-Null
$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$logPath = Join-Path $logDir ('hw-regression-{0}.log' -f $stamp)
$jsonPath = Join-Path $logDir ('hw-regression-{0}.json' -f $stamp)

$script:steps = New-Object System.Collections.Generic.List[object]
$script:checks = New-Object System.Collections.Generic.List[object]

function Write-Line([string]$text, [string]$color = 'Gray') {
    Write-Host $text -ForegroundColor $color
    Add-Content -LiteralPath $logPath -Value $text
}

function Add-Check([string]$name, [bool]$ok, [string]$detail = '') {
    $script:checks.Add([pscustomobject]@{ name = $name; ok = $ok; detail = $detail })
    $mark = if ($ok) { 'PASS' } else { 'FAIL' }
    $color = if ($ok) { 'Green' } else { 'Red' }
    Write-Line ('  [{0}] {1}{2}' -f $mark, $name, $(if ($detail) { ' - ' + $detail } else { '' })) $color
}

# java -version writes to stderr; with $ErrorActionPreference='Stop' that raises
# NativeCommandError, so every native call that may use stderr goes through here.
function Invoke-Native([string]$exe, [string[]]$nativeArgs) {
    $old = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try {
        $text = (& $exe @nativeArgs 2>&1 | Out-String)
        $code = $LASTEXITCODE
    } finally {
        $ErrorActionPreference = $old
    }
    return [pscustomobject]@{ Text = $text; Exit = $code }
}

function Get-JavaVersionLine {
    $r = Invoke-Native $java.Source @('-version')
    $line = (($r.Text -split "`r?`n") | Where-Object { $_ -match 'version' } | Select-Object -First 1)
    if ($line) { $line = $line -replace '^.*?:\s*(?=(openjdk|java))', '' }
    return $line.Trim()
}

function Invoke-Tool([string]$label, [string[]]$toolArgs) {
    Write-Line ''
    Write-Line ('== {0}' -f $label) 'Cyan'
    $cmdText = 'java -jar "{0}" {1}' -f $Jar, ($toolArgs -join ' ')
    Write-Line ('   $ ' + $cmdText) 'DarkGray'

    $sw = [System.Diagnostics.Stopwatch]::StartNew()
    $psi = New-Object System.Diagnostics.ProcessStartInfo
    $psi.FileName = $java.Source
    $psi.Arguments = ('-jar "{0}" {1}' -f $Jar, (($toolArgs | ForEach-Object { if ($_ -match '\s') { '"{0}"' -f $_ } else { $_ } }) -join ' '))
    $psi.WorkingDirectory = $WorkDir
    $psi.UseShellExecute = $false
    $psi.RedirectStandardOutput = $true
    $psi.RedirectStandardError = $true
    $psi.CreateNoWindow = $true

    $proc = [System.Diagnostics.Process]::Start($psi)
    $out = $proc.StandardOutput.ReadToEnd()
    $err = $proc.StandardError.ReadToEnd()
    if (-not $proc.WaitForExit($StepTimeoutSeconds * 1000)) {
        try { $proc.Kill() } catch { }
        $code = 124
        $err = $err + "`n[timeout after $StepTimeoutSeconds s]"
    } else {
        $code = $proc.ExitCode
    }
    $sw.Stop()

    foreach ($line in ($out -split "`r?`n")) { if ($line -ne '') { Write-Line ('   ' + $line) 'Gray' } }
    foreach ($line in ($err -split "`r?`n")) { if ($line -ne '') { Write-Line ('   ! ' + $line) 'DarkYellow' } }
    Write-Line ('   exit={0}  ({1:N1}s)' -f $code, $sw.Elapsed.TotalSeconds) $(if ($code -eq 0) { 'Green' } else { 'Red' })

    $script:steps.Add([pscustomobject]@{
        label = $label; command = $cmdText; exit = $code
        seconds = [math]::Round($sw.Elapsed.TotalSeconds, 1)
        stdout = $out; stderr = $err
    })
    return [pscustomobject]@{ Exit = $code; Out = $out; Err = $err }
}

# read_<dg>.bin  ->  release/<dg>.bin
$readPairs = @(
    @{ read = 'read_dg1.bin'; src = 'dg1.bin' },
    @{ read = 'read_dg2.bin'; src = 'dg2.bin' },
    @{ read = 'read_dg11.bin'; src = 'dg11.bin' },
    @{ read = 'read_dg12.bin'; src = 'dg12.bin' },
    @{ read = 'read_dg15.bin'; src = 'dg15.bin' },
    @{ read = 'read_sod.bin'; src = 'sod.bin' },
    @{ read = 'read_ef.com.bin'; src = 'ef.com.bin' }
)

function Test-RoundTrip([string]$phase) {
    foreach ($p in $readPairs) {
        $readPath = Join-Path $samples $p.read
        $srcPath = Join-Path $samples $p.src
        if (-not (Test-Path $readPath)) { Add-Check ("$phase : $($p.read) exists") $false 'missing'; continue }
        if (-not (Test-Path $srcPath)) { Add-Check ("$phase : $($p.src) exists") $false 'source missing'; continue }
        $rh = (Get-FileHash $readPath -Algorithm SHA256).Hash.ToLower()
        $sh = (Get-FileHash $srcPath -Algorithm SHA256).Hash.ToLower()
        Add-Check ("$phase : $($p.src) byte-identical") ($rh -eq $sh) ('read {0} B vs source {1} B' -f (Get-Item $readPath).Length, (Get-Item $srcPath).Length)
    }
}

function Get-EfcomFacts {
    $path = Join-Path $samples 'read_ef.com.bin'
    if (-not (Test-Path $path)) { return $null }
    $bytes = [System.IO.File]::ReadAllBytes($path)
    $hex = ($bytes | ForEach-Object { $_.ToString('x2') }) -join ' '
    $r = Invoke-Tool 'lds parse --efcom (read-back)' @('lds', 'parse', '--efcom', '--file', $path)
    [pscustomobject]@{ Length = $bytes.Length; Hex = $hex; Text = $r.Out; Exit = $r.Exit }
}

# ------------------------------------------------------------------ run
Write-Line '================================================================' 'Cyan'
Write-Line (' passport-tool real-card regression  {0}' -f (Get-Date -Format 'yyyy-MM-dd HH:mm:ss zzz')) 'Cyan'
Write-Line '================================================================' 'Cyan'
Write-Line (' os      : {0}' -f [System.Environment]::OSVersion.VersionString)
Write-Line (' java    : {0}' -f (Get-JavaVersionLine))
Write-Line (' jar     : {0}' -f $Jar)
Write-Line (' workdir : {0}' -f $WorkDir)
Write-Line (' samples : {0}' -f $samples)
Write-Line (' mrz     : {0} ({1} chars)' -f $Mrz, $Mrz.Length)
Write-Line (' fixture : {0}' -f $(if ($Fixture) { $Fixture } else { '(not found - probe will be skipped)' }))

if ($Plan) {
    Write-Line ''
    Write-Line 'PLAN (nothing executed):' 'Yellow'
    @(
        'lds export --aa/--sod     (only if release\keys is empty)',
        'applet status',
        'applet install            (only if not installed)',
        'init --mrz <mrz> --all -y',
        'read --all                + byte-compare 7 DGs',
        'aa install',
        'aa do                     (expect: Valid)',
        'init --mrz <mrz> --all -y --with-com',
        'read --efcom              (expect: 27 B, lists 0x60)',
        'init --mrz <mrz> --all -y (restore standard)',
        'read --efcom              (expect: 26 B, no 0x60)',
        'init --mrz <mrz> --all -y --force',
        'read --all                + byte-compare 7 DGs',
        'aa install ; aa do        (re-install after --force)',
        'probe.ps1                 (19 assertions, reference reader)'
    ) | ForEach-Object { Write-Line ('   - ' + $_) }
    exit 0
}

$failuresBefore = 0

# --- 0. version + preflight
$v = Invoke-Tool 'version' @('--version')
Add-Check 'tool runs (--version exit 0)' ($v.Exit -eq 0)

# --- 0b. AA/SOD key material: aa install needs release\keys\aa_private.der
#         (the exported test keys are the same public ones the jar ships)
$aaKey = Join-Path $samples 'keys\aa_private.der'
if (-not (Test-Path $aaKey)) {
    Write-Line '   release\keys is empty - exporting the public test keys first' 'Yellow'
    $exAa = Invoke-Tool 'lds export --aa' @('lds', 'export', '--aa')
    Add-Check 'lds export --aa' ($exAa.Exit -eq 0)
    $exSod = Invoke-Tool 'lds export --sod' @('lds', 'export', '--sod')
    Add-Check 'lds export --sod' ($exSod.Exit -eq 0)
}
Add-Check 'AA private key present in release\keys' (Test-Path $aaKey) $aaKey

# --- 1. applet status / install
$st = Invoke-Tool 'applet status' @('applet', 'status')
$installed = ($st.Exit -eq 0)
Add-Check 'applet status returned a definite answer (0=installed / 1=absent)' ($st.Exit -eq 0 -or $st.Exit -eq 1) ('exit=' + $st.Exit)
if (-not $installed) {
    $ins = Invoke-Tool 'applet install' @('applet', 'install')
    Add-Check 'applet install' ($ins.Exit -eq 0)
} else {
    Write-Line '   applet already installed - no install needed' 'Green'
}

# --- 2. init --all + read + byte compare
$i1 = Invoke-Tool 'init --all (standard)' @('init', '--mrz', $Mrz, '--all', '-y')
Add-Check 'init --all exit 0' ($i1.Exit -eq 0)
$r1 = Invoke-Tool 'read --all (after init)' @('read', '--all')
Add-Check 'read --all exit 0' ($r1.Exit -eq 0)
Test-RoundTrip 'after init --all'

# --- 3. aa install + aa do
$ai = Invoke-Tool 'aa install' @('aa', 'install')
Add-Check 'aa install exit 0' ($ai.Exit -eq 0) 
Add-Check 'aa install reported success' ($ai.Out -match 'AA private key installed successfully')
$ad = Invoke-Tool 'aa do' @('aa', 'do')
Add-Check 'aa do exit 0' ($ad.Exit -eq 0)
Add-Check 'aa do signature Valid' (($ad.Out -match 'Valid') -and ($ad.Out -notmatch 'Invalid'))
Add-Check 'aa do not skipped' ($ad.Out -notmatch 'Skipped')

# --- 4. --with-com
$i2 = Invoke-Tool 'init --with-com' @('init', '--mrz', $Mrz, '--all', '-y', '--with-com')
Add-Check 'init --with-com exit 0' ($i2.Exit -eq 0)
$null = Invoke-Tool 'read --efcom (with-com)' @('read', '--efcom')
$ef2 = Get-EfcomFacts
if ($ef2) {
    Add-Check 'EF.COM with 0x60 is 27 B' ($ef2.Length -eq 27) ('got ' + $ef2.Length + ' B')
    Add-Check 'EF.COM lists 0x60' ($ef2.Text -match '0x60')
} else {
    Add-Check 'EF.COM read-back present' $false
}

# --- 5. restore standard EF.COM
$i3 = Invoke-Tool 'init --all (restore standard)' @('init', '--mrz', $Mrz, '--all', '-y')
Add-Check 'restore init exit 0' ($i3.Exit -eq 0)
$null = Invoke-Tool 'read --efcom (restored)' @('read', '--efcom')
$ef3 = Get-EfcomFacts
if ($ef3) {
    Add-Check 'EF.COM without 0x60 is 26 B' ($ef3.Length -eq 26) ('got ' + $ef3.Length + ' B')
    Add-Check 'EF.COM does not list 0x60' ($ef3.Text -notmatch '0x60')
} else {
    Add-Check 'EF.COM read-back present (restored)' $false
}

# --- 6. init --force (delete + reinstall applet)
if ($SkipForce) {
    Write-Line '   -SkipForce: skipped the legacy delete+reinstall path' 'Yellow'
} else {
    $i4 = Invoke-Tool 'init --force (delete + reinstall applet)' @('init', '--mrz', $Mrz, '--all', '-y', '--force')
    Add-Check 'init --force exit 0' ($i4.Exit -eq 0)
    $r4 = Invoke-Tool 'read --all (after --force)' @('read', '--all')
    Add-Check 'read --all after --force exit 0' ($r4.Exit -eq 0)
    Test-RoundTrip 'after init --force'
    # --force reinstalls the applet, so the AA key is gone: put it back
    $ai2 = Invoke-Tool 'aa install (after --force)' @('aa', 'install')
    Add-Check 'aa install after --force exit 0' ($ai2.Exit -eq 0)
    $ad2 = Invoke-Tool 'aa do (after --force)' @('aa', 'do')
    Add-Check 'aa do after --force Valid' (($ad2.Out -match 'Valid') -and ($ad2.Out -notmatch 'Invalid'))
}

# --- 7. third-party probe
if ($SkipProbe) {
    Write-Line '   -SkipProbe: skipped the reference-reader probe' 'Yellow'
} elseif (-not $Fixture) {
    Write-Line '   reference reader fixture not built; skipping probe' 'Yellow'
    Add-Check 'probe.ps1 available' $false 'fixture not built (dotnet build in reference/ePassApi2TestTool.net7.0)'
} else {
    Write-Line ''
    Write-Line '== probe.ps1 (19 assertions, reference reader)' 'Cyan'
    $probeOut = Join-Path $logDir ('probe-' + $stamp)
    $probeScript = Join-Path $scriptDir 'probe.ps1'
    if (-not (Test-Path $probeScript)) {
        Add-Check 'probe.ps1 found' $false $probeScript
    } else {
        $pout = & powershell -NoProfile -ExecutionPolicy Bypass -File $probeScript `
            -Fixture $Fixture -Samples $samples -Secret $Mrz -Out $probeOut 2>&1
        $pcode = $LASTEXITCODE
        foreach ($line in $pout) { Write-Line ('   ' + $line) 'Gray' }
        Add-Check 'probe.ps1 exit 0 (19/19)' ($pcode -eq 0) ('exit=' + $pcode)
    }
}

# ------------------------------------------------------------------ summary
$failed = @($script:checks | Where-Object { -not $_.ok })
Write-Line ''
Write-Line '================================================================' 'Cyan'
Write-Line (' RESULT: {0}/{1} checks passed' -f ($script:checks.Count - $failed.Count), $script:checks.Count) $(if ($failed.Count -eq 0) { 'Green' } else { 'Red' })
foreach ($f in $failed) { Write-Line ('   FAIL: ' + $f.name + ' ' + $f.detail) 'Red' }
Write-Line (' log  : ' + $logPath)
Write-Line (' json : ' + $jsonPath)
Write-Line '================================================================' 'Cyan'

$report = [pscustomobject]@{
    generated = (Get-Date -Format 'o')
    machine   = $env:COMPUTERNAME
    os        = [System.Environment]::OSVersion.VersionString
    java      = (Get-JavaVersionLine)
    jar       = $Jar
    workdir   = $WorkDir
    samples   = $samples
    mrz       = $Mrz
    fixture   = $Fixture
    checks    = $script:checks
    steps     = $script:steps
    passed    = $script:checks.Count - $failed.Count
    total     = $script:checks.Count
    failed    = $failed.Count
}
$json = $report | ConvertTo-Json -Depth 6
[System.IO.File]::WriteAllText($jsonPath, $json, (New-Object System.Text.UTF8Encoding($false)))

if ($failed.Count -gt 0) { exit 1 }
exit 0
