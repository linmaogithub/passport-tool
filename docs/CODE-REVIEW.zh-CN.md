# passport-tool 代码审查报告

> 审查日期：2026-11-25
> 范围：`src/main/java`（70 个文件，约 1.1 万行）、`src/test/java`、`pom.xml`、`passportapplet/`
> 方法：静态审读 + 本地构建 + 样例数据实测；**未连接真实卡片**，涉及卡片的结论以代码路径和 Applet 源码为依据
> 配套文档：[开源发布评估](OPEN-SOURCE-ASSESSMENT.zh-CN.md)

严重度定义：

- **P0**：公开前必须处理，涉及个人信息、密钥、法律风险或许可证
- **P1**：影响主流程正确性或发布可信度，应在 alpha 前修复
- **P2**：工程质量/可维护性，可持续改进

---

## 一、P0：安全与合规

### S-01 仓库根目录的真实业务数据（`src/main/resources` 除外）

> **范围说明**：`src/main/resources/**`（含各种 key、quickstart 样本）按作者说明是公开测试样本，
> 不属于本项。本项只针对仓库根目录下作者测试真实证件留下的工作目录。

**位置**：`chuanwenhao/`、`liweishen/`、`ZLS/`、`LAS/`、`docs/print/`、`docs/MRZ.txt`、`docs/real.txt`、`docs/bac.txt`、`release*/MRZ.txt`、`release*/read_*.bin`、`*.zip`

**证据**：这些目录含台胞证/往来港澳通行证 PDF、真人照片、MRZ、BAC、读出的人像与 DG；目录名是姓名缩写。

**风险**：这些是作者测试真实证件时留下的数据，公开即构成个人信息泄露。

**修复**：

1. 公开仓库**完全排除**上述根目录路径（已由 `scripts/prepare-public-release.ps1` 的白名单机制保证）。
2. 公开示例统一来自 `src/main/resources/quickstart/`，不要从根目录工作区复制。
3. 不要先用 `git add .` 再删；现在没有 `.git` 是最后的干净机会。

---

### S-02 真实卡私钥与 GP 密钥

**位置**：

- `src/main/resources/keys/aa_private.der`、`sod_private.der`：按作者说明为**公开测试密钥**，可保留，但需标注
- `release*/keys/`、`chuanwenhao/keys/*`：根目录工作区私钥，随工作区排除
- `target/classes/keys/*`：构建复制，不提交
- `CertificateUtil.java:31-32` 固定加载 `sod_private.der` / `sod_cert.der`
- `QuickStarterCommand.java:55-61` 把 5 个密钥文件复制到用户工作区
- `CardConfig.java`、`GpExecutor.java`、`gp.bat`、`key.txt`、`gp/cmd.txt`：GP 密钥（默认值本次已删除）

**风险**：

- 测试密钥公开本身可接受，但如果不标注，用户会误以为它是安全配置；
- GP 密钥如果对应真实测试卡，公开后任何人都能安装/删除 Applet；
- `CertificateUtil` 优先加载固定资源，会让 `keygen` 生成的密钥被忽略（见 C-15，已修）。

**修复**：

1. 公开仓库保留的测试私钥加 `PUBLIC TEST KEY — NO SECURITY VALUE` 说明（建议放在 `src/main/resources/keys/README.md`）。
2. 根目录工作区私钥、`gp.bat`、`key.txt` 不导出。
3. GP 密钥不再有默认值（本次已改），真实卡密钥不入库并轮换。
4. 长期看，`quick-starter` 应优先提示 `keygen --aa` / `keygen --sod`，测试密钥只作为快速体验。

---

### S-03 证书 Subject 使用国家机关名称

**位置**：`CertificateUtil.java:156-160`

生成证书时，Subject 直接使用了中国政府与某国家移民管理机构的名称（原文在此脱敏），并用 `C=CN` 标识国别。
作者说明这是测试用途、后续会替换。

**证据**：`lds parse --sod` 实测输出的 `O`/`OU` 字段即为上述机构名称。

