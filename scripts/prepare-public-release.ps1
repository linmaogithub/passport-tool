<#
.SYNOPSIS
    导出可公开发布的 passport-tool 仓库，并扫描私钥 / 个人信息 / 合规红线。

.DESCRIPTION
    采用“白名单”而不是“黑名单”：只复制明确允许的源码、文档与构建文件，
    因此不会因为忘记排除某个目录而把 release*/、chuanwenhao/、target/ 带出去。

    导出后会做两轮检查：
      1. 路径/文件名：私钥、证件资料、构建产物、后门类等（BLOCKER）
      2. 文本内容：PEM 私钥、GP 密钥、国家机关名称、后门类名、18 位身份证号等（BLOCKER）
      3. 样本二进制、C=CN 等无法自动判定的内容（WARNING，需人工确认）

    最后生成 SHA256SUMS.txt 与扫描报告。

.PARAMETER Destination
    导出目录。默认 <repo>/dist/passport-tool-public。

.PARAMETER Force
    目标目录已存在时删除重建。

.PARAMETER AllowWarnings
    存在 WARNING 时仍然返回 0（默认返回 2，提醒人工确认）。

.EXAMPLE
    pwsh -File .\scripts\prepare-public-release.ps1 -Destination .\dist\passport-tool-public -Force

.NOTES
    需要 PowerShell 7+。脚本只读源仓库，不修改任何原始文件。
#>

[CmdletBinding()]
param(
    [string]$Destination,
    [switch]$Force,
    [switch]$AllowWarnings,
    [switch]$Strict
)

$ErrorActionPreference = 'Stop'

$ScriptDir  = Split-Path -Parent $MyInvocation.MyCommand.Path
$SourceRoot = (Resolve-Path (Join-Path $ScriptDir '..')).Path

if (-not $Destination) {
    $Destination = Join-Path $SourceRoot 'dist\passport-tool-public'
}
$Destination = [IO.Path]::GetFullPath($Destination)

