# 贡献指南 / Contributing

感谢你愿意改进 passport-tool。请先读 [DISCLAIMER.md](DISCLAIMER.md) 与 [SECURITY.md](SECURITY.md)。

## 绝对不要提交的内容

- 真实证件、真实 MRZ、BAC、人像照片、读卡器日志中的个人信息
- 任何真实卡私钥（`*_private.der`、`*.pem`、`*.p12`、`*.jks`）；
  `src/main/resources/keys/` 下的公开测试密钥除外（新增/替换需在 `keys/README.md` 说明）
- 真实卡片的 GP 密钥
- `release*/`、`target/`、`*.zip`、`*.docx`、`*.pdf`

`.gitignore` 已覆盖大部分，但 **不要依赖它**。提交前运行：

```powershell
.\scripts\prepare-public-release.ps1 -Destination .\dist\check -Force
```

或至少 `git status` 逐项检查。

## 开发环境

- JDK 17
- Maven 3.9+
- Windows 10/11（主开发环境）
- 可选：PC/SC 读卡器 + JavaCard 测试卡

```bash
mvn -B -DskipTests package
mvn -B test
```

> 当前 `mvn test` 为 0 个用例。新增功能请**同时新增 JUnit 5 测试**；
> 涉及卡片的测试请用接口 mock 或 `jcardsim`，不要依赖真实硬件。

## 代码风格

- Java 17，4 空格缩进，UTF-8
- 新增/修改的类补 SPDX 头：
  ```java
  /*
   * SPDX-License-Identifier: MulanPSL-2.0
   * Copyright (c) 2026 <your name>
   */
  ```
- 不要新增 `throws Exception`；使用具体异常（`CardServiceException`、`IllegalArgumentException` 等）
- 命令层不要直接 `System.exit`；抛出异常，由 `PassportTool` 统一转成退出码
- 不要新增 `System.out`；使用 SLF4J（迁移中）
- 公共方法补 Javadoc（英文或中文均可，保持一致）

`passportapplet/` 是 LGPL-2.1+ 的独立子项目，修改时保留原版权头，并在提交信息中说明改动。

## 提交信息

采用 Conventional Commits：

```
feat(lds): generate valid DG1 TLV from full MRZ
fix(efcom): correct DG tag mapping
docs(readme): clarify PA limitations
test(mrz): add check-digit cases
```

## Pull Request

1. Fork，从 `main` 建分支（`feat/...`、`fix/...`）
2. 一个 PR 只做一件事
3. 描述中写清：动机、改动、如何验证、是否影响现有卡片数据
4. 涉及数据格式变更时，附新旧 `hexdump` 对比
5. 通过 CI（`mvn -B verify`）后再请求 review

## 贡献许可

除非你明确声明，否则你提交的贡献按 **Mulan PSL v2** 授权；
`passportapplet/` 下的贡献按 **LGPL-2.1+** 授权。
提交即表示你确认有权做出该授权。

## 好的第一个 issue

- 给 `DG1Builder` 补 ICAO 9303 校验位并加测试
- 修正 EF.COM tag 映射（见代码审查 C-02）
- 把 3 个 `Test*.java` 改成 JUnit 5
- 用 SLF4J 替换一个命令类的 `System.out`
- 补充 `docs/VALIDATION.md` 的读卡器型号与日志脱敏模板