**风险**：即使 PA 因自签名失败，公开仓库里的证书 Subject 仍会被平台、审阅者和用户**按字面理解**；
配合公开测试私钥，任何人都能签出“看起来由中国政府签发”的 SOD。这是解释成本与举报风险，不是对作者动机的判断。

**修复**：

```java
X500Name issuerName = new X500Name(
  "CN=TEST ONLY - Passport Test CA 001, OU=Test Card, O=Not a real authority, C=XX");
```

并在证书里加 `CertificatePolicies` 或自定义扩展写明 `TEST ONLY - NOT FOR TRAVEL`；README 明确“不属于任何国家 PKI，不通过 PA”。

> **本次处理**：已修改 `CertificateUtil.generateSelfSigned()` 的 Subject 为上述测试标识；
> 并用新证书重新生成了 `src/main/resources/keys/sod_cert.der`、`sod_private.der`、
> `sod_public.der` 与样本 `quickstart/release/sod.bin`。`lds parse --sod` 已验证 Subject 为 TEST ONLY。

---

### S-04 Applet 内含后门类

**位置**：

- `passportapplet/src/sos/passportapplet/EvilInterface.java:37-45`（后门 CLA `0xE6`、打开/关闭指令、`ACCESS_CODE` 注释）
- `passportapplet/src/sos/passportapplet/EvilPassportApplet.java:12-74`（`backdoorIsOpen` 状态机）
- 主程序 `APDUConstants.java` 中的同义常量（**本次已删除**）
- 已构建 CAP 中含这两个后门 class

**说明**：这来自 JMRTD 上游的研究/测试 Applet，**不是作者添加的**，默认未注册为可安装 Applet，当前不可被选择；
但公开仓库里出现“后门”代码，任何安全审计都会直接拒绝。

**修复**：

1. 从构建中删除 `EvilInterface.java`、`EvilPassportApplet.java`，重新生成 CAP。
2. 本次提供的导出脚本已默认排除这两个源文件；请在本地仓库也删除它们并重新构建 CAP。
3. 若保留，必须在 README 顶部解释其来源、未注册状态与不可选择性。

---

### S-05 GP 密钥明文、命令行暴露、CLR 模式

**位置**：

- `CardConfig.java:34-36` 硬编码三组 keyEnc/keyMac/keyDek 默认值
- `GpExecutor.java:33-36` 再硬编码一份
- `GpExecutor.java:149-170` 通过命令行参数传给子进程
- `GpExecutor.java:160-162` 强制 `--mode CLR`
- `GpExecutor.java:170` 把完整命令（含密钥）打印到 stdout
- `gp.bat:5-8`、`docs/key.txt`、`gp/cmd.txt` 同样明文

**风险**：密钥出现在进程列表、终端日志、CI 日志、issue 截图里；`CLR` 模式让 GP 命令在总线上明文传输。

**修复**：

1. 删除默认值，配置缺失时明确报错，不静默回退。
2. 用环境变量或临时文件传密钥；至少不要把密钥打进日志（打印时打码）。
3. `CLR` 改为显式 opt-in（`--insecure-clr`），默认走 SCP。
4. 轮换所有真实卡片用过的密钥。

> **本次处理**：已删除 `CardConfig` / `GpExecutor` 中的默认密钥；
> `GpExecutor` 在密钥缺失时抛出明确异常，并在日志里把 `--key-*` 打码。
> `--mode CLR` 仍然保留（需要真卡回归后再改默认值）。

---

### S-06 许可证分层缺失

**现状**：

- 根 `LICENSE` = Mulan PSL v2
- `passportapplet/` = JMRTD Applet，LGPL-2.1+（源码头部），目录内另有 LGPL-3.0 文本
- 依赖：JMRTD（LGPL-2.1）、BouncyCastle（MIT）、scuba（LGPL）、GlobalPlatformPro（LGPL-3.0）、picocli（Apache-2.0）、Jackson（Apache-2.0）、Thumbnailator（MIT）
- 73 个 Java 文件中只有 28 个带版权头
- `target/passport-tool-jar-with-dependencies.jar` 把上述依赖全部打进去，却没有 NOTICE、没有源码获取说明

