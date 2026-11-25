# 许可证说明 / Licensing

> 本文说明 passport-tool 仓库中不同部分的许可证、分发义务和推荐做法。
> 它不是法律意见；正式发布前建议让熟悉 LGPL/开源合规的人过一遍。

## 1. 分层许可证

这个仓库**不是**单一许可证，而是按组件分层：

| 部分 | 路径 | 许可证 | 说明 |
|---|---|---|---|
| 主程序 | `src/main/java`、`src/test/java`、`pom.xml`、文档 | **Mulan PSL v2** | 根目录 `LICENSE` |
| 测试 Applet | `passportapplet/` | **LGPL-2.1-or-later** | JMRTD 参考实现的修改版；保留原版权头与 `passportapplet/LICENSE`（LGPL-3.0 文本，属于 “or later” 允许的版本之一） |
| 第三方依赖 | Maven 依赖、`src/main/resources/tools/gp.jar` | 见 `NOTICE` | JMRTD/SCUBA/GP 为 LGPL，BouncyCastle 为 MIT 式，picocli/Jackson 为 Apache-2.0 |

**关键点：**

- Mulan PSL v2 是宽松许可证，允许你把主程序用于闭源项目、商业项目，只需保留版权与许可证声明。
- LGPL 是弱 copyleft：你可以把 Applet 与主程序一起分发，但 **Applet 本身及其修改必须继续以 LGPL 提供源码**，不能改成 Mulan。
- “Mulan 与 GPL 兼容”通常指宽松代码可以被 GPL/LGPL 项目使用；**反过来不成立**。不要因为主程序是 Mulan，就把 `passportapplet/` 的 LGPL 头删掉或改成 Mulan。
- `passportapplet/` 是 JMRTD 上游代码的修改版，属于衍生作品；修改处应注明，并继续以 LGPL 分发。

## 2. 分发时的义务

### 2.1 只发源码仓库

必须做到：

- 根目录保留 `LICENSE`（Mulan）与 `NOTICE`；
- `passportapplet/` 保留 `LICENSE`（LGPL）和每个源文件的版权头；
- 在 `README` 中说明“主程序 Mulan PSL v2；Applet LGPL-2.1-or-later；第三方见 NOTICE”；
- 不要删除或替换 Applet 源文件头部的 LGPL 声明。

### 2.2 发 `passport-tool-jar-with-dependencies.jar`

fat jar 里包含 JMRTD、SCUBA、BouncyCastle、GP、picocli、Jackson、Thumbnailator。需要：

- 附 `NOTICE` 与各许可证文本；
- 对 LGPL 组件（JMRTD、SCUBA、GP）提供**对应源码**或书面 offer；
- 说明如何获取源码（例如在 `third-party/` 放源码包，或在 release note 写获取方式）。

### 2.3 发 `passportapplet.cap`

CAP 是 Applet 的目标码。需要：

- 同时提供 `passportapplet/` 完整源码（本仓库已包含）；
- 保留 LGPL 许可证与版权头；
- 注明你对上游的修改（AA 密钥安装、CREF 模式 RSA 初始化等）；
- 如果 CAP 中包含上游的 `Evil*` 测试类，建议在构建前删除（与许可证无关，是安全审查问题）。

### 2.4 使用 `gp.jar`

`src/main/resources/tools/gp.jar` 是 GlobalPlatformPro 的二进制（LGPL-3.0）。分发时：

- 在 `NOTICE` 列出名称、版本、许可证、上游地址；
- 提供其源码获取方式；
- 不要把它说成“本项目自研”。

## 3. 推荐的文件布局

```
LICENSE                       # Mulan PSL v2（主程序）
NOTICE                        # 第三方组件与许可证清单
passportapplet/
├── LICENSE                   # LGPL（当前为 LGPL-3.0 文本）
├── BUILD.md                  # 构建与许可证说明
└── src/...                   # 保留 LGPL 版权头
docs/
└── LICENSING.zh-CN.md        # 本文件
```

可选（更规范，但非必须）：

```
LICENSES/
├── MulanPSL-2.0.txt
├── LGPL-2.1-or-later.txt
└── LGPL-3.0.txt
```

## 4. SPDX 头（建议）

新增文件建议加一行 SPDX 标识，便于工具扫描：

- 主程序：`// SPDX-License-Identifier: MulanPSL-2.0`
- Applet：`// SPDX-License-Identifier: LGPL-2.1-or-later`

已有文件不强制批量改；新增/修改的文件应带头。`CONTRIBUTING.md` 已写明贡献默认许可证。

## 5. 常见问题

**Q：Mulan PSL v2 和 GPL 兼容吗？**
A：Mulan PSL v2 是宽松许可证，通常可以与 GPL/LGPL 代码组合使用；但组合后的整体分发仍需满足 GPL/LGPL 对那部分代码的要求。“兼容”不等于可以把 LGPL 代码重新许可为 Mulan。

**Q：我不想让 Applet 继续 LGPL，可以改成 Mulan 吗？**
A：不可以。除非你取得所有版权人的同意，否则 JMRTD 衍生代码必须继续以 LGPL 分发。

**Q：我只发 CAP，不发 Applet 源码行不行？**
A：LGPL 要求提供对应源码。只发 CAP 不合规；本仓库已经包含源码，分发时一起提供即可。

**Q：主程序可以用于商业项目吗？**
A：Mulan PSL v2 允许，保留版权与许可证声明即可。Applet 部分仍受 LGPL 约束。

**Q：测试密钥公开在仓库里，许可证上要注意什么？**
A：密钥不是版权问题，但应在文件旁明确写 “PUBLIC TEST KEY — NO SECURITY VALUE”，避免用户误用于真实场景。真实卡片密钥不得入库。

## 6. 本仓库的当前状态

- ✅ 根 `LICENSE`、`passportapplet/LICENSE`、`NOTICE` 已具备；
- ✅ Applet 源码随仓库提供，保留上游版权头；
- ⚠️ Applet 的 `LICENSE` 是 LGPL-3.0 文本，而源文件头写 “LGPL-2.1 or later”；两者不冲突（2.1-or-later 允许按 3.0 分发），但建议在 `passportapplet/BUILD.md` 明确一句；
- ⚠️ 部分主程序文件缺少 SPDX/版权头（不影响许可证效力，但建议逐步补齐）；
- ⚠️ 发布 fat jar/CAP 时，需要按第 2 节附源码/NOTICE。