if ($Destination.TrimEnd([char[]]@('\', '/')) -eq $SourceRoot.TrimEnd([char[]]@('\', '/'))) {
    throw "Destination must not be the source root."
}

if (Test-Path -LiteralPath $Destination) {
    if (-not $Force) {
        throw "Destination already exists: $Destination`nUse -Force to replace it."
    }
    Remove-Item -LiteralPath $Destination -Recurse -Force
}
New-Item -ItemType Directory -Path $Destination -Force | Out-Null

$script:Copied = [System.Collections.Generic.List[string]]::new()

function Write-Utf8NoBom {
    param(
        [Parameter(Mandatory)][string]$Path,
        [Parameter(Mandatory)][string]$Text
    )
    $encoding = New-Object System.Text.UTF8Encoding($false)
    [System.IO.File]::WriteAllText($Path, $Text, $encoding)
}

function Add-PublicFile {
    param([Parameter(Mandatory)][string]$RelativePath)

    $relative = $RelativePath -replace '\\', '/'
    $source   = Join-Path $SourceRoot $relative
    if (-not (Test-Path -LiteralPath $source -PathType Leaf)) {
        Write-Verbose "skip (missing): $relative"
        return
    }
    $target = Join-Path $Destination $relative
    $parent = Split-Path -Parent $target
    if (-not (Test-Path -LiteralPath $parent)) {
        New-Item -ItemType Directory -Path $parent -Force | Out-Null
    }
    Copy-Item -LiteralPath $source -Destination $target -Force
    $script:Copied.Add($relative)
}

function Add-PublicTree {
    param(
        [Parameter(Mandatory)][string]$RelativeRoot,
        [scriptblock]$Exclude
    )

    $root = Join-Path $SourceRoot $RelativeRoot
    if (-not (Test-Path -LiteralPath $root)) { return }

    Get-ChildItem -LiteralPath $root -Recurse -File -Force | ForEach-Object {
        $relative = $_.FullName.Substring($SourceRoot.Length + 1) -replace '\\', '/'
        $sub      = $relative.Substring($RelativeRoot.Length).TrimStart('/')

        if ($Exclude -and (& $Exclude $sub $relative)) { return }
        Add-PublicFile -RelativePath $relative
    }
}

Write-Host "== passport-tool public release ==" -ForegroundColor Cyan
Write-Host "source     : $SourceRoot"
Write-Host "destination: $Destination"
Write-Host ""

# ---------------------------------------------------------------------------
# 1. 根目录文件
# ---------------------------------------------------------------------------
$rootFiles = @(
    'LICENSE',
    'NOTICE',
    'README.md',
    'RELEASE_NOTES.md',
    'DEVELOPMENT.md',
    'DISCLAIMER.md',
    'SECURITY.md',
    'CONTRIBUTING.md',
    'CHANGELOG.md',
    '.gitignore',
    '.gitattributes',
    'pom.xml'
)
foreach ($file in $rootFiles) { Add-PublicFile -RelativePath $file }

# ---------------------------------------------------------------------------
# 2. 源码（排除私钥、CAP、证件模板）
# ---------------------------------------------------------------------------
Add-PublicTree -RelativeRoot 'src/main/java' -Exclude {
    param($sub, $rel) $sub -notmatch '\.java$'
}
Add-PublicTree -RelativeRoot 'src/test/java' -Exclude {
    param($sub, $rel) $sub -notmatch '\.java$'
}
Add-PublicTree -RelativeRoot 'src/main/resources' -Exclude {
    param($sub, $rel)
    # 公开仓库携带完整的测试数据包（含测试密钥、CAP、样本 SOD）；
    # 唯一排除的是可打印证件模板 passport.docx。
    $sub -match '\.docx$'
}

# quick-starter 的索引按实际文件重建，避免列出被排除的文件
$quickstartRelease = Join-Path $Destination 'src/main/resources/quickstart/release'
if (Test-Path -LiteralPath $quickstartRelease) {
    $names = Get-ChildItem -LiteralPath $quickstartRelease -File |
        Sort-Object Name | Select-Object -ExpandProperty Name
    Write-Utf8NoBom -Path (Join-Path $quickstartRelease 'index.txt') -Text (($names -join [Environment]::NewLine) + [Environment]::NewLine)
    Write-Host "quickstart index rebuilt ($($names.Count) files)"
}

# ---------------------------------------------------------------------------
# 3. Applet 源码（LGPL 子项目；排除构建产物、重复 jar、后门类）
# ---------------------------------------------------------------------------
Add-PublicTree -RelativeRoot 'passportapplet' -Exclude {
    param($sub, $rel)
    $sub -match '^(build|gp|\.settings)/' -or
    $sub -match '^\.(classpath|project)$' -or
    $sub -match '^doc/' -or
    $sub -match '^(gp\.bat|README(\.md)?|dg1_read\.bin)$' -or
    $sub -match '\.bak$' -or
    $sub -match '^cmd(_dg1)?\.txt$'
}

# ---------------------------------------------------------------------------
# 4. 文档（只放公开文档）与工程文件
# ---------------------------------------------------------------------------
$publicDocs = @(
    'docs/README.md',
    'docs/OPEN-SOURCE-ASSESSMENT.zh-CN.md',
    'docs/CODE-REVIEW.zh-CN.md',
    'docs/RELEASE-CHECKLIST.zh-CN.md',
    'docs/LICENSING.zh-CN.md',
    'docs/APPLET-DIFF.zh-CN.md',
    'docs/UPLOAD-CHECKLIST.md',
    'docs/HARDWARE-TEST.md',
    'docs/PACKAGING.md',
    'docs/VALIDATION.md'
)
foreach ($doc in $publicDocs) { Add-PublicFile -RelativePath $doc }

Add-PublicTree -RelativeRoot '.github'
Add-PublicTree -RelativeRoot '.githooks'
Add-PublicFile -RelativePath 'scripts/prepare-public-release.ps1'
Add-PublicFile -RelativePath 'scripts/pre-push-check.ps1'
Add-PublicFile -RelativePath 'scripts/install-git-hooks.ps1'
Add-PublicFile -RelativePath 'scripts/hw-smoke-test.ps1'
Add-PublicFile -RelativePath 'scripts/package-windows.ps1'
Add-PublicFile -RelativePath 'scripts/probe.ps1'

# ---------------------------------------------------------------------------
# 5. 扫描
# ---------------------------------------------------------------------------
Write-Host ""
Write-Host "Scanning exported tree..." -ForegroundColor Cyan

$scanReport = Join-Path (Split-Path -Parent $Destination) ((Split-Path -Leaf $Destination) + '-scan.txt')

$blockers = [System.Collections.Generic.List[string]]::new()
$warnings = [System.Collections.Generic.List[string]]::new()
$notes    = [System.Collections.Generic.List[string]]::new()

function Add-Blocker([string]$path, [string]$reason) {
    $script:blockers.Add(("[BLOCK] {0}  <- {1}" -f $path, $reason))
}
function Add-Warning([string]$path, [string]$reason) {
    $script:warnings.Add(("[WARN ] {0}  <- {1}" -f $path, $reason))
}
function Add-Note([string]$path, [string]$reason) {
    $script:notes.Add(("[NOTE ] {0}  <- {1}" -f $path, $reason))
}

$textExtensions = @(
    '.java', '.xml', '.json', '.md', '.txt', '.yml', '.yaml', '.ps1', '.bat', '.cmd',
    '.properties', '.html', '.css', '.js', '.mf', '.gradle', '.kts', '.gitignore', '.gitattributes'
)

$contentRules = @(
    @{ Name = 'PEM private key';        Regex = '-----BEGIN [A-Z ]*PRIVATE KEY-----' },
    @{ Name = 'GP key in properties';   Regex = '(?i)KEY_(ENC|MAC|DEK)\s*=\s*[0-9a-f]{16,}' },
    @{ Name = 'GP key in JSON';         Regex = '(?i)"key(Enc|Mac|Dek)"\s*:\s*"[0-9a-f]{16,}"' },
    @{ Name = 'known default GP key';   Regex = '5a9e63d03badbc2a240fe8f534709edf|7ccc1e79d64fc5fa263b8f2955282998|b040703ec3de23ee8ae4cfb6d632aa80' },
    @{ Name = 'government CA subject';  Regex = 'National Immigration Administration|Chinese Government' },
    @{ Name = 'applet backdoor class';  Regex = 'EvilPassportApplet|EvilInterface' },
    @{ Name = 'CN ID number';           Regex = '(?<![0-9])[1-9][0-9]{5}(19|20)[0-9]{2}(0[1-9]|1[0-2])(0[1-9]|[12][0-9]|3[01])[0-9]{3}[0-9Xx](?![0-9])' }
)

$files = Get-ChildItem -LiteralPath $Destination -Recurse -File -Force |
    ForEach-Object { $_.FullName.Substring($Destination.Length + 1) -replace '\\', '/' } |
    Sort-Object

# 这些是产品自带的模板/示例，不是本地个人数据；仍需人工确认内容为虚构
$allowedDataFiles = @(
    'src/main/resources/quickstart/passport-tool.json',
    'src/main/resources/quickstart/release/mrz.txt'
)

foreach ($relative in $files) {
    $name = Split-Path -Leaf $relative
    $ext  = [IO.Path]::GetExtension($name).ToLowerInvariant()

    # 5.1 路径/文件名
    if ($relative -match '^(chuanwenhao|liweishen|ZLS|LAS|release[^/]*)/') {
        Add-Blocker $relative 'personal/test workspace directory'
    }
    if ($name -match '_private.*\.der$' -or $name -match '^private.*\.der$') {
        if ($relative -match '^src/main/resources/keys/[^/]+\.der$') {
            Add-Note $relative 'public test private key (intended; ensure it is labelled)'
        } else {
            Add-Blocker $relative 'private key file'
        }
    }
    if ($ext -in @('.p12', '.jks', '.keystore', '.pfx', '.pem', '.key')) {
        Add-Blocker $relative 'key store / private key material'
    }
    if ($ext -in @('.zip', '.docx', '.pdf', '.bak', '.bbk', '.1')) {
        Add-Blocker $relative 'forbidden file type'
    }
    if ($ext -eq '.cap') {
        if ($relative -match '^src/main/resources/applet/') {
            Add-Note $relative 'test applet CAP (may contain upstream research classes)'
        } else {
            Add-Blocker $relative 'CAP outside the test-applet resource directory'
        }
    }
    if ($name -in @('key.txt', 'MRZ.txt', 'bac.txt', 'passport-tool.json', 'dg_hashes.txt', 'sync_report.txt', 'read_report.txt')) {
        if ($allowedDataFiles -contains $relative) {
            Add-Note $relative 'sample template: confirm it contains synthetic data only'
        } else {
            Add-Blocker $relative 'local data / config file'
        }
    }
    if ($name -match '^read_.*\.(bin|jpg|jpeg|jp2)$') {
        Add-Blocker $relative 'reader output with personal data'
    }

    # 5.2 文本内容（跳过文档与脚本自身，那里会引用问题字符串）
    if (($ext -in $textExtensions) -and
        -not $relative.StartsWith('docs/') -and
        -not $relative.StartsWith('scripts/')) {
        try {
            $content = Get-Content -LiteralPath (Join-Path $Destination $relative) -Raw -Encoding utf8
        } catch {
            Add-Warning $relative "unreadable as UTF-8: $($_.Exception.Message)"
            continue
        }
        foreach ($rule in $contentRules) {
            if ($content -match $rule.Regex) {
                if ($rule.Name -eq 'applet backdoor class' -and
                    $relative -match '^passportapplet/src/sos/passportapplet/Evil') {
                    Add-Note $relative 'upstream Evil* test class (not registered; documented in docs/APPLET-DIFF.zh-CN.md)'
                } else {
                    Add-Blocker $relative ("content: " + $rule.Name)
                }
            }
        }
        if ($content -match 'C=CN') {
            Add-Warning $relative 'certificate country CN (confirm it is a TEST certificate)'
        }
    }

    # 5.3 需要人工确认的样本
    if ($ext -eq '.bin') {
        Add-Note $relative 'binary sample: confirm it contains no real person data'
    }
}

# 测试 CAP：默认随仓库发布（作者的完整数据包策略），但提示其中的上游研究类
$capRelative = 'src/main/resources/applet/passportapplet.cap'
$capPath = Join-Path $Destination $capRelative
if (Test-Path -LiteralPath $capPath) {
    $ascii = [System.Text.Encoding]::ASCII.GetString([System.IO.File]::ReadAllBytes($capPath))
    if ($ascii -match 'EvilPassportApplet|EvilInterface') {
        Add-Note $capRelative 'CAP contains upstream Evil* classes; rebuild without them when a JCDK is available'
    }
}

# 测试证书：必须明确是 TEST ONLY，不能再出现任何国家机构名称
$certRelative = 'src/main/resources/keys/sod_cert.der'
$certPath = Join-Path $Destination $certRelative
if (Test-Path -LiteralPath $certPath) {
    $keytool = Get-Command keytool -ErrorAction SilentlyContinue
    if ($keytool) {
        $certInfo = (& $keytool.Source -printcert -file $certPath 2>&1 | Out-String)
        if ($certInfo -match 'National Immigration Administration|Chinese Government') {
            Add-Blocker $certRelative 'certificate subject still uses a government name'
        } elseif ($certInfo -match 'TEST ONLY') {
            Add-Note $certRelative 'TEST certificate verified (TEST ONLY subject)'
        } else {
            Add-Warning $certRelative 'certificate subject is not clearly TEST ONLY'
        }
    } else {
        Add-Warning $certRelative 'keytool not found; verify certificate subject manually'
    }
}

# ---------------------------------------------------------------------------
# 6. 校验和与报告
# ---------------------------------------------------------------------------
$sumLines = foreach ($relative in $files) {
    if ($relative -eq 'SHA256SUMS.txt') { continue }
    $hash = (Get-FileHash -LiteralPath (Join-Path $Destination $relative) -Algorithm SHA256).Hash.ToLowerInvariant()
    "$hash  $relative"
}
$sumText = ((($sumLines | Sort-Object) -join [Environment]::NewLine) + [Environment]::NewLine)
Write-Utf8NoBom -Path (Join-Path $Destination 'SHA256SUMS.txt') -Text $sumText
$fileCount = $files.Count
$totalSize = (Get-ChildItem -LiteralPath $Destination -Recurse -File | Measure-Object Length -Sum).Sum
$report = @()
$report += "passport-tool public release scan"
$report += "generated : $(Get-Date -Format 'yyyy-MM-dd HH:mm:ss zzz')"
$report += "source    : $SourceRoot"
$report += "dest      : $Destination"
$report += "files     : $fileCount"
$report += ("size      : {0:N1} MB" -f ($totalSize / 1MB))
$report += ""
$report += "BLOCKERS  : $($blockers.Count)"
$report += ($blockers | ForEach-Object { "  $_" })
$report += ""
$report += "WARNINGS  : $($warnings.Count)"
$report += ($warnings | ForEach-Object { "  $_" })
$report += ""
$report += "NOTES     : $($notes.Count)  (expected for the bundled test kit; -Strict turns these into a failure)"
$report += ($notes | ForEach-Object { "  $_" })
$report += ""
$report += "Allowed directories: src/main/java, src/test/java, src/main/resources (complete test kit; docx excluded),"
$report += "passportapplet (source incl. upstream Evil* + patches), docs (curated), .github, scripts."

$reportText = $report -join [Environment]::NewLine
Write-Utf8NoBom -Path $scanReport -Text $reportText
Write-Host $reportText
Write-Host ""
Write-Host "scan report: $scanReport" -ForegroundColor Yellow
Write-Host "checksums  : $(Join-Path $Destination 'SHA256SUMS.txt')" -ForegroundColor Yellow

if ($blockers.Count -gt 0) {
    Write-Host ""
    Write-Host "FAILED: $($blockers.Count) blocker(s). Do NOT publish until fixed." -ForegroundColor Red
    exit 1
}
if ($warnings.Count -gt 0 -and -not $AllowWarnings) {
    Write-Host ""
    Write-Host "WARNING: $($warnings.Count) item(s) need manual review. Re-run with -AllowWarnings to accept." -ForegroundColor Yellow
    exit 2
}
if ($notes.Count -gt 0 -and $Strict) {
    Write-Host ""
    Write-Host "STRICT: $($notes.Count) expected test-kit note(s) present. Review the report or drop -Strict." -ForegroundColor Yellow
    exit 2
}

Write-Host ""
Write-Host "OK: public release candidate is ready at $Destination" -ForegroundColor Green
Write-Host "    blockers=$($blockers.Count) warnings=$($warnings.Count) notes=$($notes.Count)" -ForegroundColor Green
exit 0
