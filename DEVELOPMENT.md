# 开发与维护说明

> 这份文档写给未来的你、以及未来可能继续协助你的 AI/贡献者。
> 目标：让项目从“个人实验室”变成一个能持续维护的仓库。

## 1. AI 使用说明（建议公开）

本项目的代码、测试和文档**在 AI 网页对话辅助下完成**。具体取舍是：

- 项目方向、硬件验证、卡上行为、最终取舍由维护者负责；
- AI 参与起草代码、测试、文档、排查思路；
- 所有合并前的代码都要经过 `mvn verify`；涉及卡片行为的改动还要真卡回归；
- AI 生成的内容**可能过时或错误**，以代码、测试和硬件验证为准，不以 AI 的表述为准；
- 仓库里出现的旧 `docs/Passport Tool 开源项目评价报告.txt` 是 AI 生成稿，已加说明，不进入公开仓库。

建议在 README 或 Release note 保留一句简短披露，例如：

> Parts of this project were drafted with AI assistance and reviewed/tested by the maintainer.

**不需要**写成“全部由 AI 生成”，也不需要隐藏。诚实披露 + 测试证据，比“声称纯手工”更可信。

> 注意：不同国家/雇主对 AI 辅助代码的版权、合规要求不同；如果用于公司项目，先确认公司政策。本文不是法律意见。

## 2. 为什么公开

公开的主要目的不是“宣传”，而是：

1. 把旧工作区里散落的 `release*/`、个人资料、临时脚本清理掉；
2. 建立一个**唯一可维护的仓库**，以后只在这里改；
3. 用 Issue/CHANGELOG/测试把“我记得”变成“仓库记得”；
4. 让代码量、技术债、已知问题可见，避免越写越不敢动。

旧工作区请保留为离线归档，**不要再往里加功能**，也不要把它推到远程。

## 3. 代码地图（先看这些）

| 位置 | 作用 |
|---|---|
| `PassportTool.java` | picocli 入口；命令注册、版本、免责声明 |
| `service/CardServiceImpl.java` | 连接读卡器、BAC、读写 DG、AA；**连接状态机是当前最大技术债** |
| `CardServiceImpl.java` | 读卡器选择、SCUBA/JMRTD 会话、BAC、DG 读写（原 `PassportCommon` 已并入，并新增 `setBacParams`） |
| `enhanced/` | APDU 常量/分发、文件系统、写入选项 |
| `lds/parser` / `lds/builder` | DG1/2/11/12/15、SOD、EF.COM 的编解码 |
| `lds/mrz` | 中国 30/90 字符 MRZ 解析、TD3 转换 |
| `ProjectContext` / `config/CardConfig` | 工作目录、keys、GP 密钥、reader 配置 |
| `gp/GpExecutor` | 调 GlobalPlatformPro 子进程（安装/删除 Applet） |
| `CertificateUtil` / `AaVerifier` / `SODBuilder` | 自签名测试证书、AA 验签、SOD 生成 |
| `passportapplet/` | JMRTD 参考 Applet 的修改版（LGPL，独立子项目） |

数据流：

```
quick-starter → release/（DG、EF.COM、SOD、MRZ、keys）
                     │
        lds gen/parse │  read/write/init
                     ▼
              CardServiceImpl → JMRTD PassportService → 读卡器 → 测试卡
                     │
                GpExecutor → gp.jar → 安装/删除 Applet
```

## 4. 当前技术债（按优先级）

1. **C-05 连接状态机**：`connectAndBAC()` 打开两次连接，写卡走无 SM 通道。这是“只在本项目 Applet 上能用”的根因，也是 `init --with-aa` 状态冲突的来源。优先级最高。
2. **C-03 `putData()` 空实现**：要么实现，要么抛异常；不要打印成功。
3. **C-08 `validate` 占位**：至少做 SOD 验签 + DG 哈希比对；PA 明确写“不适用”。
4. ~~**旧入口 `PassportCLI`（1626 行）**：与 picocli 并存，迟早要删；先用 `@Deprecated` 标注，再分命令迁移。~~ 已在 0.1.0-alpha 移除：`PassportCLI.java` 与隐藏的 `cli` 命令一并删除，只保留 `init --with-com` 这唯一一个旧参数。
5. **日志/异常**：`System.out`、`throws Exception`、`System.exit` 遍布命令层；引入 SLF4J 和统一异常是长期收益最大的重构。
6. **测试**：目前 10 个 JUnit 用例（5 个测试类）；优先补 CardService mock、TLV 边界、DG2/JPEG2000、SOD 验签。

## 5. 发布后的维护节奏

- 一个 PR 只做一件事；不要把“清理 + 重构 + 新功能”混在一个提交里；
- 先在 Issue 里写清楚“为什么”，再改代码；
- 每次 release 更新 `CHANGELOG.md`，tag 用 `vX.Y.Z`；
- 已知问题不要藏着，写进 README/Release note；
- 每季度检查依赖 CVE 与许可证。

## 6. 给未来 AI 助手的规则

如果继续用 AI 辅助，请把下面几条放在最前面：

1. **不要**把真实证件、MRZ、BAC、人像、私钥贴进对话或提交；
2. 改代码后必须跑 `mvn verify`；涉及卡片必须提醒真卡回归；
3. 生成文档时标注“AI 生成/待核实”，不要把营销式断言写进 README；
4. 上传代码前必须提醒维护者运行 `scripts/pre-push-check.ps1` 和 `docs/UPLOAD-CHECKLIST.md`；
5. 只在 `dist/passport-tool-public`（或未来的正式仓库）里提交，**不要在旧工作区 `git init`**。
