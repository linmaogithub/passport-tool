# 验证记录 / Validation Record

> 本文件记录“在什么环境、用什么读卡器、验证了哪些能力”。
> 目的不是自证，而是让其他人能按同样条件复现。
>
> 记录分两类：
> - **作者验证**：维护者在自己的硬件上执行并记录；
> - **独立复现**：其他人在自己的环境中复现并留下记录（欢迎 PR 补充）。

## 0. 环境与身份

| 字段 | 值 |
|---|---|
| 完整验证日期 | 2026-08（具体日期待补） |
| 环境复核日期 | 2026-11-25（`gp -l` / `gp --info`） |
| Windows | Windows 10 22H2（10.0.19045.6466） |
| 物理读卡器 | **DESKO GmbH SmartCard Reader 0**（GP 日志确认） |
| GP 命令中的 reader 参数 | `ACS ACR122 0` 未匹配任何读卡器，GP 自动回退到 `DESKO GmbH SmartCard Reader 0` |
| 读卡器软件 | **ePassApi_SDK**（版本待补） |
| 测试卡 | **J3R180**（淘宝购入；卡商名称待补） |
| GP / JavaCard | GP 2.3，SCP02 i=55；JavaCard v3（`Tag 66`） |
| JavaCard 版本 | JavaCard v3（GP 识别；具体 3.0.x 未区分） |
| JDK | Temurin 17.0.19 |
| GP 工具 | GlobalPlatformPro 26.04.20.1 |
| Applet | JMRTD `passportapplet-0.0.2`；发布用 CAP SHA-256 `7e9ad44c…`（2026-12-14 版）→ `22b01cf0…`（2026-12-15 性能修复版） |
| 包 AID | `A0000002471001` |
| Applet AID | `A000000247100101`（SELECTABLE，version 1.0） |
| 个人化命令 | `init --mrz ... --all -y --force`；`aa install` 单独执行（**2026-11-26 起** `--force` 不再需要，`init` 只写数据，见 §6） |
| 验证范围 | 同一张 J3R180（待 `read --all` / AA 证据确认） |
| 独立性 | **作者自测（Lin Mao，仅一人），非第三方审计** |
| ATR | `3B 85 80 01 80 73 C8 21 10 0E`（PC/SC Diag Tool 读取；Reader Status 显示 `Unpowered`） |

> 关于读卡器：`gp --info -v` 明确输出
> `[INFO] Readers - 'ACS ACR122 0' did not match any reader, using DESKO GmbH SmartCard Reader 0`。
> 因此 `log.txt` 里的 ACS 参数是遗留配置，实际读卡器是 DESKO；这不是两台读卡器。

---

## 1. 作者验证记录

### 结果

| 能力 | 结果 | 证据 |
|---|---|---|
| EF.COM 读取 | ✅ 作者记录 | 截图/日志待补 |
| DG1 读取 | ✅ 作者记录 | 截图/日志待补 |
| DG2 读取 | ✅ 作者记录 | 人像可显示；截图待补 |
| DG11 读取 | ✅ 作者记录 | 截图/日志待补 |
| DG12 读取 | ✅ 作者记录 | 截图/日志待补 |
| DG15 读取 | ✅ 作者记录 | 截图/日志待补 |
| SOD 读取 | ✅ 作者记录 | 截图/日志待补 |
| AA（INTERNAL AUTHENTICATE） | ✅ 2026-11-25 / 2026-12-14 实卡通过 | 2026-08 未取证；11-25 用 `aa do` 补上（§5），12-14 在新构建上复跑（§7） |
| Passive Authentication（PA） | ⚠️ 预期失败 | 自签名证书，不属于本项目目标 |

> 说明：以上“✅ 作者记录”来自维护者在真实卡片上的验证；`read --all` 与 AA 的
> 原始输出/截图待补（见第 3 节）。这不影响“作者验证”的定性，只是证据等级；
> 不要把这份记录写成“第三方审计”。

---

## 2. 独立复现记录

目前还没有第三方提交的复现记录。欢迎按下面模板补充。

### 模板

```markdown
#### 复现者 / 日期

| 项目 | 值 |
|---|---|
| 复现者 | （姓名或 ID） |
| 日期 | |
| 操作系统 | |
| JDK | |
| 读卡器 | |
| 读卡器软件/版本 | |
| 测试卡型号 | |
| Applet 版本/commit | |
| 使用的命令 | |

| 能力 | 结果 | 备注 |
|---|---|---|
| EF.COM | ☐ 通过 ☐ 失败 | |
| DG1 | ☐ 通过 ☐ 失败 | |
| DG2 | ☐ 通过 ☐ 失败 | |
| DG11 | ☐ 通过 ☐ 失败 | |
| DG12 | ☐ 通过 ☐ 失败 | |
| DG15 | ☐ 通过 ☐ 失败 | |
| SOD | ☐ 通过 ☐ 失败 | |
| AA | ☐ 通过 ☐ 失败 | |
| PA | ☐ 预期失败 | 自签名 |
```

