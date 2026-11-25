#requires -Version 5.1
<#
    Build a self-contained Windows app-image (bundled JRE) with jpackage.

    Requirements:
      - JDK 17+ with jlink/jpackage on PATH
      - target/passport-tool-jar-with-dependencies.jar (mvn -DskipTests package)

    Output:
      dist/passport-tool-<version>-windows-x64.zip
      (a folder containing passport-tool.exe + runtime/; no Java installation needed)

    Note: app-image does NOT require WiX. For a .msi/.exe installer, see docs/PACKAGING.md.
#>

[CmdletBinding()]
param(
    [string]$Version = '0.1.0',
    [string]$Name = 'passport-tool'
)

$ErrorActionPreference = 'Stop'

$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

$jar = Join-Path $root 'target\passport-tool-jar-with-dependencies.jar'
if (-not (Test-Path -LiteralPath $jar)) {
    Write-Host 'Missing target\passport-tool-jar-with-dependencies.jar' -ForegroundColor Red
    Write-Host 'Run: mvn -B -DskipTests package' -ForegroundColor Yellow
    exit 1
}

foreach ($tool in @('jlink', 'jpackage')) {
    if (-not (Get-Command $tool -ErrorAction SilentlyContinue)) {
        Write-Host ("{0} not found. Use a full JDK 17+ (not a JRE)." -f $tool) -ForegroundColor Red
        exit 1
    }
}

$work = Join-Path $root 'packaging-out'
if (Test-Path -LiteralPath $work) { Remove-Item -LiteralPath $work -Recurse -Force }
New-Item -ItemType Directory -Path $work -Force | Out-Null

$inputDir = Join-Path $work 'input'
New-Item -ItemType Directory -Path $inputDir -Force | Out-Null
Copy-Item -LiteralPath $jar -Destination $inputDir -Force

$runtime = Join-Path $work 'runtime'
$modules = @(
    'java.base',
    'java.desktop',
    'java.logging',
    'java.management',
    'java.naming',
    'java.smartcardio',
    'java.xml',
    'jdk.charsets',
    'jdk.crypto.ec',
    'jdk.crypto.cryptoki',
    'jdk.unsupported'
) -join ','

Write-Host '== jlink ==' -ForegroundColor Cyan
& jlink --add-modules $modules --output $runtime --strip-debug --no-header-files --no-man-pages --compress=2
if ($LASTEXITCODE -ne 0) {
    Write-Host 'jlink failed.' -ForegroundColor Red
    exit 1
}

$appDest = Join-Path $work 'app'
New-Item -ItemType Directory -Path $appDest -Force | Out-Null

Write-Host '== jpackage ==' -ForegroundColor Cyan
& jpackage `
    --type app-image `
    --name $Name `
    --app-version $Version `
    --input $inputDir `
    --main-jar 'passport-tool-jar-with-dependencies.jar' `
    --main-class 'com.passport.PassportTool' `
    --runtime-image $runtime `
    --dest $appDest `
    --vendor 'Lin Mao' `
    --description 'ePassport Test Card Reader/Writer Tool (FOR TESTING ONLY)' `
    --win-console `
    --java-options '-Dfile.encoding=UTF-8'
if ($LASTEXITCODE -ne 0) {
    Write-Host 'jpackage failed.' -ForegroundColor Red
    exit 1
}

$appDir = Join-Path $appDest $Name
if (-not (Test-Path -LiteralPath (Join-Path $appDir ($Name + '.exe')))) {
    Write-Host 'jpackage did not produce the expected .exe' -ForegroundColor Red
    exit 1
}

$distDir = Join-Path $root 'dist'
New-Item -ItemType Directory -Path $distDir -Force | Out-Null
$zip = Join-Path $distDir ("{0}-{1}-windows-x64.zip" -f $Name, $Version)
if (Test-Path -LiteralPath $zip) { Remove-Item -LiteralPath $zip -Force }

Write-Host '== zip ==' -ForegroundColor Cyan
Compress-Archive -LiteralPath $appDir -DestinationPath $zip -CompressionLevel Optimal

$hash = (Get-FileHash -LiteralPath $zip -Algorithm SHA256).Hash.ToLower()
$sumFile = Join-Path $distDir 'SHA256SUMS-windows.txt'
"$hash  $(Split-Path -Leaf $zip)" | Set-Content -LiteralPath $sumFile -Encoding utf8

Write-Host ''
Write-Host ('OK: {0}' -f $zip) -ForegroundColor Green
Write-Host ('SHA-256: {0}' -f $hash) -ForegroundColor Green
Write-Host 'Test on a clean Windows machine (no Java): unzip, run passport-tool.exe --version'
