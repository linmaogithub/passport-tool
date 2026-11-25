# Install the repository-provided Git hooks.
# Run once after cloning: pwsh -File scripts/install-git-hooks.ps1

$ErrorActionPreference = 'Stop'

$root = (& git rev-parse --show-toplevel 2>$null)
if (-not $root) {
    Write-Host 'Not inside a git repository.' -ForegroundColor Red
    exit 1
}

Set-Location $root
& git config core.hooksPath .githooks

if ($LASTEXITCODE -ne 0) {
    Write-Host 'Failed to set core.hooksPath.' -ForegroundColor Red
    exit 1
}

Write-Host 'Installed: core.hooksPath = .githooks' -ForegroundColor Green
Write-Host 'Every git push will now run scripts/pre-push-check.ps1.' -ForegroundColor Green