**风险**：LGPL 合规瑕疵；一旦有贡献者提交代码，版权归属不清。

**修复**：

1. 根 `NOTICE` 列出每个第三方组件、版本、许可证、项目地址。
2. `passportapplet/` 保留 LGPL 头与 `LICENSE`，README 说明“该子目录独立采用 LGPL-2.1+”。
3. 给 `src/**/*.java` 补 SPDX 头（可用 `license-maven-plugin`）。
4. 发布 uber-jar 时同时提供依赖源码或“书面 offer”，或改为发布 `jar + lib/` 而非 fat jar。

---

## 二、P1：功能正确性

### C-01 `lds gen --dg1` 生成非法 DG1（已修复）

**位置**：`LdsGenCommand.java:169-174`

```java
String content = new String(Files.readAllBytes(txtPath)).trim().replaceAll("\\s+", "");
byte[] data = content.getBytes(StandardCharsets.US_ASCII);
Files.write(binPath, data);
```

**实测**：输入 30 字符 MRZ，输出 30 字节 `43 53 43 41 ...`；而仓库里能用的 `release/dg1.bin` 是 95 字节 `61 5D 5F 1F ...`（DG1 TLV = `0x61` + `0x5F1F` + MRZ）。

**影响**：按命令生成的卡，EF.DG1 里是裸 MRZ，读卡器解析失败；SOD 哈希也与预期不符。

**修复**：

```java
// 需要完整 MRZ（88/90 字符），30 字符 BAC 串无法构造 DG1
byte[] dg1 = DG1Builder.buildFromRawMrz(content);
Files.write(binPath, dg1);
```

同时修 C-06，并在输入不足 88 字符时给出明确错误，而不是写出垃圾数据。

> **本次处理**：`LdsGenCommand.generateDg1` 已改为调用 `DG1Builder.buildFromRawMrz`；
> 30 字符输入会抛出“需要完整 88/90 字符 MRZ”的错误；`Dg1BuilderTest` 覆盖 TLV 结构与
> JMRTD `DG1File` 解析。

---

### C-02 EF.COM 的 DG tag 映射错误（已修复）

**位置**：

- `EFCOMBuilder.java:112-119` 文件→tag 映射：`dg1.bin→0x60`、`dg2.bin→0x61`、`"dg5"→0x75`（实际 DG5 是 `0x65`）
- `EFCOMBuilder.java:146-156` `getDefaultTagList()` 写死 `0x60/0x61/0x75/...`，且 `generateFromDirectory()` 完全忽略 `scanDir` 参数
- `EFCOMInfo.java:31-42` 描述映射同样错位
- `LdsParseCommand.java:478-500` `tagToDgName` / `getTagFileName` 同样错位

**正确映射**：`0x61=DG1`、`0x75=DG2`、`0x63=DG3`、`0x76=DG4`、`0x65=DG5`、`0x6B=DG11`、`0x6C=DG12`、`0x6E=DG14`、`0x6F=DG15`、`0x77=SOD`；`0x60` 是 EF.COM 自身，**不应出现在 tag list 里**。

**实测**：`lds parse --efcom` 把 `0x60` 显示为 DG1、`0x61` 显示为 DG2、`0x75` 显示为未知。第三方读卡器目前“能读”不代表 EF.COM 内容正确。

**修复**：按上表统一一处常量（建议 `DGType` 提供 `getTag()`），Builder/Parser/展示全部引用它；`scanDirectoryForTags` 真正扫描目录；默认列表去掉 `0x60`。修完后重新生成 `ef.com.bin` 并写卡。

