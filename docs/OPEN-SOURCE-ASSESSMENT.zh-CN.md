# passport-tool 开源发布评估

> 评估日期：2026-11-25
> 评估对象：`passportutilsTest` 工作副本（536 个文件 / 约 120 MB，无 Git 仓库）
> 评估方式：本地实际构建 + 运行 + 逐目录清点 + 核心源码审读
> 结论性质：工程与合规评估，不构成法律意见

---

## 0. 结论（先看这里）

**核心判断：程序“能用”是真的，仓库“能公开”不是真的。**

- 你在真实卡片上验证过的功能（读写 DG、BAC、AA、SOD、EF.COM、第三方读卡器识别，2026-08）在代码里能找到对应实现，构建也能通过，说明它不是一个空壳。
- 但当前工作目录**不能直接** `git init && push`。根目录有真实证件测试资料和工作区私钥；`src/main/resources` 里有一套公开测试密钥与一个使用国家机关名称的测试证书；Applet 含上游后门类；GP 密钥硬编码。这些任意一类公开，后果都不是“代码写得不好看”这个级别。
- 建议的发布方式是：**先做 P0 脱敏与法律整改（约 1–2 天），以 `v0.1.0-alpha` 形式小范围发布**，而不是现在直接公开 `main`。

**两个分数要分开看：**

| 视角 | 分数 | 含义 |
|---|---|---|
| 工具本身的技术价值 | **7.5 / 10** | 确实解决了“没有真实样证时如何做测试卡”的具体问题，中国 MRZ 解析是真实差异化 |
| 作为开源项目的发布就绪度 | **6.0 / 10**（2026-11-25 更新） | 证书、测试密钥、GP 默认值、C-01/C-02/C-04/C-15、许可证与测试已处理；剩余根目录数据排除、C-03/C-05/C-08、真卡回归 |

仓库里有一份 **AI 生成的** `docs/Passport Tool 开源项目评价报告.txt`（不是你写的），给出 7.2/10，它衡量的是“项目价值”，不是“发布就绪度”。那份报告对代码质量的判断（异常处理 2/10、测试 1/10）基本准确，但对**隐私与合规风险几乎没有着墨**，而后者才是眼下真正的阻塞项。

---

## 1. 我实际做了什么（可复现）

不是只读 README 下的结论：

1. `mvn -B -DskipTests package` → **BUILD SUCCESS**（约 55 秒，JDK 17.0.19 / Maven 3.9.15）。
2. `mvn -B test` → **Tests run: 0**。`src/test` 下 3 个 `Test*.java` 都是带 `main()` 的手工脚本，不是 JUnit 测试，Maven 一个都没执行。
3. 运行 `java -jar target/passport-tool-jar-with-dependencies.jar --help / --version / lds parse ...`，在临时目录里用样例数据跑了 `lds parse --dg2/--dg11/--dg12/--dg15/--sod/--efcom`、`lds gen --dg1`、`mrz --mrz`。
4. 逐目录清点：密钥/证书文件、证件类 PDF/JPG/DOCX、ZIP、重复的 `release*`、`target/`、`.idea/`、`.bak/.1` 残留。
5. 审读核心类：`CardServiceImpl`、`APDUDispatch`、`EFCOMBuilder/Parser`、`DG1Builder`、`SODBuilder`、`CertificateUtil`、`GpExecutor`、`QuickStarter`、`AaCommand`，以及 `passportapplet/` 的 Applet 源码。

过程中通过以上步骤**复现**了至少 5 个真实缺陷（见第 4 节），不是推测。

---

## 2. 项目定位与真实价值

### 2.1 它解决什么问题

在拿不到真实样证、或不能拿真实证件做联调的环境里，做一张**能被标准读卡器识别的测试卡**。这个需求真实存在，且市场上确实缺少“数据准备 → 芯片个人化 → 验证”一条龙的开源工具。JMRTD 只读不写，OpenSC 不面向 ePassport 个人化，GlobalPlatformPro 只管卡管理。

### 2.2 真实差异化

1. **中国证件 MRZ 的 30/90 字符格式解析**（CS/CD/CT/CR/CF），这是 JMRTD 没有的。
2. **写卡闭环**：`init` 装 Applet → PUT DATA 初始化 MRZ → BAC → 写 DG1/2/11/12/15/SOD/EF.COM → 装 AA 私钥。
3. **自签名 SOD**：测试场景不需要 ICAO 证书链，这个取舍是对的。
4. **项目工作区概念**（`quick-starter` + `sync` + `release/` 数据目录），比一堆散命令好用。

