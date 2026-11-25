# 开源发布检查清单

> 用法：复制到 release issue 或 PR 描述里逐项勾选。任何一项 P0 未完成都不要公开推送。
> 配套：[评估报告](OPEN-SOURCE-ASSESSMENT.zh-CN.md) · [代码审查](CODE-REVIEW.zh-CN.md)

## A. 数据与隐私（P0，全部必须）

- [ ] 仓库根目录不存在 `chuanwenhao*` / `liweishen` / `ZLS` / `LAS` / `release*` 目录
- [ ] 根目录不存在 `*.zip`、`*.docx`、`*.pdf`、`docs/print/`、真人照片
- [ ] 根目录不存在 `MRZ.txt`、`bac.txt`、`read_*.bin`、`read_*.jpg`、`dg_hashes.txt` 等派生数据
- [ ] 用 `git ls-files` 逐项检查过，而不是只看 `git status`
- [ ] `src/main/resources/**` 的示例数据来自公开样本，且不含真人个人信息；文件内标注 `TEST DATA`
- [ ] 曾经推送过的仓库：评估是否需要清理历史 / 删除远端 / 作废泄露数据

## B. 密钥与证书（P0）

- [ ] 根目录工作区与 `release*/` 中不存在私钥
- [ ] `src/main/resources/keys/` 只含公开测试密钥，并有 `PUBLIC TEST KEY — NO SECURITY VALUE` 说明
- [ ] 测试密钥的 SHA-256 指纹已记录在 `docs/VALIDATION.md` 或 keys README
- [ ] `CertificateUtil` 生成的证书 Subject 明确写 `TEST ONLY`，不含任何国家机构名称
- [ ] 旧的 `sod_cert.der` / `sod_private.der` 已替换为 TEST 证书；样本 `sod.bin` 已重新生成
- [ ] GP 密钥不再硬编码/打印；真实卡密钥已轮换，且未入库
- [ ] `gp.bat`、`docs/key.txt`、`gp/cmd.txt` 中的明文密钥已删除或替换为占位符

## C. Applet 与许可证（P0）

- [ ] `passportapplet/` 中 `Evil*` 的来源、“未注册”状态已在 `docs/APPLET-DIFF.zh-CN.md` 说明
- [ ] CAP 已随 `src/main/resources/applet/` 发布，SHA-256 与 APPLET-DIFF 记录一致
- [ ] `passportapplet/patches/` 与 CAP 的修改一致（`git apply --check` 通过）
- [ ] 根 `LICENSE` = Mulan PSL v2；`passportapplet/` = LGPL-2.1-or-later，两者均在
- [ ] `NOTICE` 列出 JMRTD / BC / SCUBA / picocli / Jackson / Thumbnailator / GP
- [ ] `docs/LICENSING.zh-CN.md` 已随仓库发布，说明“分层许可证”与 CAP/fat jar 义务
- [ ] 发布 fat jar 时附 LGPL 源码获取方式，不只发 uber-jar
- [ ] 新增/修改的 Java 文件带 SPDX 头（主程序 Mulan，Applet LGPL）

## D. 代码与测试（P1）

- [ ] `mvn -B -DskipTests package` 通过
- [ ] `mvn -B verify` 通过，且测试数 > 0
- [ ] C-01 `lds gen --dg1` 输出合法 TLV（用 `Format-Hex` 验证首字节 `61`）
- [ ] C-02 EF.COM tag 映射修正，`lds parse --efcom` 显示正确
- [ ] C-03 `putData()` 不再空实现
- [ ] C-04 `aa do` 用 SHA-1 + ISO 9796-2 校验
- [ ] C-05 写卡走 SM 通道（或明确文档化为 Applet 专用）
- [ ] C-15 两次 `lds gen --sod` 输出一致（使用同一套 keys）
- [ ] `validate` 不再是 placeholder（或从命令列表/README 中移除）
- [ ] 新增 `CardService` 的单元测试（mock）与 LDS 纯逻辑测试

## E. 文档与仓库（P1）

- [ ] `README.md` 的能力矩阵与代码一致，不写“PA/validate 可用”
- [ ] `README.md` 快速开始能用完整样例跑通 `lds parse`，并说明 `init` 前要配置 GP 密钥
- [ ] `passport-tool.json` 默认 reader 为空/自动探测，不含 `DESKO` 等具体型号
- [ ] 测试数据包（keys/CAP/sod）随仓库发布，`keys/README.md` 有指纹与 `PUBLIC TEST KEY` 警告
- [ ] `DISCLAIMER.md`、`SECURITY.md`、`CONTRIBUTING.md`、`CHANGELOG.md`、`NOTICE` 齐全
- [ ] `docs/VALIDATION.md` 记录读卡器型号、软件版本、日期、脱敏日志
- [ ] `.gitignore` 生效：`git status` 中无 `target/`、`.idea/`、`release*/`
- [ ] `target/`、`dependency-reduced-pom.xml`、`build.log` 不在版本库
- [ ] 仓库 Settings：关闭 wiki/projects（可选）、开启 private vulnerability reporting
- [ ] Issue 模板含“禁止上传真实证件”提示
- [ ] `SECURITY.md` 的联系邮箱已替换为真实地址
- [ ] 全仓库搜索并替换 `OWNER`（README badge、issue 模板、SECURITY 链接）
- [ ] 版本号/许可证头/CHANGELOG 链接指向正确的仓库地址

## F. 构建与发布（P1）

- [ ] CI 在 Ubuntu + Windows 均通过（本地 `mvn verify` 已通过；远端 CI 待首次 push）
- [x] 版本号改为 `0.1.0-alpha`（`pom.xml` + `--version` 已验证）
- [x] 已创建 annotated tag `v0.1.0-alpha`（如需签名，改用 `git tag -s`）
- [x] `RELEASE_NOTES.md` 写明 alpha 边界、已知问题、验证状态
- [x] release assets 附 `SHA256SUMS.txt`
- [x] 不使用 `latest` 等浮动标签

## G. 发布后（持续）

- [ ] 监控 issue 中是否出现个人信息，发现即删除并提醒
- [ ] 收集读卡器型号/失败日志，更新 `VALIDATION.md`
- [ ] 按 [评估报告](OPEN-SOURCE-ASSESSMENT.zh-CN.md) 的阶段 2 推进 P1 修复
- [ ] 每季度检查依赖 CVE 与许可证变更

---

## 一键检查命令

```powershell
# 1. 导出 + 扫描（默认遇到 blocker 会失败）
.\scripts\prepare-public-release.ps1 -Destination .\dist\passport-tool-public -Force

# 2. 看报告
Get-Content .\dist\passport-tool-public-scan.txt

# 3. 在导出目录初始化仓库
cd .\dist\passport-tool-public
git init
git add .
git status --short
git ls-files | Select-String -Pattern 'release|MRZ|\.der$|\.zip$|\.docx$'
```
