# Real-card closed-loop test

> 目的：把“作者说验证过”变成“每次都能按同样步骤复现的日志”。
> 这是 C-04（AA）、C-05（SM/6982）、C-08（validate）真卡回归的唯一可靠方式。

## 1. 你能提供什么

我能读取你放进工作区的文件，但看不到你的屏幕/读卡器。所以请运行下面的脚本，
把生成的 `hw-logs/hw-test-*.log` 留在工作区（或直接贴给我）。

**只使用测试卡。** 不要把真实护照放进读卡器；`-Personalize` 会删除卡上数据。

## 2. 先决条件

- 测试卡 + 读卡器已连接；
- `passport-tool.json` 的 `cardKeys` 已填 GP 密钥（`init`/`gp` 需要）；
- 在项目根目录（有 `target/passport-tool-jar-with-dependencies.jar`）运行；
- 已构建：`mvn -B -DskipTests package`。

## 3. 只读冒烟（安全，不写卡）

```powershell
.\scripts\hw-smoke-test.ps1 -Yes
```

它会依次执行并记录：

1. `--version`
2. `read --all`（读 EF.COM/DG1/2/11/12/15/SOD）
3. `lds parse --sod`
4. `lds parse --efcom`
5. `aa do`（AA 挑战-响应）
6. 列出本次生成的 `read_*` 文件与 SHA-256

可选加 `-IncludeGp` 记录 `gp --info`（需要 GP 密钥）。

## 4. 完整个人化闭环（会写卡）

确认是**可擦除的测试卡**后：

```powershell
.\scripts\hw-smoke-test.ps1 -Yes -Personalize -Mrz "CSCA32732010<2901178<8108038<2"
```

流程：

1. 只读步骤（同上）
2. `applet install`（空卡首次；已安装则跳过，重复个人化不需要重装）
3. `init --mrz ... --all -y`（PUT DATA / BAC / 写 DG，不碰 Applet）
4. `read --all`（回读）
5. `aa install`
6. `aa do`
7. 汇总每个步骤的退出码

> `init` / `applet` 都需要 GP 密钥；如果 `cardKeys` 为空，会明确失败并记录，不会静默继续。
> 每条命令前后会自动给卡断电复位，所以连续执行不需要手动拔插卡。

> 想一次覆盖所有回归项（含 `--with-com`、`--force`、AA、以及第三方读卡器的 19 条断言），
> 直接用 [§9 一键回归脚本](#9-一键回归脚本2026-12-14-新增)；第 3、4 节仍然适合“只想冒烟跑一次”。

## 5. 日志里会有什么

`hw-logs/hw-test-<timestamp>.log`：

- 时间、OS、Java 版本、jar 路径；
- 每个步骤的完整 stdout/stderr 与退出码；
- `read_*` 文件列表与 SHA-256；
- 最终 `Failures: N`。

日志里可能包含测试 MRZ / BAC / 读出的 DG 数据，**只用于测试卡**；分享前可以脱敏。

## 6. 我需要你重点确认的

如果 `aa do` 失败，请把以下内容一起给我：

- `aa do` 的 Challenge / 结果行；
- 卡片/读卡器型号；
- `hw-test-*.log` 全文。

如果 `init` 失败：

- 失败在第几步（装 Applet / PUT DATA / BAC / 写 DG / AA）；
- SW 码（日志里有）；
- 是否使用本项目 CAP。

## 7. 这能补上什么

- C-04：真卡 `aa do` 是否通过（离线 verifier 已通过，差这一步）；
- C-05：写卡是否 6982，确认是否必须走 SM；
- C-08：为 `validate` 的 SOD 验签提供真实样本；
- `VALIDATION.md`：设备、软件版本、日期、结果矩阵；
- 后续每次 release 的回归基线。

## 8. 注意

- 不要用真实证件；不要提交 `hw-logs/`（已在 `.gitignore` 中忽略）。
- 日志中的 MRZ/BAC 即使是测试数据，也建议分享前替换。
- 如果任何一步不确定，先停下来，把日志发我，不要反复 `init`。

## 9. 一键回归脚本（2026-12-14 新增）

`scripts/hw-regression.ps1` 把第 3、4 节以及 `--with-com` / `--force` / AA 全部串起来，
并且**不只检查退出码**：每个 `read` 结果都与 `release/` 的源文件做 SHA-256 逐字节比对。

```powershell
# 只看计划，不碰卡
.\scripts\hw-regression.ps1 -Plan

# 真跑（会擦写卡、并删装一次 Applet）
.\scripts\hw-regression.ps1 -Yes
```

覆盖项：

| 步骤 | 断言 |
|---|---|
| `applet status` / `install` | 能明确回答装没装；没装则安装 |
| `init --all` → `read --all` | 7 个 DG 回读与源文件逐字节一致 |
| `aa install` → `aa do` | 输出 `Valid`，且不是 `Skipped` |
| `init --with-com` | EF.COM = 27 B 且 tag 列表含 `0x60` |
| 恢复标准 `init --all` | EF.COM = 26 B 且不含 `0x60` |
| `init --force` | 删装 Applet 后仍能写入，回读仍逐字节一致 |
| `--force` 后 `aa install` / `aa do` | 重装 Applet 会清掉 AA 私钥，必须重装后才 Valid |
| `scripts/probe.ps1` | 参考读卡器 19/19 PASS |

前置条件：

- `release/keys/aa_private.der` 必须存在（`aa install` 需要）。脚本发现缺失会自动执行
  `lds export --aa` / `lds export --sod` 补齐（导出的就是仓库里的公开测试密钥）。
- 参考读卡器需要先编译：
  `cd reference\ePassApi2TestTool.net7.0; dotnet build ePassApi2TestTool.csproj -c Release`。
  没编译时脚本会跳过 probe 并记一条 FAIL。

输出：`hw-logs\hw-regression-<timestamp>.log` 和同名 `.json`（含每步命令、退出码、耗时、
完整 stdout/stderr 与所有断言结果）。`hw-logs/` 已在 `.gitignore` 中忽略。