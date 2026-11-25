#requires -Version 5.1
<#
    Pre-push safety check.

    Scans the files tracked by Git (and reports the working-tree status) for
    content that must never be published: test workspaces with real documents,
    printable templates, private keys outside the public test-key directory,
    CAP files outside the applet resource directory, and build output.

    Exit code 0 = safe, 1 = blocked.
#>

$ErrorActionPreference = 'Stop'

try {
    $root = (& git rev-parse --show-toplevel 2>$null)
    if (-not $root) { throw 'not a git repository' }
} catch {
    Write-Host 'BLOCK: not inside a git repository.' -ForegroundColor Red
    exit 1
}

Set-Location $root

$tracked = @(& git ls-files)
if ($tracked.Count -eq 0) {
    Write-Host 'BLOCK: no tracked files.' -ForegroundColor Red
    exit 1
}

$blockers = New-Object System.Collections.Generic.List[string]

function Add-Blocker([string]$path, [string]$reason) {
    $script:blockers.Add(('BLOCK: {0}  <- {1}' -f $path, $reason))
}

foreach ($path in $tracked) {
    # test/real-document workspaces at repository root
    if ($path -match '^(chuanwenhao|liweishen|ZLS|LAS|release[^/]*)/') {
        Add-Blocker $path 'test workspace / personal document directory'
    }

    # printable ID templates and archives
    if ($path -match '\.(docx|pdf|zip)$') {
        Add-Blocker $path 'document/archive file'
    }

    # private keys: only the explicitly public test keys are allowed
    $name = Split-Path -Leaf $path
    if (($name -match '_private.*\.der$' -or $name -match '^private.*\.der$') -and
        $path -notmatch '^src/main/resources/keys/') {
        Add-Blocker $path 'private key outside src/main/resources/keys'
    }

    # CAP files: only the published test applet
    if ($path -match '\.cap$' -and $path -notmatch '^src/main/resources/applet/') {
        Add-Blocker $path 'CAP outside src/main/resources/applet'
    }

    # local config with GP keys / reader settings
    if ($path -eq 'passport-tool.json') {
        Add-Blocker $path 'local passport-tool.json must not be committed'
    }

    # build output
    if ($path -match '^target/') {
        Add-Blocker $path 'build output'
    }
}

Write-Host ''
Write-Host 'Working tree:' -ForegroundColor Cyan
$status = @(& git status --porcelain)
if ($status.Count -eq 0) {
    Write-Host '  clean'
} else {
    $status | ForEach-Object { Write-Host ('  ' + $_) }
    Write-Host '  (review the list above before pushing)' -ForegroundColor Yellow
}

Write-Host ''
if ($blockers.Count -gt 0) {
    Write-Host ('BLOCKED: {0} forbidden tracked file(s).' -f $blockers.Count) -ForegroundColor Red
    $blockers | ForEach-Object { Write-Host ('  ' + $_) -ForegroundColor Red }
    Write-Host ''
    Write-Host 'Do NOT push. Remove the files from Git history/worktree first.' -ForegroundColor Red
    Write-Host 'See docs/UPLOAD-CHECKLIST.md.' -ForegroundColor Red
    exit 1
}

Write-Host ('OK: {0} tracked files look safe.' -f $tracked.Count) -ForegroundColor Green
Write-Host 'Reminder: push only from this repository, never from the original workspace.' -ForegroundColor Green
Write-Host 'Next: mvn -B verify, then create the GitHub release from the tag.' -ForegroundColor Green
exit 0