### 2.3 需要收回的表述

- 那份 AI 报告里的“全球唯一”“不可替代”**不是你写的**，也没有证据支撑；公开材料里不要沿用这类表述。同类研究和商业个人化工具是存在的，无法证明“唯一”，这种表述只会招来质疑。
- “第三方读卡器验证通过”是很有价值的证据。建议补一份 `docs/VALIDATION.md`，记录读卡器型号、软件版本、日期、脱敏日志与截图。**这不是怀疑验证的真实性**，而是把“作者知道”变成“别人能复现”；缺少这些信息时，读者只能当作“作者验证过”，无法独立确认。`docs/VALIDATION.md` 已按你提供的 2026-08 记录建好框架，设备型号待补。

---

## 3. 发布阻塞项（P0）

> **截至 2026-11-25 的状态**
>
> - 3.1 根目录真实业务数据：**仍需**在导出时排除（脚本已保证）；
> - 3.2 测试密钥：按作者决定随仓库发布，已加 `PUBLIC TEST KEY` 标注；GP 默认密钥已删除；
> - 3.3 证书：生成逻辑与 resources 中的 `sod_cert.der` / 样本 `sod.bin` 均已替换为 `TEST ONLY`；
> - 3.4 Applet：后门类为上游代码、未注册，已写入 `docs/APPLET-DIFF.zh-CN.md`；CAP 仍包含它们（作者决定先保留）；
> - 3.5 仓库卫生：`.gitignore`、导出脚本、CI、README 等已补齐，等待在干净目录 `git init`。

### 3.1 仓库根目录的真实业务数据（`src/main/resources` 除外）

> **范围说明（按作者 2026-11-25 说明修正）**：`src/main/resources/**` 下的内容（含各种 key、
> quickstart 样本）是**公开证件样本/测试数据**，不属于本项；本项只针对仓库根目录下作者
> 自己测试过真实证件的工作目录。

仓库根目录有至少 4 组作者用于真实卡片测试的目录：

- `chuanwenhao/`：台胞证正反面 PDF、人像、MRZ、BAC、读出的 DG、ZIP 备份（约 1.7 MB / 31 文件）
- `liweishen/`、`ZLS/`、`LAS/`：其他姓名缩写的项目目录，含 MRZ、BAC、人像、读卡结果
- `docs/print/` 与多个 `release*/` 下的 `往来港澳通行证.docx` / `.jpg`：证件排版文件与打印素材
- `docs/MRZ.txt`、`docs/real.txt`、`docs/bac.txt`、`release*/MRZ.txt` 等：MRZ/BAC 明文

这些是作者测试真实证件时留下的数据：目录名是真人姓名、照片是真人照片、证件号符合真实编码规则。
公开后无法向读者解释“这不是真的”，属于个人信息/敏感个人信息，不能作为“示例数据”。

**处置：**
1. 公开仓库**不包含**任何根目录下的 `release*`、`chuanwenhao*`、`liweishen`、`ZLS`、`LAS`、`docs/print`、`*.zip`、`*.docx`、`*.pdf`、`read_*.bin`、`MRZ*.txt`、`bac*.txt`。
2. 公开示例统一来自 `src/main/resources/quickstart/`；不要从根目录工作区复制数据进去。
3. 如果这些资料曾经进过任何 Git 仓库或网盘/聊天记录，公开前要评估是否需要清理历史；**当前目录没有 `.git`，这是唯一的好消息，务必不要先 `git add .` 再清理。**

### 3.2 私钥：测试密钥可公开，真实密钥必须移除

按作者说明，`src/main/resources/keys/` 下的 `aa_private.der`、`sod_private.der` 是**公开测试密钥**，
用于 quickstart 样本，不具备真实安全价值。这一点可以接受，但必须满足两个条件：

1. 文件旁/README 明确写 `PUBLIC TEST KEY — NO SECURITY VALUE`；
2. 真实卡片用过的 GP 密钥、AA/SOD 密钥绝不入库。

真正需要处理的是：

- `release*/keys/`、`chuanwenhao/keys/` 等根目录工作区里的同名私钥（随工作区一起排除）；
- `CardConfig`、`GpExecutor`、`gp.bat`、`key.txt`、`gp/cmd.txt` 里的 GP 密钥（本次已删除默认值，`gp.bat`/`key.txt` 不导出）；
- `target/classes/keys/`（构建产物，不提交）。

