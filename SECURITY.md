# 安全策略 / Security Policy

## 支持范围

| 版本 | 支持 |
|---|---|
| `0.1.x`（alpha） | 安全修复与严重缺陷修复 |
| 更早的快照/个人分支 | 不支持 |

本项目是**测试卡工具**，不是生产身份认证组件。以下“设计边界”不属于漏洞：

- SOD 使用自签名证书，Passive Authentication 预期失败；
- 示例密钥是公开测试密钥；
- 写卡依赖本项目 Applet 的非 SM 通道；
- 不提供 PACE/EAC。

## 报告漏洞

**请不要在公开 issue 中描述未修复的安全问题或附带任何真实证件数据。**

优先使用 GitHub 的 *Private vulnerability reporting*（仓库 → Security → Report a vulnerability）。
若不可用，请发邮件至：`linmao_tkhy@163.com`。

报告时请包含：

1. 受影响的版本/commit；
2. 复现步骤（使用**虚构**数据，或说明为什么必须用真实数据）；
3. 影响评估（能读到什么、能写到什么、是否需要物理接触卡片）；
4. 建议的修复（可选）。

我们会在 7 天内确认收到，并在修复后致谢（如果你愿意）。

## 密钥泄露处置

如果你怀疑 GP 密钥、AA 私钥或 SOD 私钥泄露：

1. **立即**停止使用对应卡片/工作区；
2. 轮换 GP 密钥（`gp --key-enc/...` 或 `passport-tool.json`）；
3. 重新执行 `keygen --aa` / `keygen --sod`，重新写 DG15/SOD；
4. 检查是否曾把 `key.txt`、`passport-tool.json`、`release/keys/`、日志或截图提交到任何仓库/聊天工具；
5. 如已公开，按泄露处理，不要只做 `git rm`。

## 数据保护

- 本仓库**不接受**包含真实证件、真实 MRZ、BAC、人像或读卡器日志的 issue/PR。
- 复现问题时请使用 `TEST SUBJECT` / `E00000000` / 生成头像等虚构数据。
- 维护者有权直接删除包含个人信息的评论与附件。

## 供应链

- 依赖通过 Maven 固定版本；新增依赖需在 PR 中说明用途与许可证。
- 发布构建应可复现，并在 release note 中附 SHA-256。
- `src/main/resources/tools/gp.jar` 是上游 GlobalPlatformPro 的二进制，更新时需同步更新 [NOTICE](NOTICE)。