> **本次处理**：`DGType` 新增 `getLdsTag()` / `fromLdsTag()`；`EFCOMBuilder`、`EFCOMInfo`、
> `LdsParseCommand` 全部改用该映射；`generateFromDirectory` 真正扫描目录；`lds gen --efcom`
> 改为生成而不是复制资源。样本 `ef.com.bin` 已重新生成（26 字节：
> `60 18 ... 5C 06 61 75 6B 6C 6F 77`），`EfcomTest` 覆盖往返与 tag 断言。

---

### C-03 `putData()` 空实现却报成功

**位置**：`CardServiceImpl.java:237-269`

方法体只有注释和 `System.out.println("[CardService] PUT DATA completed.")`，没有任何 APDU。

**影响**：任何未来调用方都会以为 MRZ 已初始化；排查时会被误导。

**修复**：

```java
new APDUDispatch(channel).putData(
    APDUConstants.PUT_DATA_MRZ_TAG_P1,
    APDUConstants.PUT_DATA_MRZ_TAG_P2, mrzData);
```

或至少抛 `UnsupportedOperationException("use init ...")`，不要打印成功。

---

### C-04 AA 校验算法用错（已修复，2026-11-25 / 2026-12-14 实卡通过）

**位置**：`CardServiceImpl.java:340`

```java
Signature sig = Signature.getInstance("MD5withRSA");
```

**Applet 实际算法**（`passportapplet/.../PassportApplet.java:904-927`）：

1. 取 106 字节 0x00 作为 M1，后接 8 字节 challenge；
2. `shaDigest` 计算 SHA-1（20 字节）；
3. 组 `0x6A || M1 || H || 0xBC`，用 RSA 私钥做 **ISO 9796-2** 签名；
4. 返回 128 字节。

这是 SHA-1 + ISO 9796-2，既不是 MD5，也不是 JCA 的 `SHA1withRSA`（PKCS#1 v1.5）。因此 `aa do` 必然打印 `❌ Invalid`，与 SM 加密无关；旧文档把它归因于“SM 未加密”是误判。

**修复**：用 JMRTD 提供的能力，而不是自己拼：

```java
AAResult r = passportService.doAA(publicKey, "SHA1", "RSA", challenge);
// 用 Cipher RSA/ECB/NoPadding 解出明文，
// Util.recoverMessage(20, plaintext) 取 M1，
// 再比较 SHA1(M1 || challenge) 与明文中的 H。
```

或者直接调用 `org.jmrtd.Util.recoverMessage` 完成 ISO 9796-2 解析。

> **本次处理**：新增 `com.passport.util.AaVerifier`（RSA/ECB/NoPadding + `Util.recoverMessage`
> + SHA-1 比对）；`CardServiceImpl.doAA` 改为 `passportService.doAA(publicKey, "SHA1", "RSA", challenge)`
> 并调用该 verifier。`AaVerifierTest` 用 Applet 相同格式的离线签名向量验证正/反例。
> **真卡回归**：2026-11-25 通过；2026-11-26 连接层改动（`CardReset`）之后，2026-12-14 用
> `scripts/hw-regression.ps1` 复跑 `aa install` / `aa do` 再次通过（probe 判定 AA = Valid）。

---

### C-05 连接两次卡片，写卡绕过 Secure Messaging

**位置**：`CardServiceImpl.java:66-89`

```java
// 以下为 2026-11 评审时的旧写法；0.1.0-alpha 已把这段并入 CardServiceImpl
passportService = PassportCommon.createPassportService(terminal); // 内部 cardService.open()
PassportCommon.selectApplet(passportService);
PassportCommon.doBAC(passportService);
...
Card card = terminal.connect("*");     // 第二次连接
channel = card.getBasicChannel();      // 无 SM 的裸通道
```

后续 `writeDG()` 全部通过 `PassportServiceEnhanced(channel)` 发送 `00 D6` 明文 APDU。

**影响**：

- 只有自家 Applet（BAC 后不强制 SM）能接受，真实卡会返回 `6982`；
- 这正是 `init --with-aa` “状态冲突”的根因：`writeAll` 与 `aa install` 各自建连、各自 BAC，状态不共享。