**处置：**
1. 公开仓库保留的测试私钥改名/标注为 `testonly_*` 或放在 `src/main/resources/keys/README.md` 说明。
2. `quick-starter` 复制测试密钥作为“快速体验”；README 与 `keys/README.md` 明确提示真实卡请用 `keygen` 生成自己的密钥。
3. 轮换所有真实卡片上用过的 GP 密钥；如果 `key.txt`/`gp.bat` 里有真实密钥，公开前删除或替换。
4. 公开构建不再使用内置 GP 密钥（本次已改）。

### 3.3 SOD 证书 Subject 使用了国家机关名称

作者说明这是测试用途、后续会替换。`CertificateUtil.generateSelfSigned()` 原来的 Subject 里直接使用了
中国政府与某国家移民管理机构的名称（原文已在本报告中脱敏），并用 `C=CN` 标识国别。

即使这是测试证书、PA 也因自签名而失败，证书 Subject 仍会被平台、审阅者和用户**按字面理解**；
再配上公开的测试私钥，任何人都能签出“看起来由中国政府签发”的 SOD。这不是说作者在冒充，
而是公开仓库里的字面表述会带来很高的解释成本与举报风险。

**处置（建议在公开发布前完成）：**
1. Subject 改为明确标识测试性质（**本次已改**）：
   `CN=TEST ONLY - Passport Test CA 001, OU=Test Card, O=Not a real authority, C=XX`
2. 增加自定义扩展或 Certificate Policies，写明 `TEST ONLY / NOT FOR TRAVEL`。
3. 保留测试私钥时，明确标注 `PUBLIC TEST KEY`；真实卡私钥不入库。
4. README/DISCLAIMER 明确：本证书**不是**任何国家 PKI 的一部分，不通过 Passive Authentication。
5. 仓库中已有的 `sod_cert.der` / `sod_private.der` / 样本 `sod.bin` 已于 2026-11-25 替换为
   `TEST ONLY` 证书并重新生成（指纹见 `src/main/resources/keys/README.md`）。

### 3.4 Applet 的后门代码与 LGPL 合规

`passportapplet/` 是 JMRTD 参考 Applet 的修改版（源码头写明 Radboud University，LGPL-2.1；目录下另有 LGPL-3.0 文本）。其中包含：

- `EvilInterface.java`：定义 `0xE6` 后门 CLA 与“打开后门/关闭后门”指令
- `EvilPassportApplet.java`：实现了 `backdoorIsOpen` 状态机，注释里还留着 `ACCESS_CODE` 的定义
- 主程序的 APDU 常量类里也曾保留同义的后门 CLA 常量（本次已删除）
- 已构建的 CAP 里包含这两个后门 class

这些类来自上游 JMRTD 的研究/测试代码，**不是作者添加的**（作者已确认），且默认没有注册为可安装 Applet。
但在开源仓库里出现“后门”“evil”“access code”这些词，足以让任何安全审查直接亮红灯；
CAP 里也确实带着这些 class。因此建议从构建中移除，而不是指责作者。

**处置：**
1. 公开前从构建中删除两个后门类，重新生成 CAP（本次导出脚本已默认排除这两个源文件）。这不是许可证要求，是安全审查建议。
2. 若坚持保留，必须在 README 显著位置说明“上游研究代码、未注册、不可选择”，并提供独立目录与许可证说明。
3. 许可证分层（详见 [`docs/LICENSING.zh-CN.md`](LICENSING.zh-CN.md)）：
   - 主程序（`src/main/java`）：Mulan PSL v2（现有 `LICENSE`）
   - `passportapplet/`：LGPL-2.1-or-later（JMRTD 衍生作品，保留原版权头，提供完整源码）
   - 依赖（JMRTD、BouncyCastle、scuba、GP、picocli、Jackson、Thumbnailator）：逐一列在 `NOTICE`
4. 发布 `jar-with-dependencies` 会把 LGPL/Apache 依赖一起打包，必须提供对应源码获取方式与 NOTICE。**不能只发一个 uber-jar 了事。**

### 3.5 仓库卫生与可复现构建

- 没有 `.git`、没有 `.gitignore`、没有 CI。
- `target/` 74 MB（含两个 jar）、`.idea/`、8 个 `release*` 目录、`*.zip`、`*.bak`、`*.1`、`dependency-reduced-pom.xml` 全在工作目录里。
- 版本号 `1.2-SNAPSHOT`，但文档里同时出现 1.0/1.1/1.2/2.1，没有 CHANGELOG，没有 tag。
- 45/73 个 Java 文件没有许可证头。

这些不致命，但会让第一次 clone 的人以为下载错了仓库，也会让 `git log` 变成垃圾场。好消息是现在没有历史，**可以在一次干净的导出里解决**。

