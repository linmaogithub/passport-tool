# passport-tool · 一页纸清单

打印出来，做一步勾一步。每行都写了**应该看到什么**，对不上就停下来查教程第 6 部分（FAQ）。

---

## A. 买卡之前

| ☐ | 确认项 | 合格标准 |
|---|---|---|
| ☐ | 读卡器能用、驱动装好 | 设备管理器里能看到智能卡读卡器 |
| ☐ | 卖家确认是 **JavaCard + GlobalPlatform** | 回答里有 "GP 2.2/2.3" |
| ☐ | 卖家提供 **三组 GP 密钥**（各 32 位十六进制） | 三个值抄下来，存好 |
| ☐ | 卡是**非接触式**（或双界面） | — |
| ☐ | 收到卡后 `gp --info` 有应答 | 打印出 `GP Version` / `JavaCard` |

> 密钥丢了或被改过 = 这张卡报废，没有"恢复出厂"。

---

## B. 准备环境

| ☐ | 步骤 | 命令 | 应该看到 |
|---|---|---|---|
| ☐ | 解压 | — | 一个含 `passport-tool.exe` 的目录 |
| ☐ | 开 **cmd**（不是 PowerShell） | `Win + R` → `cmd` | 黑色命令行窗口 |
| ☐ | 进目录 | `cd /d d:\passport-tool-0.1.0-windows-x64\passport-tool` | 提示符变成该路径 |
| ☐ | 文件在不在 | `dir passport-tool.exe` | 列出该文件 |
| ☐ | 程序能跑 | `passport-tool.exe --version` | `passport-tool 0.1.0-alpha` + 免责声明 |
| ☐ | 生成工作目录 | `passport-tool.exe quick-starter` | `✅ Quick start completed!` |
| ☐ | 填 GP 密钥 | `notepad passport-tool.json` | `cardKeys` 三个值都是 32 位十六进制 |

---

## C. 写卡

| ☐ | 步骤 | 命令 | 应该看到 |
|---|---|---|---|
| ☐ | 查 Applet | `passport-tool.exe applet status` | `Installed : YES`（若是 `NO` 走下一行） |
| ☐ | 空卡才装一次 | `passport-tool.exe applet install` | `Applet installed.` |
| ☐ | **写卡** | `passport-tool.exe init --mrz "CSCA32732010<2901178<8108038<2" --all -y` | `✅ Init completed successfully!` |
| ☐ | **读回** | `passport-tool.exe read --all` | 最后提示写好了 `read_report.txt` |
| ☐ | 看报告 | `notepad release\read_report.txt` | 7 条：EF.COM、DG1、DG2、DG11、DG12、DG15、SOD |
| ☐ | （可选）AA | `passport-tool.exe aa install` 然后 `aa do` | `Signature: ✅ Valid` |

> 🔴 `init` 会**清空**卡上数据，只能对测试卡用。
> ⚠️ MRZ 外面那对双引号**不能省**，cmd 会把 `<` 当成重定向。

---

## D. 出问题先试这个

| 现象 | 先试什么 |
|---|---|
| 双击闪退 | 这是命令行程序，改用 cmd |
| `不是内部或外部命令` | 不在程序目录，或你用的是 PowerShell |
| 提示符还在 `C:\` | `cd` 漏了 `/d` |
| `cannot find the file specified` | MRZ 没加双引号 |
| `GP keys are not configured` | `cardKeys` 还是空的 |
| `applet ... is not installed` | 先 `applet install` |
| `PUT DATA ... rejected` | 版本不匹配 → `applet delete` + `applet install` + `init` |
| `6982` / BAC 反复失败 | 拔出卡重插再试 |
| 换大照片写不进去 | `applet delete` → `applet install` → `init`（尺寸在创建时固定） |
| DG1 和 `release\dg1.bin` 不一致 | 改了 `mrz.txt` 却没跑 `lds gen --dg1` |

完整解释见教程第 6 部分（16 问）。