**修复**：让 `CardService` 只持有一个 `PassportService`，写卡用 `passportService.getOutputStream(fid)`（JMRTD 会自动走 SM）；`close()` 时统一释放。不要在 `connectAndBAC()` 里再 `terminal.connect`。

---

### C-06 `DG1Builder.buildFromRawMrz` 会 NPE

**位置**：`DG1Builder.java:18-42`

```java
MrzParser parser = MrzParserFactory.getParser(rawMrz);
MrzComponents components = parser.getComponents();  // 没有调用 parser.parse(rawMrz)
...
td3Mrz = ((ChinaMrzParser) parser).toTD3();          // 30 字符时返回 null
```

**影响**：由 MRZ 生成 DG1 的路径不可用（NPE 或 null 写入）。

**修复**：先 `parser.parse(rawMrz)`；`toTD3()` 返回 null 时抛出“需要完整 88/90 字符 MRZ”的明确异常。

---

### C-07 TD3 拼装少一位，复合校验位写死 0

**位置**：`DG1Builder.java:109-118`

```java
String line2 = docNumber + computeCheckDigit(docNumber) + nationality +
    birthDate + computeCheckDigit(birthDate) + "<" +
    expiryDate + computeCheckDigit(expiryDate) +
    "<<<<<<<<<<<<<<" + "0";
```

TD3 第二行应为 44 字符：证件号(9)+校验(1)+国籍(3)+生日(6)+校验(1)+性别(1)+有效期(6)+校验(1)+个人号(14)+个人号校验(1)+复合校验(1)。当前：

- 只有 43 字符；
- 个人号校验位缺失；
- 复合校验位固定 `0`（应按 7-3-1 权重对 1-10、14-20、22-43 位计算）。

**影响**：即便 C-06 修好，生成的 DG1 也过不了 MRZ 校验。

**修复**：补个人号校验位，按 ICAO 9303 计算复合校验位；加单元测试对拍已知 MRZ。

---

### C-08 `validate` 是占位命令

**位置**：`PassportTool.java:152` 描述 `(placeholder)`；`ValidateCommand.java`；`SODParser` 只解析不验签。

**影响**：README/宣传如果写“validate 验证卡片”，属于不实陈述。真实 PA 需要证书链，测试卡场景做不到，但**至少**可以做：DG 哈希与 SOD 中哈希比对、SOD 签名用自带证书验签。

**修复**：实现“自签名校验”并明确输出 `PA: NOT APPLICABLE (self-signed test certificate)`；把命令描述从 placeholder 改掉。

---

### C-09 AA 密钥 1024 位，注释写 2048

**位置**：`KeyGenUtil.java:22-28`

```java
/** Generate RSA key pair (2048 bits). */
public static KeyPair generateKeyPair() throws Exception {
    keyGen.initialize(1024);   // 实际 1024
```

**影响**：与文档矛盾；现代读卡器/测试规范更倾向 2048。Applet 的 `KeyStore` 只支持 `LENGTH_RSA_1024`，改 2048 需要同步改 Applet 并重新验证。

**修复**：短期把注释改成 1024 并在 README 说明限制；长期升级 Applet 到 2048（需要重新编译 CAP、重测 AA）。

---

### C-10 SOD 从不验签；密钥加载优先级已修正

**位置**：`CertificateUtil.java:39-58`（资源 fallback）、`SODBuilder.java:67-73`、`SODParser`（无 `verify`）

**影响**：工具无法自检 SOD 是否正确；在没有项目 keys 时仍会回退到资源测试密钥。

**修复**：

- **本次已改**：`SODBuilder` 优先使用 `<workDir>/keys` 中的 `sod_private.der` / `sod_cert.der`，资源仅作为 fallback；
- **仍未做**：`validate` 增加“用 SOD 内证书验签 + 比对 DG 哈希”。

---

### C-11 `readAllDGs` 吞掉所有异常

