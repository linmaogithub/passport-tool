# 自包含 Windows 版（内置 JRE）

> 目标：用户不需要安装 Java，解压后直接运行 `passport-tool.exe`。

## 1. 为什么推荐在 CI 构建

`jpackage` 需要：

- 完整的 JDK 17（不是 JRE），带 `jlink` / `jpackage`；
- Maven 构建产物；
- 临时空间：Maven 依赖 + runtime image + app-image + zip，约 **0.8–1.2 GB**。

如果本机空间不够，直接让 GitHub Actions 的 `windows-latest` 构建：

- 工作流：`.github/workflows/build.yml` 的 `windows-package` job；
- push 后在 Actions 页面下载 `passport-tool-windows-x64` artifact；
- 不占本机磁盘。

## 2. 本地/第二台机器构建

前提：同一 commit/tag、同一 JDK 17（推荐 Temurin 17）、Maven 3.9+。

```powershell
git clone https://github.com/linmaogithub/passport-tool.git
cd passport-tool
git checkout v0.1.0-alpha

mvn -B -DskipTests package
.\scripts\package-windows.ps1 -Version 0.1.0
```

输出：

```
dist/passport-tool-0.1.0-windows-x64.zip
dist/SHA256SUMS-windows.txt
```

`packaging-out/` 是中间目录，可删除。

### 两台机器怎么保持一致

- 不要复制整个 `target/` 或旧工作区；用 `git clone` + `git checkout <tag>`；
- 两台机器的源码路径可以不同，jpackage 产物不依赖源码绝对路径；
- 用同一个 JDK 大版本（17）和同一个 tag；
- 构建后对比 zip 的 SHA-256；如果不同，先检查 JDK 小版本/Maven 依赖是否一致；
- 把 `dist/passport-tool-0.1.0-windows-x64.zip` 从构建机上传到 GitHub Release，不要回传到没空间的机器。

## 3. 产物是什么

`--type app-image` 生成的是**文件夹**，不是安装程序：

```
passport-tool/
├── passport-tool.exe
├── app/
│   └── passport-tool-jar-with-dependencies.jar
└── runtime/            # 内置 JRE
```

- 不需要安装 Java；
- 不需要 WiX；
- 解压即可运行；
- 首次运行仍从**当前工作目录**读取 `passport-tool.json`，建议在测试卡项目目录里启动，或给 exe 建一个固定工作目录的快捷方式。

验证：

```powershell
.\passport-tool.exe --version
.\passport-tool.exe lds parse --sod
```

## 4. 如果要 .msi / .exe 安装包

`jpackage --type msi`（或 `exe`）需要 WiX Toolset 3.x。GitHub 的 `windows-latest` 通常自带 WiX；
本机没有 WiX 时会失败。建议先发 app-image zip，安装包作为后续可选。

## 5. 注意事项

- app-image 里包含 `gp.jar`（GlobalPlatformPro），许可证义务见 [NOTICE](../NOTICE) / [LICENSING](LICENSING.zh-CN.md)；
- Applet CAP 也在 jar 资源里，同样适用 LGPL；
- 发布 zip 时附 `SHA256SUMS-windows.txt`；
- 不要把 `packaging-out/` 提交到仓库（已在 `.gitignore` 中忽略）。
