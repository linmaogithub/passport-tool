# Changelog

格式参考 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/)，
版本号遵循 [Semantic Versioning](https://semver.org/lang/zh-CN/)。

## [Unreleased]

### Added

- `docs/PERF-COMPARISON.zh-CN.md`：模拟卡与三张真卡的读取性能对比
  （DG2 同为 20,591 B 的推算、每次 SM 读与固定开销拆解、人像大小预算）

### Changed

- **Applet 性能**：默认加密模式由 `CREF_MODE` 改为 `PERFECTWORLD_MODE`
  （`Cipher.ALG_DES_CBC_NOPAD` + 原生 3DES retail MAC），并去掉 EAC 用的 EC 密钥分配
  （J3R180 会报 `NO_SUCH_ALGORITHM`，导致安装失败 0x6F03）。同一张卡、同一套命令：
  整卡读取 5687 ms → 2377 ms（DESKO Penta，T=1）；只读 DG1 的固定开销 1006 ms → 579 ms

## [0.1.0-alpha] — 2026-11-26

首个公开预览版。核心个人化流程可用，但仍有已知问题；请在测试卡上使用。

### Added

- `applet install | delete | status`：把 Applet 的安装/删除从 `init` 拆出来，
  重复个人化不再需要先删 Applet
- 每条命令开始与结束时给卡片断电复位（`CardReset`），无需手动拔插卡；
  修复上一条命令的 BAC 认证态残留导致下一条命令 GET CHALLENGE 返回 0x6982
- ePassport 测试卡个人化：安装 Applet、PUT DATA 初始化 MRZ、BAC、写 DG1/2/11/12/15/SOD/EF.COM
- 读取与解析上述 DG，生成 `read_*` 与 `*_report.txt`
- 中国证件 MRZ 解析（CS/CD/CT/CR/CF，30/90 字符）
- AA 私钥安装（`aa install`）与 DG15 生成
- 自签名 SOD 生成；`lds gen --sod` 使用项目 `keys/`，同一密钥下可复现
- EF.COM 生成/解析（tag 映射集中到 `DGType`）
- `quick-starter` / `sync` 项目工作区，自带完整测试数据包（DG、EF.COM、SOD、MRZ、人像、测试密钥、CAP）
- GlobalPlatformPro 透传（`gp`）、`keygen`、`mrz`、`hexbin`、`dumpbin`、`hash`
- JUnit 5 测试：DG1 TLV、EF.COM 往返、AA ISO 9796-2、SOD、MRZ（10 个用例）
- `README.md`、`DISCLAIMER.md`、`SECURITY.md`、`CONTRIBUTING.md`、`NOTICE`
- `docs/LICENSING.zh-CN.md`：主程序 Mulan / Applet LGPL / 第三方依赖的分层许可证与分发义务
- `docs/APPLET-DIFF.zh-CN.md` + `passportapplet/patches/`：Applet 与上游 JMRTD 的差异与复现补丁
- `docs/VALIDATION.md`：作者验证记录（2026-08）与第三方复现模板
- `docs/OPEN-SOURCE-ASSESSMENT.zh-CN.md`、`docs/CODE-REVIEW.zh-CN.md`、`docs/RELEASE-CHECKLIST.zh-CN.md`
- `.gitignore` / `.gitattributes`、GitHub Actions 构建工作流、Issue/PR 模板
- `scripts/prepare-public-release.ps1`：白名单导出 + 敏感文件扫描 + SHA-256 清单
- `scripts/probe.ps1`：用参考读卡器跑一遍并对结果做断言（19 条），支持 `-Replay` 离线回放

### Changed

- 版本号从 `1.2-SNAPSHOT` 改为 `0.1.0-alpha`
- `CertificateUtil.generateSelfSigned()` 的证书 Subject 改为
  `CN=TEST ONLY - Passport Test CA 001, OU=Test Card, O=Not a real authority, C=XX`，
  不再使用任何国家机构名称；`sod_cert.der` / `sod_private.der` / 样本 `sod.bin` 已用新证书重新生成
- GP 密钥不再提供内置默认值；未配置 `cardKeys` 时 `gp`/`init` 会明确报错
  （**升级提示**：把原来写死在源码里的密钥填进 `passport-tool.json` 的 `cardKeys`）
- 读卡器不再内置 `DESKO` 默认值；`quick-starter` 自动探测，未探测到则留空
- `GpExecutor` 打印命令行时对 `--key-enc/--key-mac/--key-dek` 打码
- 公开仓库携带完整测试数据包（公开测试密钥、CAP、样本 SOD），并标注 `PUBLIC TEST KEY — NO SECURITY VALUE`
- **移除隐藏的旧入口**：删除 `PassportCLI.java`（1626 行）与 `cli` 命令，命令全部由 picocli 命令层提供；
  唯一保留的旧参数是 `init --with-com`（EF.COM tag list 里带上 `0x60`，部分真实证件如此）
- **合并旧工具类**：`PassportCommon` 的读卡器选择、SCUBA/JMRTD 会话、BAC 并入 `CardServiceImpl`
  （`CardService` 新增 `setBacParams`），同时删除 4 个无引用的旧类
  （根目录 `AaCommand`、`EfcomCommand`、`PassportWriter`、`PassportDataValidator`）和一个不可编译的残留副本

### Fixed

- **C-01**：`lds gen --dg1` 生成合法 DG1 TLV；30 字符 BAC-only MRZ 会明确报错
- **C-02**：EF.COM DG tag 映射错误（`0x60/0x61/0x75` → `0x61/0x75/0x65`），样本 `ef.com.bin` 已重新生成
- **EF.COM 样本与写卡路径统一**：工作目录固定为样例实际所在处，tag 列表按“卡上实际存在的 DG + SOD”生成；
  实卡复验 `CrossCheckDatagroups_COM_SOD` 由 **Suspicious** 变为 **Valid**（2026-11-25，DESKO 读卡器 + ePassApi2TestTool）
- **C-04**：AA 校验从 `MD5withRSA` 改为 SHA-1 + ISO 9796-2；新增 `AaVerifier` 与离线测试
- **C-06/C-07**：`DG1Builder` 的 MRZ 解析、TD3 长度与复合校验位已修正
- **C-15**：`lds gen --sod` 优先使用 `<workDir>/keys`，重复生成结果一致
- **C-01 补充**：`DG1Builder` 同时支持 88 字符 TD3 与 90 字符 TD1 / 中国 CS·CD，按输入原样封装，
  不再把 90 转成 88（转换会破坏 DG1 与卡上 BAC MRZ 的对应关系）

### Known issues

- `CardService.putData()` 仍是空实现；`init` 实际通过 GP 发送 PUT DATA（C-03）
- 写卡走无 SM 的第二通道，仅适用于本项目 Applet（C-05）
- `validate` 仍是占位实现，不做 SOD 验签（C-08）
- `aa do` 的校验算法已修复（SHA-1 + ISO 9796-2），2026-11-25 与 2026-12-14 在真实卡片上均通过
  （2026-11-26 的连接层改动之后已复跑，见 docs/VALIDATION.md 第 7 节）
- AA 密钥 1024 位（Applet 限制）
- 未做 DG3/DG4、PACE、EAC；PA 因自签名证书预期失败
