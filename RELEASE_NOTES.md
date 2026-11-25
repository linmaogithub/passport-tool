# passport-tool v0.1.0-alpha

发布日期：2026-11-26
状态：**alpha**（核心流程可用，仍有已知问题）

> FOR TESTING AND EDUCATION ONLY — 仅用于授权的测试卡，详见 [DISCLAIMER.md](DISCLAIMER.md)。

## 这个版本做了什么

- 完整的测试卡个人化流程：`applet install` 装 Applet → `init` 写 DG（PUT DATA/BAC/DG1/2/11/12/15/SOD/EF.COM）→ 装 AA
- **安装/删除 Applet 与写数据已拆开**：`applet install | delete | status`；
  重复个人化只需要再跑 `init`，不用删 Applet
- 每条命令前后自动给卡断电复位，连续执行不用拔插卡；
  修复上一条命令的 BAC 认证态残留导致下一条命令 GET CHALLENGE 返回 `0x6982`
- 中国证件 MRZ（CS/CD/CT/CR/CF，30/90 字符）
- **DG1 支持两种真实布局**：88 字符 TD3（护照）与 90 字符 TD1 / 中国 CS·CD，按输入原样封装，不再把 90 改写成 88
- 自签名 SOD；`keygen --sod` 与 `lds gen --sod` 使用同一套项目密钥，结果可复现
- `quick-starter` 自带完整测试数据包（DG、EF.COM、SOD、MRZ、人像、测试密钥、CAP），第一次接触也能先 `lds parse` 看结构
- `init --with-com`：可把 `0x60` 也列进 EF.COM 的 tag 列表（部分真实证件如此），默认不列
- `scripts/probe.ps1`：用第三方读卡器跑一遍并对结果做 19 条断言，支持 `-Replay` 离线回放
- 10 个 JUnit 5 用例：DG1 TLV（含 90 字符保持）、EF.COM、AA ISO 9796-2、SOD、MRZ
- 分层许可证说明、Applet 上游 diff/补丁、验证记录

## 本次修复

- C-01：`lds gen --dg1` 输出合法 DG1 TLV，不再写裸 MRZ
- C-02：EF.COM tag 映射修正（`0x61/0x75/0x6B/0x6C/0x6F/0x77`）；tag 列表按“卡上实际存在的 DG + SOD”生成
- **EF.COM 与写卡路径统一**：样例目录、`init` 写卡、打包资源三者一致；实卡复验 `CrossCheckDatagroups_COM_SOD` 由 Suspicious 变为 **Valid**
- C-04：AA 校验改为 SHA-1 + ISO 9796-2（`AaVerifier`）；离线向量、2026-11-25 与 2026-12-14
  实卡 `aa do` 均通过（连接层改动后已复跑，见「验证状态」）
- C-06/C-07：DG1Builder 的 MRZ 解析、TD3 长度/复合校验位
- C-15：`lds gen --sod` 使用项目 `keys/`，同一密钥下 SOD 可复现

## 破坏性变更

- 移除隐藏的旧 CLI 入口（`PassportCLI` / `cli` 命令），命令全部由 picocli 命令层提供。
  该入口从未出现在帮助里，0.1.0-alpha 是本项目首个公开版本，因此没有迁移负担。
- `PassportCommon` 并入 `CardServiceImpl`（`CardService` 新增 `setBacParams`），同时删除 4 个无引用的旧类。

## 开发方式

本项目的部分代码、测试和文档在 AI 对话辅助下起草；项目方向、硬件验证、取舍与最终测试由维护者负责。
所有合并前都经过 `mvn verify`，涉及卡片行为的改动需要真卡回归。详见 [DEVELOPMENT.md](DEVELOPMENT.md)。

## 验证状态

- **2026-11-25 实卡复验**：同一张 J3R180 测试卡，DESKO 读卡器 + DESKO `ePassApi2TestTool`（第三方实现）读取，
  `scripts/probe.ps1` 结果 **19/19 PASS**，23 条校验全部 Valid、无任何 Suspicious。
- **2026-11-26 实卡复验**：同一张 J3R180，验证“重复个人化不必重装 Applet”。
  `applet install` → `init --all` → 不拔插卡连续再 `init` / `read --all` 全部成功，
  7 个 DG 回读与写入源文件逐字节一致；修复点是每条命令前后给卡断电复位（`CardReset`）。
  详见 [docs/VALIDATION.md](docs/VALIDATION.md) 第 6 节。
- 2026-08 的作者验证记录见 [docs/VALIDATION.md](docs/VALIDATION.md)。
- CI：`mvn -B verify`（10 个 JUnit 用例）。
- **未完成**：独立第三方复现（欢迎按 VALIDATION.md 的模板 PR）。

## 已知问题

- C-03：`CardService.putData()` 仍是空实现；`init` 实际通过 GP 发送 PUT DATA
- C-05：写卡走无 Secure Messaging 的第二通道，仅适用于本项目 Applet；真实卡会 6982
- C-08：`validate` 仍是占位，不做 SOD 验签
- 未做 DG3/DG4、PACE、EAC；PA 因自签名证书预期失败
- AA 密钥 1024 位（Applet 限制）

## 运行

```bash
mvn -B -DskipTests package
mkdir my-testcard && cd my-testcard
java -jar ../passport-tool/target/passport-tool-jar-with-dependencies.jar quick-starter
java -jar ... lds parse --sod
```

`init` 前需要在 `passport-tool.json` 的 `cardKeys` 填入 GP 密钥。

验收（需要读卡器）：

```powershell
.\scripts\probe.ps1 -Secret "<MRZ>"
```

## 许可证

- 主程序：Mulan PSL v2
- `passportapplet/`：LGPL-2.1-or-later
- 第三方：见 [NOTICE](NOTICE) 与 [docs/LICENSING.zh-CN.md](docs/LICENSING.zh-CN.md)

## 校验和

发布资产（`passport-tool.jar`、`passport-tool-jar-with-dependencies.jar`）的 SHA-256
见 release assets 中的 `SHA256SUMS.txt`。