---

## 4. 代码审查结论（摘要）

完整清单、行号和修复建议见 [`CODE-REVIEW.zh-CN.md`](CODE-REVIEW.zh-CN.md)。这里只列会影响“发布可信度”的几条：

| 编号 | 问题 | 证据 | 状态 |
|---|---|---|---|
| C-01 | `lds gen --dg1` 生成的是**裸 ASCII MRZ**，不是合法 DG1 TLV | 原 `LdsGenCommand.java:169-174`；实测输出 30 字节 `43 53 43 41...` | ✅ 已修，`Dg1BuilderTest` 覆盖 |
| C-02 | EF.COM 的 DG tag 映射错误 | 原 `EFCOMBuilder.java:112-119` 把 DG1 写成 `0x60`、DG2 写成 `0x61`、DG5 写成 `0x75` | ✅ 已修，`EfcomTest` 覆盖；样本 `ef.com.bin` 已重生成 |
| C-03 | `CardService.putData()` 是空实现，却打印 “completed” | `CardServiceImpl.java:237-269` | ⬜ 未修（`init` 走 GP，不受影响） |
| C-04 | AA 校验用 `MD5withRSA` | 原 `CardServiceImpl.java:340`；Applet 是 SHA-1 + ISO 9796-2 | ✅ 已修，`AaVerifierTest` 通过；2026-11-25、2026-12-14 实卡均通过 |
| C-05 | 连接了两次卡片，写卡走的是**没有 Secure Messaging** 的第二个 channel | `CardServiceImpl.java:71-88` | ⬜ 未修（需要重构连接状态机） |
| C-06 | `DG1Builder` 的 MRZ 解析/转换路径会 NPE 或返回 null | 原 `DG1Builder.java:18-42` | ✅ 随 C-01 修复 |
| C-07 | TD3 拼装少一位、复合校验位写死 `0` | 原 `DG1Builder.java:109-118` | ✅ 随 C-01 修复 |
| C-08 | `validate` 是占位命令 | `PassportTool.java:152`、`ValidateCommand.java` | ⬜ 未修（README 已不把它写成“验证通过”） |

测试从 0 个用例增加到 10 个 JUnit 5 用例（DG1、EF.COM、AA、SOD、MRZ）。
另外，`PassportCLI` 曾有 1626 行旧入口与 picocli 新入口并存，已于 0.1.0-alpha 删除（仅保留 `init --with-com` 一个旧参数）；`throws Exception`、`System.exit`、`printStackTrace`、`System.out` 遍布命令层。这些是“工程质量”问题，不阻塞发布，但会持续拖慢贡献者。

---

## 5. 与旧 AI 评估报告的差异

| 旧 AI 报告结论 | 本次核对 |
|---|---|
| 综合 7.2/10 | 作为“项目价值”可接受；发布就绪度已从 3.5 提升到 6.0（2026-11-25） |
| 功能完整性 8/10 | 偏高。`lds gen --dg1`、`putData`、`aa do`、`validate` 四条主路径实际不可用/不完整 |
| 代码质量 6/10 | 略高。分层思路好，但重复、静默失败、无日志、无测试，5/10 更合适 |
| 安全性 5/10 | 严重偏高。固定私钥 + 冒用政府 CA + 后门类 + 明文 GP，2.5/10 更接近事实 |
| “全球唯一” | AI 生成、无法证实，非作者表述；公开材料应删除 |
| “PA 不适用” | 这个判断是对的：测试卡场景不应假装能过 PA，应明确写“不提供” |
| 待办 P0 清单 | 漏掉了**隐私数据清理**和**私钥/证书整改**，这两项应排在 README 之前 |

---

## 6. 建议的发布路线

### 阶段 0：脱敏（1–2 天，必须）

1. 用 `scripts/prepare-public-release.ps1` 导出干净目录（默认拒绝私钥、证件资料、`.cap`、`target`）。
2. 移除/轮换私钥，改证书 Subject，删除 Applet 的后门测试类，重建 CAP。
3. 在干净目录 `git init`，首次提交**只含源码 + 文档 + 构建脚本**。
4. 复查 `git status` 与导出报告，确认 0 blocker。

### 阶段 1：v0.1.0-alpha（1 周，小范围）

- 补齐 `README.md`、`DISCLAIMER.md`、`SECURITY.md`、`CONTRIBUTING.md`、`NOTICE`、`CHANGELOG.md`
- 已修 C-01/C-02/C-04/C-15，并加 10 个 JUnit 用例；CI 跑 `mvn verify`。继续 C-03/C-05/C-08。
- 在 README 明确“alpha / 未在多种读卡器上验证 / 不提供 PA”
- 发布为 GitHub prerelease，邀请 3–5 位同行试用，收集读卡器型号

