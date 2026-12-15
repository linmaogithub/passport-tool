# passport-tool

**电子护照测试卡个人化与读写工具** — ePassport test-card personalization & reader tool.

> 🌐 [English](README.en.md) | **简体中文**

> 📘 **新手先看**：[分步教程](docs/zh/TUTORIAL.md) —— 从零写出一张测试卡，图文并茂，含"买卡避坑"和 18 张图。

> **v0.1.0-alpha**（2026-11-26）— 首个公开预览版，核心个人化流程可用，已知问题见文末。

> ⚠️ **FOR TESTING AND EDUCATION ONLY.**
> 本工具只用于**实验室/开发环境中的授权测试卡**。禁止用于读取、复制、克隆或伪造任何真实身份证件。
> 详见 [DISCLAIMER.md](DISCLAIMER.md)。

[![build](../../actions/workflows/build.yml/badge.svg)](../../actions)
![Java](https://img.shields.io/badge/Java-17-blue)
![License](https://img.shields.io/badge/license-MulanPSL--2.0-blue)

---

## 这是什么

在没有真实样证、或不能拿真实证件做联调的环境里，制作一张**能被标准 ePassport 读卡器识别**的测试卡：

```
数据准备  →  LDS 生成  →  芯片个人化  →  读回校验  →  交给读卡器/业务系统联调
```

覆盖 ICAO 9303 的 LDS 结构（DG1/2/11/12/15、SOD、EF.COM），支持中国证件的 30/90 字符 MRZ 变体，并内置 GlobalPlatformPro 以完成 Applet 安装与卡管理。

### 能力边界（请先读）

| 能力 | 状态 | 说明 |
|---|---|---|
| 读取 DG1/DG2/DG11/DG12/DG15/SOD/EF.COM | ✅ 作者已在第三方读卡器验证 | 2026-08，非独立复现 |
| 写入上述 DG | ✅ 作者已验证 | 写卡走 Applet 的明文通道，仅适用于本项目 Applet |
| BAC（含动态 MRZ） | ✅ | |
| 中国 MRZ（CS/CD/CT/CR/CF，30/90 字符） | ✅ | 本项目的差异化能力 |
| AA 私钥安装 | ✅ 作者已验证 | `aa do` 改为 SHA-1 + ISO 9796-2：离线向量、2026-11-25 与 2026-12-14 实卡复跑均通过 |
| DG3 / DG4（指纹/虹膜） | ❌ 未实现/未测试 | |
| PACE / EAC | ❌ 未实现 | Applet 侧也缺代码 |
| Passive Authentication（PA） | ❌ 设计上不提供 | 使用自签名证书，PA 必然失败；这是测试卡场景的取舍 |
| SOD 真实证书链校验 | ❌ 不提供 | 需要 ICAO PKI |
| `validate` 命令 | ⚠️ 占位 | 目前只做解析，不做验签 |
| GUI / 安装包 | ❌ 未提供 | 仅 CLI |

**不要**把本工具用于真实护照、真实证件或任何生产签发流程。

---

## 系统要求

- Windows 10/11（作者主要在 Windows 上验证；Linux/macOS 未测试）
- JDK 17+
- PC/SC 读卡器（作者使用 DESKO 与 ACS ACR122）
- 一张可安装 Applet 的 JavaCard 测试卡
- 本项目的 Applet（`passportapplet/`，基于 JMRTD 参考实现修改）

---

## 构建

```bash
git clone https://github.com/linmaogithub/passport-tool.git
cd passport-tool

# 仅构建（跳过测试）
mvn -B -DskipTests package

# 产物
# target/passport-tool.jar                      （需要 target/lib/gp.jar）
# target/passport-tool-jar-with-dependencies.jar（推荐，单文件）
```

要求 Maven 3.9+。构建使用 `src/main/resources/tools/gp.jar`（GlobalPlatformPro），
其许可证与来源见 [NOTICE](NOTICE)。

### 自包含 Windows 版（内置 JRE）

不需要用户安装 Java。推荐让 GitHub Actions 构建，避免占用本机磁盘：

- 工作流 `windows-package` 会生成 `passport-tool-0.1.0-windows-x64.zip`（app-image + JRE）；
- 本地/第二台机器的构建方法见 [docs/PACKAGING.md](docs/PACKAGING.md)；
- 产物是解压即用的文件夹，不是安装程序；`.msi` 需要 WiX，暂不默认提供。

---

## 快速开始（使用内置样例数据）

> 样例是**公开测试数据**，不含真实人员信息。不要用真实证件数据替换后提交到仓库。

```bash
# 1. 建一个工作目录
mkdir my-testcard && cd my-testcard

# 2. 生成项目工作区（release/ + config + 完整样例：DG1/2/11/12/15、EF.COM、SOD、MRZ、人像）
java -jar ../passport-tool/target/passport-tool-jar-with-dependencies.jar quick-starter

# 3. 看看数据（不需要读卡器）
java -jar ../passport-tool/target/passport-tool-jar-with-dependencies.jar lds parse --dg2
java -jar ../passport-tool/target/passport-tool-jar-with-dependencies.jar lds parse --sod
java -jar ../passport-tool/target/passport-tool-jar-with-dependencies.jar lds parse --efcom

# 4. 样例已自带测试密钥和 SOD；如果要换成自己的：
java -jar ... keygen --aa
java -jar ... lds gen --dg15
java -jar ... keygen --sod
java -jar ... lds gen --sod      # 会使用 release/keys 下的 sod_*，结果可复现

# 5. 个人化前，先在 passport-tool.json 的 cardKeys 填入 GP 密钥
#    5a. 空卡首次使用：先把 Applet 装到卡上（只做一次）
java -jar ... applet install

#    5b. 写数据（会覆盖卡上现有数据，务必确认是测试卡）
java -jar ... init --mrz "CSCA32732010<2901178<8108038<2" --all -y
#    以后重复个人化只跑这一步；Applet 不用删、不用重装

# 6. 安装 AA 私钥（可选）
java -jar ... aa install

# 7. 读回并生成报告
java -jar ... read --all
```

> **注意**：样例里的 `dg1.bin` 与 `mrz.txt` 是配套的。
> 如果你把 `mrz.txt` 换成另一组值，必须同时重新生成 `dg1.bin`，
> 否则会出现 “BAC 能过、DG1 内容却是旧数据” 的不一致。
> `lds gen --dg1` 需要完整 88 字符 TD3 或 90 字符中国 MRZ；30 字符 BAC-only MRZ 只用于 BAC，不能生成 DG1。

### 使用自己的数据

| 文件 | 内容 | 生成命令 |
|---|---|---|
| `release/mrz.txt` | 30 或 90 字符 MRZ | 手写 / `mrz --mrz ... --set-project` |
| `release/dg1.bin` | DG1 TLV | `lds gen --dg1`（需要完整 88/90 字符 MRZ） |
| `release/dg2.jpg` / `.jp2` | 人像 | `lds gen --dg2 [--quality 0.8]` |
| `release/dg11.txt` | `PinyinName=...` / `ChineseName=...` | `lds gen --dg11` |
| `release/dg12.bin` | DG12 | 样例 |
| `release/keys/aa_public.der` | AA 公钥 | `keygen --aa` → `lds gen --dg15` |
| `release/ef.com.bin` | 公共数据 | `lds gen --efcom` |
| `release/sod.bin` | 安全对象 | `lds gen --sod` |

---

## 命令一览

```
passport-tool
├── quick-starter              初始化项目工作区（release/、config、样例）
├── sync                       同步派生文件（bac.txt、dg2.jpg、dg_hashes.txt、sync_report.txt）
├── applet install|delete|status  卡管理：装 / 删 / 查 Applet（与 init 分开）
├── init                       个人化：PUT DATA → BAC → 写 DG → 装 AA（不装 Applet）
├── read                       读卡：--all / --dg1 / --dg2 / ... / --clear
├── write                      写卡：--all / --dg1 / ...
├── validate                   校验（当前为占位实现）
├── lds
│   ├── parse                  解析 DG1/2/11/12/15/SOD/EF.COM 并显示
│   ├── gen                    生成 dg1/dg2/dg11/dg15/efcom/sod
│   ├── extract                从 DG2 提取人像
│   └── export                 导出 AA/SOD 密钥组
├── keygen --aa | --sod        生成密钥/证书
├── aa install | aa do         安装 AA 私钥 / 执行 AA
├── gp                         透传 GlobalPlatformPro
├── mrz                        解析 MRZ / BAC
└── hexbin / dumpbin / hash    十六进制、哈希工具
```

`passport-tool <command> --help` 查看每个命令的参数。

---

## 配置

程序从**当前工作目录**读取 `passport-tool.json`（不存在时自动生成默认配置）：

```json
{
  "workDir": "./release",
  "cardKeys": {
    "keyEnc": "",
    "keyMac": "",
    "keyDek": ""
  },
  "readerIndex": 0,
  "readerName": "",
  "appletAID": "A0000002471001"
}
```

- `workDir`：数据目录（相对当前目录）
- `readerIndex` / `readerName`：不内置任何读卡器型号。留空时由 `quick-starter` 探测、`gp` 自行选择；多读卡器时用 `readerIndex` 指定（`docs/listreaders.txt` 可参考）。
- `cardKeys`：GP 密钥。`applet`（安装/删除 Applet）与 `gp` 命令**必须**配置，否则会明确报错（不再回退到内置测试密钥）。**不要**把真实卡片密钥写进仓库或提交到 issue。
- `appletAID`：默认 JMRTD Applet AID

> 因为配置按 CWD 解析，建议在专门的工作目录里运行，不要直接在仓库根目录跑 `init`。

---

## 项目结构

```
src/main/java/com/passport/
├── PassportTool.java            # picocli 入口
├── LdsGenCommand.java            # 生成 DG / EF.COM / SOD
├── *Command.java                # 命令层
├── service/                     # CardService 门面与实现
├── enhanced/                    # APDU 常量/分发、文件系统、写选项
├── lds/                         # parser / builder / model / mrz / util
├── config/                      # 配置加载
├── gp/                          # GlobalPlatformPro 子进程封装
└── util/                        # Hex/Hash/KeyGen 等
src/main/resources/
├── applet/                      # 测试 Applet CAP（由 passportapplet/ 构建）
├── keys/                        # 示例密钥（公开仓库应排除私钥）
├── quickstart/                  # quick-starter 模板
└── tools/gp.jar                 # GlobalPlatformPro
passportapplet/                  # Applet 源码（LGPL-2.1+，JMRTD 参考实现修改）
docs/                            # 设计与验证文档
```

---

## 已知问题

发布 `v0.1.0-alpha` 前已知、并在修复计划中的问题（详见 [代码审查报告](docs/CODE-REVIEW.zh-CN.md)）：

| 编号 | 问题 | 影响 | 临时办法 |
|---|---|---|---|
| C-03 | `CardService.putData()` 是空实现 | 调用方误以为 MRZ 已初始化 | 使用 `init`（走 GP 发送 PUT DATA） |
| C-05 | 写卡使用第二个无 SM 的通道 | 仅本项目 Applet 可用；真实卡会 6982 | 无（需要重构） |
| C-08 | `validate` 是占位 | 不能作为“验证通过”的依据 | 用 `read --all` + 第三方读卡器 |

已在 `v0.1.0-alpha` 修复并有测试覆盖：

- **C-01**：`lds gen --dg1` 现在生成合法 DG1 TLV（`61 5B 5F 1F 58 ...`），30 字符 BAC-only MRZ 会明确报错
- **C-02**：EF.COM tag 映射集中到 `DGType`，样本 `ef.com.bin` 已重新生成（`0x61/0x75/0x6B/0x6C/0x6F/0x77`，不含 `0x60`）
- **C-04**：AA 改为 SHA-1 + ISO 9796-2 校验，并拆出可离线测试的 `AaVerifier`
- **C-15**：`lds gen --sod` 使用项目 `keys/`，同一密钥下 SOD 可复现

更多工程问题（`System.exit`/`printStackTrace`、无日志框架）见审查报告。

---

## 测试

`mvn verify` 会跑 10 个 JUnit 5 用例，分布在 5 个测试类：

| 测试类 | 用例 | 覆盖内容 |
|---|---|---|
| `Dg1BuilderTest` | 3 | DG1 TLV 构建、30 字符 BAC-only MRZ 被拒绝、90 字符中国 MRZ 原样保留（再用 JMRTD `DG1File` 解析回来） |
| `EfcomTest` | 4 | EF.COM 生成/解析往返、默认 tag 列表不含 `0x60`、目录扫描只收卡上真实存在的 DG、`--with-com` 把 `0x60` 放到首位 |
| `AaVerifierTest` | 1 | AA 的 SHA-1 + ISO 9796-2 离线签名向量 |
| `SodBuilderTest` | 1 | SOD 哈希与确定性 |
| `ChinaMrzParserTest` | 1 | 中国 30 字符 MRZ 解析 |

`src/test/java` 下另有 3 个只有 `main()` 的手工调试类（`TestDG11` / `TestDG12` / `TestDG15SOD`），
不含 `@Test`，不参与自动化测试。

```bash
mvn -B verify
```

---

## 开发与维护

- [DEVELOPMENT.md](DEVELOPMENT.md)：**AI 使用说明**、代码地图、当前技术债、给未来 AI 助手的规则
- [docs/UPLOAD-CHECKLIST.md](docs/UPLOAD-CHECKLIST.md)：**每次 push 前必读**
- [docs/HARDWARE-TEST.md](docs/HARDWARE-TEST.md)：**真卡闭环测试**，生成可分享的日志
- [docs/PERF-COMPARISON.zh-CN.md](docs/PERF-COMPARISON.zh-CN.md)：**模拟卡与真卡读取性能对比**（结论：慢在卡端加密）
- `scripts/install-git-hooks.ps1`：安装 pre-push 检查（可选，但推荐）

> AI 使用披露：本项目部分代码/测试/文档在 AI 对话辅助下起草，维护者负责设计、取舍与测试；
> 所有合并前都经过 `mvn verify`，涉及卡片的改动需要真卡回归。详见 [DEVELOPMENT.md](DEVELOPMENT.md)。

---

## 贡献

见 [CONTRIBUTING.md](CONTRIBUTING.md)。提交 issue 前请阅读 [SECURITY.md](SECURITY.md)：

- **不要**在 issue/PR 中粘贴真实证件、真实 MRZ、BAC、密钥或读卡器日志中的个人信息。
- 复现时请使用虚构数据（如 `TEST SUBJECT` / `E00000000`）。
- **push 前**运行 `scripts/pre-push-check.ps1`；只在正式仓库里推送，不要从旧工作区 `git add .`。

---

## 许可证

- 主程序：**Mulan PSL v2**，见 [LICENSE](LICENSE)
- `passportapplet/`：**LGPL-2.1-or-later**（JMRTD 参考实现，保留原版权头），见 `passportapplet/LICENSE`
- 第三方组件：见 [NOTICE](NOTICE)

分层许可证、fat jar/CAP 的分发义务与常见问题，见 [docs/LICENSING.zh-CN.md](docs/LICENSING.zh-CN.md)。
发布 `jar-with-dependencies` 时请同时遵守依赖的 LGPL/Apache 条款。

---

## 免责声明

本项目与任何政府、移民局、护照签发机构无关。
“测试卡”指仅用于实验室验证的卡片，**不得**作为身份证明或旅行证件使用。
完整声明见 [DISCLAIMER.md](DISCLAIMER.md)。
