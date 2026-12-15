# 测试 Applet 与上游 JMRTD 的差异

> 目的：让 Applet 的修改可审计、可复现，并满足 LGPL 对“对应源码”的要求。
> 本文不替代 `passportapplet/LICENSE` 与源文件中的版权头。

## 1. 来源

`passportapplet/` 来自 **JMRTD 的参考 Applet**：

- 上游：JMRTD / `sos.passportapplet`（SoS group, Radboud University）
- 源文件标识：`$Id: PassportApplet.java 945 2009-05-12 08:31:57Z woj76 $`
- 上游获取方式：JMRTD 源码包（历史上从 SourceForge 获取 `passportapplet-src.zip`；当前 JMRTD 站点/GitHub 也可查）
- 许可证：**LGPL-2.1-or-later**（见 `passportapplet/LICENSE` 与各文件头）

## 2. 基线说明

仓库内保留了两份修改前的备份：

- `passportapplet/src/sos/passportapplet/PassportApplet.java.bak`
- `passportapplet/src/sos/passportapplet/KeyStore.java.bak`

它们与当前文件的 `$Id$` 完全相同，除下述补丁外没有差异。因此本文以这两份 `.bak`
作为**上游基线**。我没有在本次审查中联网重新下载 SourceForge 原始包；如果你需要，
可以再拿原始 tarball 与 `.bak` 做一次逐字节核对。

## 3. 修改清单

| 补丁 | 文件 | 变更 |
|---|---|---|
| [`0001-PassportApplet-aa-put-data.patch`](../passportapplet/patches/0001-PassportApplet-aa-put-data.patch) | `PassportApplet.java` | +196 / -1 行：把 `INS_PUT_DATA` 分派从上游 `processPutData` 改为 `processPutDatasimple2`，并新增三个实验性 `PUT DATA` 实现（`processPutDatasimple`、`...1`、`...2`），用于 21 字节 MRZ 初始化 DG1/EF.COM 与派生 BAC 密钥 |
| [`0002-KeyStore-cref-rsa-init.patch`](../passportapplet/patches/0002-KeyStore-cref-rsa-init.patch) | `KeyStore.java` | +10 行：在 `CREF_MODE` 分支分配 RSA 1024 私钥/公钥，供 AA 使用 |
| [`0003-perfectworld-mode-no-ec.patch`](../passportapplet/patches/0003-perfectworld-mode-no-ec.patch) | `PassportApplet.java`、`KeyStore.java` | 安装默认模式由 `CREF_MODE` 改为 `PERFECTWORLD_MODE`（原生 3DES retail MAC，2026-12-15 实测整卡 5687 ms → 2377 ms）；编码时不再分配 EC_F2M 密钥（J3R180 报 `NO_SUCH_ALGORITHM`，会造成安装 0x6F03，EAC 路径本就不支持） |

补丁 SHA-256：

```
628833d2eee1a7393b0ee45aade5c072a7ade8df3578936636d621ca79e4897b  0001-PassportApplet-aa-put-data.patch
0502f6a14e2af75e6dc2736b7b0f8634004a449c2b1dab9fed4ee51263730e41  0002-KeyStore-cref-rsa-init.patch
a9d9903c68901964086e244a7ca5f2ca0b5bfb2687791b4c37f0f92f2209e744  0003-perfectworld-mode-no-ec.patch
```

> 注意：当前分派调用的是 `processPutDatasimple2`，上游 `processPutData` 仍在源码中但未从分派调用。
> 这是测试 Applet 的行为差异，不是标准实现；升级上游时不要直接覆盖这三个方法。

## 4. 当前 CAP

| 项目 | 值 |
|---|---|
| 路径 | `src/main/resources/applet/passportapplet.cap` |
| SHA-256 | `22b01cf0736b4fe82fcac8c724d31a60b36726a6d2a42b8eab00be1516606f49` |
| 大小 | 66662 bytes |
| 注册的 Applet | `sos.passportapplet.PassportApplet` |
| Applet AID | `A000000247100101` |
| 包 AID | `A0000002471001` |

`APPLET-INF/applet.xml` 只注册 `PassportApplet`；CAP 里另外包含上游的
`EvilInterface` / `EvilPassportApplet` 研究类，它们**没有被注册**，无法被 SELECT，
但源码与 CAP 里确实存在。为了 LGPL 的“对应源码”完整性，公开仓库保留这两个源文件，
并在 [README](../README.md) 与 [LICENSING](LICENSING.zh-CN.md) 中说明。

如果你要一个“干净”的 CAP：删除两个 `Evil*.java` 后重新构建，更新上面的 SHA-256，
并同步更新 `src/main/resources/keys/README.md` 中的记录。当前版本没有 JCDK 环境，
所以我保留了现有 CAP，没有重新编译。

## 5. 如何从上游重建 CAP

前提：JDK 8+、Apache Ant、JCDK 3.0.5（`api_classic-3.0.5.jar`）、`lib/ant-javacard.jar`。

```bash
# 1. 准备上游源码目录
cd passportapplet
#    如果你有上游 tarball，解压后把 src/ 覆盖到当前 src/（或只保留 .bak 基线）

# 2. 应用本仓库的修改
git apply patches/0001-PassportApplet-aa-put-data.patch
git apply patches/0002-KeyStore-cref-rsa-init.patch

# 3. 修改 build.xml 中的 jc.home 指向 JCDK
# 4. 构建
ant -f build.xml build
# 输出：build/cap/passportapplet.cap

# 5. 验证注册信息
unzip -p build/cap/passportapplet.cap APPLET-INF/applet.xml
# 应只看到 PassportApplet，AID 为 A000000247100101
```

也可以用 `passportapplet/Makefile`，命令以你的环境为准。

## 6. 与主程序的关系

`passport-tool init` 会从 classpath 资源 `/applet/passportapplet.cap` 解压并调用
GlobalPlatformPro 安装。也就是说，公开仓库里的
`src/main/resources/applet/passportapplet.cap` 就是实际使用的二进制；
它必须与 `passportapplet/` 源码 + 本页补丁一致。修改 Applet 后请同时更新 CAP 与本文的 SHA-256。

## 7. 许可证

Applet 的修改仍是 LGPL-2.1-or-later 衍生作品：

- 保留原版权头与 `passportapplet/LICENSE`；
- 随 CAP 分发时提供 `passportapplet/` 源码（本仓库已包含）；
- 修改处已在本文与补丁中注明；
- 不要把这些文件重新许可为 Mulan PSL v2。

完整的分层许可证说明见 [LICENSING.zh-CN.md](LICENSING.zh-CN.md)。