### 阶段 2：v0.2.0-beta（2–4 周，公开）

- 统一 `CardService` 连接/认证状态机，写卡走 `PassportService` 的 SM 通道
- 引入 SLF4J，去掉 `System.out` 与 `printStackTrace`
- 把 `validate` 做成真校验（DG 哈希 + SOD 签名 + 可选的证书链），并明确“自签名时 PA 预期失败”
- 补 `docs/VALIDATION.md`（设备、软件版本、APDU 日志脱敏）
- jpackage 打包 Windows 发行版

### 阶段 3：v1.0

- DG3/DG4、PACE 视 Applet 能力推进
- 可复现构建、依赖锁定、SBOM
- 贡献者指南与 issue 模板

---

## 7. 我已经准备好的东西

除下面的文件外，本次还做了这些**低风险代码/数据改动**（不改变已配置密钥时的正常行为）：

1. 证书生成 Subject 改为明确的 `TEST ONLY`，不再使用国家机构名称；并用新证书重新生成了 `sod_cert.der`、`sod_private.der`、`sod_public.der` 与样本 `sod.bin`；
2. 删除 `APDUConstants` 中未使用的后门 CLA 常量；
3. 移除 GP 密钥的内置默认值，缺失时明确报错，日志中的密钥打码；
4. `quick-starter` 在没有内置密钥时给出 `keygen` 提示，而不是逐文件报 warning；
5. 移除读卡器 `DESKO` 默认值，改为自动探测/留空；
6. 修复 C-15：`lds gen --sod` 优先使用项目 `keys/` 下的密钥，重复生成结果一致；
7. 公开数据策略改为“完整测试数据包”（含公开测试密钥、CAP、样本 SOD），并加 `PUBLIC TEST KEY` 标注；
8. Applet 与上游的差异整理成 `passportapplet/patches/` 与 `docs/APPLET-DIFF.zh-CN.md`。

| 文件 | 用途 |
|---|---|
| `README.md` | 对外首页：定位、能力边界、快速开始、已知问题 |
| `DISCLAIMER.md` | 法律与使用边界（中英） |
| `SECURITY.md` | 漏洞报告、密钥泄露处置、支持范围 |
| `CONTRIBUTING.md` | 贡献流程、代码风格、测试要求 |
| `CHANGELOG.md` | 从 0.1.0 开始记录 |
| `NOTICE` | 第三方组件与许可证清单 |
| `docs/LICENSING.zh-CN.md` | 分层许可证与 CAP/fat jar 分发义务 |
| `docs/APPLET-DIFF.zh-CN.md` | Applet 上游差异、补丁与 CAP 复现 |
| `docs/VALIDATION.md` | 作者验证记录与第三方复现模板 |
| `.gitignore` / `.gitattributes` | 防止工作区数据与构建产物入库 |
| `.github/workflows/build.yml` | JDK 17 + Maven 构建 + 测试 |
| `.github/ISSUE_TEMPLATE/*` | Bug/功能模板（含“不要贴真实证件数据”提示） |
| `scripts/prepare-public-release.ps1` | 白名单导出 + 密钥/隐私/证书扫描 + SHA256 清单 |
| `docs/CODE-REVIEW.zh-CN.md` | 30 条可执行缺陷清单 |
| `docs/RELEASE-CHECKLIST.zh-CN.md` | 发布前逐项勾选 |

---

## 8. 风险提示

1. **不要先公开再清理。** 一旦推送，即使 force-push，fork、缓存、搜索引擎都可能保留副本。
2. **不要在 issue 里让用户上传真实证件。** 模板里必须写明“用虚构数据复现”。
3. **不要宣传“可制作护照”。** 应表述为“制作仅用于测试环境的测试卡”，并保留强制水印/标识要求。
4. **不要承诺 PA/EAC。** 自签名证书无法通过真实 PA，这是设计边界，不是 bug。
5. 本文是工程建议，不构成法律意见；涉及证件、密码设备和个人信息，正式发布前建议让了解当地法规的律师过一遍 `DISCLAIMER.md` 与数据处置方案。

---

## 9. 一句话总结

**这是一个有真实价值、也确实跑通过的工具。经过 2026-11-26 的整改与 2026-12-14 的真卡复跑，它已经具备以 `v0.1.0-alpha` 发布的条件；剩下的主要是根目录数据排除和 C-03/C-05/C-08 的后续修复。**