**位置**：`CardServiceImpl.java:176-186`

```java
} catch (Exception e) {
    System.out.println("[CardService] Skip " + ... + ": " + e.getMessage());
}
```

**影响**：卡片接触不良、SM 失败、权限不足都表现为“跳过”，用户会以为文件不存在。

**修复**：区分“文件不存在（6A82）”与“其他错误”；后者应向上抛或标记为失败，最终汇总。

---

### C-12 GP 子进程可能永久阻塞，密钥进日志

**位置**：`GpExecutor.java:175-192`、`223-237`

先 `while ((line = reader.readLine()) != null)` 读到 EOF，再 `waitFor(30s)`。如果 gp.jar 卡住且不关闭 stdout，`readLine()` 会永久阻塞，30 秒超时永远不生效。

**修复**：用独立线程读输出 + `process.waitFor(timeout)`，超时后 `destroyForcibly()`；或 `inheritIO()` 并单独计时。密钥改为环境变量/文件传递，日志打码。

---

### C-13 DG2 文件大小 `short` 溢出

**位置**：`PassportServiceEnhanced.java:68-69`

```java
short size = (short) Math.max(data.length, dgType.getRecommendedSize());
fsManager.ensureFileExists(fid, size);
```

`data.length > 32767` 时强转成负数。人像 DG2 很容易超过 32 KB。

**修复**：`size` 用 `int`，`createEF` 内部做上限校验；或按卡片实际可用空间申请。

---

### C-14 `init --all` 的 PUT DATA 走 GP，状态与后续 BAC 不共享

**位置**：`InitCommand.java:230-248`

PUT DATA 通过 `GpExecutor.execute("--apdu", ...)` 另起 Java 进程发送，随后 `CardServiceImpl` 重新连接并 BAC。两次连接之间卡片状态、SM 状态都不共享。

**影响**：在部分读卡器/卡片上表现为 `6982` 或 PUT DATA “看似成功但未生效”。

**修复**：PUT DATA 放在同一个 `PassportService` 会话里，BAC 之前发送；失败必须中止，而不是 `Warning: ... continuing`。

---

### C-15 `lds gen --sod` 忽略 `keygen --sod` 生成的密钥（已修复）

**位置**（修复前）：

- `SODBuilder.java:67-73` 调用 `CertificateUtil.getSelfSignedKeyAndCert()`
- `CertificateUtil.java:39-58` 该方法只从 **classpath 资源** `/keys/sod_private.der` 加载，或在内存里临时生成，从不读取 `release/keys/`
- `KeyGenCommand.generateSOD()` 却把新密钥写到 `release/keys/`

**实测（修复前）**：在无内置密钥的公开构建中，连续执行两次 `lds gen --sod`，生成的 `sod.bin` 哈希不同，证书序列号分别为 `1795584098530` / `1795584102120` —— 每次都是新的临时密钥。

**影响（修复前）**：

- `keygen --sod` 形同虚设；
- 每次重新生成 SOD 都会换证书，已写卡的 DG15/AA 与 SOD 证书不再对应同一套密钥材料（SOD 本身仍自洽，但无法稳定复现）；
- 公开构建中更隐蔽：因为移除了资源密钥，问题从“永远用旧固定密钥”变成“每次都换密钥”。

**修复：**

```java
// CertificateUtil 增加 keysDir 重载：优先读取 <workDir>/keys/sod_private.der + sod_cert.der
public static KeyAndCertificate getSelfSignedKeyAndCert(Path keysDir)
// SODBuilder.buildToFile(..., Path keysDir)
// LdsGenCommand 传入 ctx.getKeysDir()
```

> **本次处理**：已实现上述重载并把 `LdsGenCommand` 接到项目 keys 目录；
> 随后用 `keygen --sod` 生成 TEST 证书、重新生成 `src/main/resources/quickstart/release/sod.bin`。
> 实测连续两次 `lds gen --sod` 输出一致：
> `2cea706c7f8e57079ec43e4e5c32c29a81e0452cc58da7a83b7b089da26e3e43`。
> 仍需补一个 JUnit 回归测试（见“下一步”）。