---

## 3. 待补证据

- [ ] 2026-08 完整验证的具体日期
- [ ] `ePassApi_SDK` 的版本号
- [ ] J3R180 的卡商名称 / 能否从 GP 读到 JavaCard 具体版本（当前只能识别到 “JavaCard v3”）
- [x] `init` 的完整参数：0.1.0-alpha 起 `init` 不再装 Applet、也不需要 `--force`，
      常用形式为 `init --mrz "<MRZ>" --all -y`（`--force` 仅保留为“删旧装新再写”的遗留用法）
- [ ] `read --all` 的输出或截图（EF.COM/DG1/2/11/12/15/SOD）
- [x] AA 的输出或截图：2026-12-14 的 `aa do` 输出与参考读卡器判定已归档（见 §7）
- [ ] 验证过程中是否出现其它警告/失败（PA 预期失败不算）

---

## 4. 注意

- 本项目的 SOD 为自签名，PA 预期不通过，不应作为失败项。
- 请勿在本文件中粘贴真实证件号、姓名、人像、卡片序列号或密钥。
- 读卡器日志请先脱敏（删除 MRZ、BAC、证件号、人像路径）。
- 如果某能力只在“自家 Applet + 特定读卡器”上通过，请注明；这有助于区分“工具问题”和“卡片/读卡器兼容性问题”。

---

## 5. 自动化回归（2026-11 起）

### 5.1 为什么要单独记一节

第 1 节是“人看过、能用”的定性记录。2026-11 的重构（删除旧 CLI 入口、合并读卡器工具类、
DG1 支持 88/90 两种格式）改变了写卡路径，需要一种**可重复、能给出通过/失败**的方式，
而不是再靠肉眼比对截图。

### 5.2 方法：三层证据

| 层 | 手段 | 证明什么 | 命令 |
|---|---|---|---|
| 1 | 单元测试 | 生成器（DG1/EF.COM/SOD/AA）本身正确 | `mvn verify` |
| 2 | 参考读卡器无头跑 | 本工具写出的卡能被**第三方实现**读出 | 见 5.3 |
| 3 | 断言脚本 | 读出的内容与期望逐一吻合 | `scripts/probe.ps1` |

判据的设计原则：**参考读卡器是唯一的裁判**。`probe.ps1` 不重新实现任何密码学校验，
只把读卡器自己给出的结论与项目声明对比。

### 5.3 命令

```powershell
# 2. 用参考读卡器读一遍（无头模式，输出 result.json + trace.log）
cd ePassApi2TestTool.net7.0
.\bin\Release\net7.0-windows\ePassApi2TestTool.exe --headless `
    --secret "<MRZ>" --out out\run-01 --timeout 120

