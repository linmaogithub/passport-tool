# 上传前检查清单

> **每次 `git push` 前都要走一遍。** 旧工作区里 `release*/`、`chuanwenhao/` 等目录
> 是真实证件测试数据，绝不能推。
>
> 更省事的做法：在正式仓库里执行一次
> `pwsh -File scripts/install-git-hooks.ps1`，之后每次 push 会自动跑检查。

## 0. 先确认你在哪个目录

```bash
pwd
# 必须是 .../passport-tool-public（正式仓库）
# 不能是 .../passportutilsTest（旧工作区）
```

**永远不要从旧工作区 `git init` / `git add .`。**

## 1. 工作区状态

```bash
git status --short
git ls-files | wc -l
```

确认没有 `release*/`、`chuanwenhao*`、`liweishen`、`ZLS`、`LAS`、`docs/print`、`*.docx`、`*.pdf`、`*.zip`、`target/`。

## 2. 自动检查

```powershell
.\scripts\pre-push-check.ps1
```

必须输出 `OK` 且退出码为 0。它会检查：

- 根目录工作区目录
- 证件类文件（docx/pdf/zip）
- 私钥（只允许 `src/main/resources/keys/` 下的公开测试密钥）
- CAP（只允许 `src/main/resources/applet/`）
- 根目录 `passport-tool.json`
- `target/`

## 3. 构建与测试

```bash
mvn -B verify
```

要求：测试数 > 0，0 失败。当前为 10 个 JUnit 用例。

## 4. 版本与 tag

```bash
grep '<version>' pom.xml
git tag --list
```

确认版本号与 tag 一致（当前 `0.1.0-alpha` / `v0.1.0-alpha`）。

## 5. 远程地址

```bash
git remote -v
```

确认指向你的仓库，而不是旧工作区或别人的 fork。

## 6. 推送

```bash
git push -u origin main --tags
```

推送后：

1. 在 GitHub 用 tag 创建 Release；
2. 上传发布资产目录里的文件：两个 jar、`passport-tool-0.1.0-windows-x64.zip` 和 `SHA256SUMS.txt`
   （本交接包里这个目录是 `release-assets/`）；
3. 粘贴 `RELEASE_NOTES.md` 作为 Release 描述；
4. 等 CI 在 Ubuntu/Windows 上跑一遍。

## 7. 如果任何一步不确定

**停下来。** 尤其是：

- 看到 `release*/`、`chuanwenhao/`、`*.docx` 被 `git status` 列出；
- `pre-push-check.ps1` 报 BLOCK；
- 远程地址不确定；
- 你不确定某个文件是不是真实证件数据。

停下来问，比推上去再清理便宜得多。