---

## 三、P2：工程质量

| 编号 | 问题 | 位置/证据 | 建议 |
|---|---|---|---|
| E-01 | `mvn test` 跑 0 个用例 | 3 个 `Test*.java` 都是 `main()` | 引入 JUnit 5，先覆盖 TLV、MRZ 校验位、EF.COM 往返、DG2 解析 |
| E-02 | 新旧两套 CLI 并存 | `PassportCLI.java` 1626 行 + picocli 命令层 | **已解决（0.1.0-alpha）**：旧入口删除，只迁回 `init --with-com` |
| E-03 | 异常处理退化 | 190 处 `throws Exception`、123 处 `System.exit`、25 处 `printStackTrace` | 定义 `PassportException`，命令层统一捕获、返回退出码 |
| E-04 | 无日志框架 | 823 处 `System.out`、215 处 `System.err` | SLF4J + Logback，`--verbose/--quiet` 控制级别 |
| E-05 | 配置读取依赖 CWD，单例不可测 | `CardConfig.java:75`、`ProjectContext` 单例 | 显式传入 `Path`，构造函数注入；配置缺失时报错 |
| E-06 | 许可证头缺失 | 28/73 | `license-maven-plugin` 批量补 SPDX |
| E-07 | 仓库卫生 | 无 `.gitignore`、`target/` 74 MB、`.idea/`、`*.bak`、`*.1` | 使用导出脚本 + `.gitignore` |
| E-08 | 8 个 `release*` 重复目录、3 个 ZIP | 120 MB / 536 文件 | 只保留一个模板，其余归档到仓库外 |
| E-09 | Windows 控制台中文乱码 | `lds parse --dg11` 输出 `֤������` | 启动时设置 `-Dfile.encoding=UTF-8`，或输出前转码；README 说明 |
| E-10 | `generateKeyPair` 注释与实现不符、`generateAll1` 与 `generateAll` 重复 | `KeyGenUtil.java:22-28,83-132` | 删重复方法，注释对齐 |
| E-11 | GP 密钥默认值在 3 处重复 | `CardConfig`、`GpExecutor`、`gp.bat` | 单一来源，缺失即报错 |
| E-12 | `docs/` 混入 AI 生成脚本与营销稿 | `create_*.ps1`、`*评价报告.txt` | 公开仓库只保留设计/验证文档，生成脚本移到 `tools/` 或删除 |

---

## 四、建议的修复顺序

1. **S-01/S-02/S-03/S-04**（合规红线，1–2 天）
2. **C-05/C-14**（连接与状态机，影响所有写卡路径，2–3 天）
3. **C-01/C-02/C-06/C-07**（LDS 数据正确性，1–2 天，配单元测试）
4. **C-03/C-04/C-08**（诚实性：不再假装成功、AA 校验、validate）
5. **E-01/E-03/E-04**（测试与可维护性，持续）
6. 其余 P2 按贡献者兴趣推进

---

## 五、可直接验证的证据

```powershell
# 1. 构建通过，但测试为 0
mvn -B -DskipTests package
mvn -B test

# 2. 复现 lds gen --dg1 输出裸 MRZ
mkdir tmp; cd tmp
'CSCA32732010<2901178<8108038<2' | Set-Content release\dg1.txt -Encoding ascii
java -jar passport-tool-jar-with-dependencies.jar lds gen --dg1
Format-Hex release\dg1.bin        # 43 53 43 41 ... 而不是 61 5D 5F 1F ...

# 3. 复现 EF.COM tag 描述错位
java -jar ... lds parse --efcom   # 0x60 显示成 DG1，0x75 显示成未知

# 4. 确认 Applet 的 AA 算法
Select-String passportapplet\src\sos\passportapplet\PassportApplet.java -Pattern 'shaDigest|0xbc|0x6a'
```