# 3. 断言
.\scripts\probe.ps1 -Secret "<MRZ>"
# 或者离线回放已有的运行（不碰卡）
.\scripts\probe.ps1 -Replay out\test-01
```

### 5.4 断言清单

| 断言 | 说明 |
|---|---|
| 读卡器、流程 | 必须为 OK |
| 每个文件的字节数 | 等于样例文件的长度（COM/SOD/DG1/2/11/12/15） |
| `ChipDataAuthenticity_PA_HashCompare_DGxx` | 全部 Valid |
| `ChipAccess_BAC` / `ChipAuthenticity_AA` | Valid |
| `CrossCheckDatagroups_COM_SOD` | **Valid**（这一条曾长期为 Suspicious） |
| 数据类 Suspicious | **必须为零** |
| EF.COM tag 集合 | = {卡上实际存在的 DG} ∪ {0x77}，允许额外一个 `0x60` |

“数据类”指 `CrossCheckDatagroups*`、`CrossCheckMRZ*`、`ChipDataAuthenticity_PA_(HashCompare|Content|Presence)*`、
`ChipAccess*`。与 PA 信任链/证书相关的结果通过 `-AllowSuspicious <regex>` 显式放行，
**当前白名单为空**——三张实测卡片上都未出现证书类 Suspicious。

### 5.5 结果

| 被测卡片 | 构建 | 结果 | 说明 |
|---|---|---|---|
| 旧测试卡（改版前写入） | 2026-11-25 之前 | **FAIL（4/19）** | `size SOD`、`CrossCheckDatagroups_COM_SOD`、数据类 Suspicious、`ef.com tag set`（缺 `0x75`）四处失败，根因相同：EF.COM 的 tag 列表缺 DG2、SOD 由旧证书签发 |
| 新测试卡（改版后写入） | 0.1.0-alpha | **PASS（19/19）** | 2026-11-25 用同一张 J3R180 重新 `init --all --force` + `aa install` 后执行 `probe.ps1`：`CrossCheckDatagroups_COM_SOD` 由 Suspicious 变为 **Valid**，EF.COM tag list = `61 75 6B 6C 6F 77`（6 个，无 `0x60`），全部校验 Valid、无任何 Suspicious |

> 旧卡的 4 条失败是**预期的基线**：它证明断言有分辨力，而不是“永远通过”。
> 两行都来自同一条命令、同一个读卡器、同一张卡，唯一变量是“写入时用的构建”，
> 所以 “Suspicious → Valid” 可以直接归因到 EF.COM 的 tag 列表修复。

同一张卡还用 `--with-com` 写了一次（EF.COM = 27 B，tag list `60 61 75 6B 6C 6F 77`），
`CrossCheckDatagroups_COM_SOD` 仍为 **Valid**、0 条非 Valid。这说明 `0x60` 本身无害——
只要它没有挤掉卡上真实存在的 DG。随后已用不带该开关的 `init --all` 恢复成 26 B 的标准状态。

### 5.6 与真实证件的交叉验证

作为旁证，同一套无头流程也跑过两张真实证件（不作为本项目验收依据，只是确认工具链能读真卡）。
真实证件的数据不与本项目样例一致（EF.COM tag 数、DG1 长度、DG11/DG12 有无均不同），
这正是 `probe.ps1` 按“卡上实际存在的 DG”而不是按固定模板断言的原因。
真实证件读取产生的日志含个人信息，**未纳入仓库**，仅在本机保留。

## 6. 2026-11-26 复验：重复个人化与读写一致性

### 6.1 环境

| 字段 | 值 |
|---|---|
| 日期 | 2026-11-26 |
| 系统 | Windows（DESKTOP-J71V2L4），Temurin 17.0.19 |
| 读卡器 | **DESKO GmbH SmartCard Reader 0**（PC/SC 名） |
| 测试卡 | J3R180（空卡起始：ISD + 默认包，无 `A0000002471001`） |
| GP 密钥 | JMRTD 样例测试密钥（`key.txt`，公开测试值） |
| 构建 | 0.1.0-alpha + 本次 `applet` 拆分与复位修复 |

### 6.2 现象与根因

**现象**：每次个人化前都要 `applet delete` + `applet install`，否则后续命令 BAC 失败
（表现为“这张卡不重装 applet 就没法再 init”）。

**根因**（applet 本身其实可以反复 PUT DATA，问题在客户端）：

1. applet 的 BAC 认证态只存在 RAM（`volatileState` 的 `MUTUALLY_AUTHENTICATED` 位），
   卡片不断电就会一直保留；
2. 客户端 `disconnect()` 里先 `passportService.close()`，再用
   `channel.getCard().disconnect(true)` 复位——此时那张 `Card` 已失效，
   异常被 `catch` 吞掉，**卡片实际没有断电**；
3. 下一条命令的 GET CHALLENGE 命中
   `if (!hasMutualAuthenticationKeys() || hasMutuallyAuthenticated()) throw 0x6982`，
   于是被误判为“卡/applet 需要重装”。

### 6.3 修复

- `CardReset`：连接一次后以 `reset=true` 断开，等价于拔插卡；
- `connectAndBAC()` 开始前、`disconnect()` 之后各执行一次，命令之间不再残留认证态；
- `init` 只写数据，不再自动安装/删除 applet；安装与删除改为
  `applet install` / `applet delete` / `applet status`；
  `init --force` 保留为“删旧装新再写”的遗留便捷用法；
- `init` 的 PUT DATA 失败改为**致命错误**（以前只打印 Warning 继续，导致后面 BAC 报 6982 难以定位）。

### 6.4 结果（同一张卡，连续操作，无手动拔插）

| 步骤 | 结果 |
|---|---|
| `applet install`（空卡首次） | ✅ 安装成功 |
| `init --all`（第 1 次） | ✅ PUT DATA + BAC + 写 7 个 DG |
| `read --all`（紧接第 1 次 init，未手动复位） | ❌ GET CHALLENGE 0x6982（修复前） |
| `init --all`（第 2 次，不重装 applet，先手动断电复位） | ✅ 成功——证明 applet 本身支持重复 PUT DATA |
| `init --all`（第 3 次，修复后，工具自动复位） | ✅ 成功（无需手动复位） |
| `read --all`（紧接第 3 次 init，未手动复位） | ✅ 7 个 DG 全部读回（修复后） |
| `applet delete` → `applet status` | ✅ 删除成功，status 报 `NO`（退出码 1） |
| `applet install` → `init --all` | ✅ 删除后可重新安装并个人化 |
| 自包含 exe（bundled JRE）`read --dg1` | ✅ 95 字节读回 |

回读数据与写入源文件逐字节一致（SHA-256 前 16 位）：

| 文件 | 写入 | 回读 |
|---|---|---|
| DG1 (95 B) | `95ca9ce41c6230b5` | `95ca9ce41c6230b5` |
| DG2 (3966 B) | `db814621dac96fd8` | `db814621dac96fd8` |
| DG11 (44 B) | `0fd8b839ab1ca06c` | `0fd8b839ab1ca06c` |
| DG12 (9 B) | `ae4bba015b391df8` | `ae4bba015b391df8` |
| DG15 (165 B) | `4c6f04a0dce97fb7` | `4c6f04a0dce97fb7` |
| SOD (1666 B) | `2cea706c7f8e5707` | `2cea706c7f8e5707` |
| EF.COM (26 B) | `07c9008fe502871b` | `07c9008fe502871b` |

### 6.5 已知边界

- 重复 `init` 复用已存在的文件，**文件大小在首次创建时固定**（DG1 128 B、EF.COM 64 B，
  其余 DG 取 `max(数据长度, 建议大小)`）。换成更大的 DG2/更大的人像时 `UPDATE BINARY`
  会因空间不足失败，此时才需要 `applet delete` + `applet install` 重新分配文件。
- 本次未覆盖：DG3/DG4（未实现）、PACE/EAC、SM 通道写卡（C-05 仍为已知限制）。

## 7. 2026-12-14 复跑：11-26 连接层改动之后

### 7.1 为什么要复跑

2026-11-26 的修复动了连接层（`CardReset` + `applet` 拆分），但当时只跑了
`install` / `init` / `read` / `delete` / `status` 和打包 exe。以下四条**没跑过**：

- `aa install` / `aa do`
- `scripts/probe.ps1`（19 条断言）
- `init --with-com`
- `init --force`

### 7.2 环境

| 字段 | 值 |
|---|---|
| 日期 | 2026-12-14 |
| 系统 | Windows 10 22H2（10.0.19045） |
| JDK | Temurin 17.0.19 |
| 读卡器 | DESKO GmbH SmartCard Reader 0 |
| 测试卡 | J3R180（沿用 11-26 那张，卡上已有本项目 Applet） |
| 构建 | 0.1.0-alpha 现源码重建（两个 jar + Windows 包） |
| 驱动脚本 | `scripts/hw-regression.ps1`（本次新增） |

### 7.3 方法

一条命令跑完，并且**不只看退出码**：每个 `read` 结果都与 `release/` 里的源文件做
SHA-256 逐字节比对，`--with-com` 与标准状态各断言一次 EF.COM 的字节数和 tag 列表。

```powershell
.\scripts\hw-regression.ps1 -Yes
```

### 7.4 结果：35/35 检查通过，probe 19/19

| 阶段 | 结果 |
|---|---|
| `init --all` → `read --all` | ✅ 7 个 DG 回读与源文件逐字节一致（95/3966/44/9/165/1666/26 B） |
| `aa install` → `aa do` | ✅ `Signature: Valid` |
| `init --with-com` | ✅ EF.COM = 27 B，tag 列表含 `0x60` |
| 恢复标准 `init --all` | ✅ EF.COM = 26 B，tag 列表不含 `0x60` |
| `init --force`（删装 Applet 再写） | ✅ 成功；随后 7 个 DG 仍逐字节一致 |
| `--force` 后 `aa install` + `aa do` | ✅ Valid（重装 Applet 会清掉 AA 私钥，必须重装） |
| `scripts/probe.ps1`（第三方读卡器） | ✅ **19/19 PASS**，`ChipAuthenticity_AA` = Valid，无任何 Suspicious |

这一轮把 11-26 遗留的“未复跑”项全部清掉了。

### 7.5 顺带发现并修掉的两个问题

1. **`test-workdir/release/keys/` 是空目录**：包里建了目录却没放密钥，导致 `aa install`
   直接报 `AA private key not found`。已用 `lds export --aa` / `--sod` 导出（与仓库里的
   公开测试密钥字节一致），并在 `hw-regression.ps1` 里加了“缺密钥就自动导出”。
2. **`scripts/hw-smoke-test.ps1` 找错了目录**：`read --all` 把 `read_*` 写在 `workDir`
   （`.\release`），脚本却在当前目录找，所以永远打印 “no read_* files”。已修正。

> 复跑日志（`hw-logs/hw-regression-*.log` / `.json`）留在本机，未随仓库发布——里面有
> 测试 MRZ 与 APDU 输出，按第 4 节的约定不入库。
