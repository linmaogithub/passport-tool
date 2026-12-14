# passport-tool 分步教程

> **这份文档写给谁**：拿到测试卡和读卡器、想从零做出一张"能被标准读卡器识别的电子护照测试卡"的人。
> 只要会解压文件、会在命令行里粘贴命令，就能跟着做完。
>
> **读完之后你会**：知道电子护照里到底存了什么、知道该买什么样的卡、并且亲手把一张卡写出来。
>
> **不覆盖**：真实证件、指纹/虹膜（DG3/DG4）、PACE/EAC、第三方验收。都只在相应位置给一句指向。
>
> 版本：`0.1.0-alpha` · 对应安装包：`passport-tool-0.1.0-windows-x64.zip`

> ⚠️ **红线**：本教程所有操作只能在**授权的测试卡**上做。`init` 会擦掉卡上的全部数据。不要插真实护照、真实身份证。

**图例**

| 符号 | 含义 |
|---|---|
| ✅ | 看到这个就说明这步成功 |
| ❌ | 看到这个说明失败，去查 FAQ |
| 🧩 | 图（本文的图都是示意图或终端截图，不含真实证件） |
| ⏱ | 只想赶快动手？看这个"5 分钟速览" |

---

## 目录

- [第 1 部分 ePassport 到底是什么](#第-1-部分-epassport-到底是什么)
- [第 2 部分 卡：买之前必须搞懂的几件事](#第-2-部分-卡买之前必须搞懂的几件事)
- [第 3 部分 读卡器怎么读它：MRZ、BAC 与术语](#第-3-部分-读卡器怎么读它mrzbac-与术语)
- [第 4 部分 从零写出一张卡](#第-4-部分-从零写出一张卡)
- [第 5 部分 卡里到底存了什么](#第-5-部分-卡里到底存了什么dg1dg2dg11-的二进制与解码)
- [第 6 部分 常见问题](#第-6-部分-常见问题)
- [附录 A 命令速查](#附录-a-命令速查)
- [附录 B 配置文件字段](#附录-b-passport-tooljson-字段说明)
- [附录 C 术语表](#附录-c-术语表)
- [附录 D 附件与素材](#附录-d-附件与素材)

---

# 第 1 部分 ePassport 到底是什么

很多人以为"电子护照"就是普通护照里加了一颗芯片，芯片里存着照片和文字——**这个理解只对了一半**，而缺的那一半，正好决定了你该买什么卡。

## 1.1 普通护照 vs 电子护照

| | 普通护照 | 电子护照 |
|---|---|---|
| 信息在哪 | 纸上印的字和照片 | 纸上照样有，但**同时存进芯片** |
| 谁读得懂 | 人眼、扫描仪（OCR） | 人眼 + **读卡器（发命令问芯片）** |
| 能不能改 | 不能（改了就是造假） | 测试卡可以随便改，这正是我们要用的 |
| 关键差别 | — | 芯片里除了数据，还有**一个能执行命令的程序** |

最后一行是关键：**电子护照的芯片不是 U 盘，它不给你"文件路径"，你也不能"打开文件夹看看"。** 读卡器只能对芯片说一句句"命令"，芯片里的程序按命令取数据给你。

## 1.2 电子护照里面到底有什么

🧩 **图 1-1**　电子护照的内部结构（左：卡内，右：卡外）

> **图 1-1**：电子护照 = 卡内的 JavaCard 运行环境 + 一个 Applet + Applet 内部保存的一组数据（DG1/DG2/DG11/DG12/EF.COM/SOD）；卡外是读卡器和业务系统，通过 APDU 命令与 Applet 对话。
![01-epass-structure.png](../images/tutorial/zh/01-epass-structure.png)


从上到下分三层看：

**第一层：芯片里有个"小电脑"**

这颗芯片不是存储卡，它有自己的处理器、内存和一套**运行环境**（JavaCard）。JavaCard 里跑着一个**小程序**，术语叫 **Applet**。

> 这就是为什么第 2 部分要讲"买卡"——**没有 JavaCard 运行环境的卡，装不了 Applet，这整套工具对它完全无效**。

**第二层：Applet 有名字，而且有两级**

Applet 不是随便放的，它有标识符（AID）。我们这张卡上实测是两级：

| 层级 | AID | 说明 |
|---|---|---|
| 包（package） | `A0000002471001` | Applet 代码所在的那个"包" |
| Applet 实例 | `A000000247100101` | 真正被选中、被调用的那个实例 |

> 很多资料混着叫"Applet 的 AID"，容易搞错。**你只要记住：装的是包，调用的是实例。** 本项目默认的包 AID 是 `A0000002471001`。

**第三层：Applet 里存着一组数据，按 DG 分组**

数据不是一个大文件，而是按内容分成若干组（Data Group，简称 DG）：

| DG | 里面是什么 | 本项目 |
|---|---|---|
| DG1 | 机读区（MRZ），就是护照底部那两行 | ✅ 使用 |
| DG2 | 人像照片 | ✅ 使用 |
| DG11 | 姓名（拼音/汉字）等附加信息 | ✅ 使用 |
| DG12 | 签发信息（签发机关、签发日期等） | ✅ 使用 |
| EF.COM | 一张"目录"：卡上到底有哪几个 DG | ✅ 使用 |
| SOD | 安全对象：各 DG 的哈希 + 签名 | ✅ 使用 |
| DG3/DG4… | 指纹、虹膜等 | ❌ 本工具不支持 |

DG 的完整清单在 ICAO 9303 标准里，这里不展开——你只需要知道本项目动的是哪几个。

## 1.3 读卡器是怎么读到它的

读卡器不会"扫描"，它发的是**命令**，芯片回**应答**，一问一答：

| 读卡器说 | Applet 做 |
|---|---|
| `SELECT`：我要跟 `A000000247100101` 说话 | 好，我是它 |
| `SELECT`：把 DG1 的文件选出来 | 好 |
| `READ BINARY`：把内容给我 | 这里是 95 个字节…… |

两个名词记住就够了：

- **APDU**：这类命令/应答的标准格式，你可以把它理解成"读卡器和卡之间的句子"
- **BAC**：读数据**之前**要先过的一道认证（用 MRZ 里的信息算密钥）。所以"知道 MRZ 才能读卡"，第 3 部分细讲

## 1.4 本项目在这条链上做什么

一张电子护照能工作，需要四样东西：

```
① 芯片与 JavaCard（硬件 + 运行环境）   ← 你买卡时决定的
② Applet（卡里的程序）                 ← 本项目提供
③ 卡里的数据（DG1、DG2…）             ← 本项目生成并写入
④ 读卡器与业务系统                     ← 你自己的
```

**本项目只做 ② 和 ③。** 它不造卡、不造读卡器、也不改标准。

这解释了后面所有的前提条件：

- 卡必须**能装 Applet**（否则 ② 装不进去）→ 第 2 部分
- 数据必须**符合 LDS 结构**（否则读卡器读不懂）→ 第 3、5 部分
- 写入必须**经过 Applet**（不能直接改存储）→ 第 4 部分

## 1.5 本部分小结

三句话：

1. **电子护照 = 芯片 + 里面的程序（Applet）+ 程序管着的一组数据（DG）**
2. **Applet 有两级 AID**：包 `A0000002471001`，实例 `A000000247100101`
3. **读卡器不"扫描"芯片，它发 APDU 命令；读之前还要过 BAC 认证**

⏱ **5 分钟速览**：记住"芯片里有程序，程序管数据，读卡器用命令问"就够了。

---

> 下一部分：**卡**。这是最容易花冤枉钱的一步——很多人买回来的"能读写的 IC 卡"根本装不了程序。

---

# 第 2 部分 卡：买之前必须搞懂的几件事

这是整套工具里**最容易花冤枉钱**的地方。

先说结论：**空白卡的外观看不出任何区别。** 白卡就是白卡，无论里面是能装程序的 JavaCard，还是只能存几个字节的门禁卡，摆在桌上、拍成照片，你分不出来。

所以这一部分不教"看卡面"，只讲三件事：**卡里有什么**、**怎么判断**、**买的时候问什么**。

## 2.1 三种卡，长得一样，能力完全不同

| 类型 | 俗称 | 能做什么 | 本项目能用吗 |
|---|---|---|---|
| **门禁卡** | UID 卡 / M1 卡 / IC 卡 | 存一个序列号 + 几 KB 存储块；读卡器直接读块 | ❌ **完全不能** |
| **存储卡** | 逻辑加密卡、4442 卡 | 有存储区和简单密码，仍然不能跑程序 | ❌ 不能 |
| **JavaCard** | CPU 卡、GP 卡 | 卡里有 JavaCard 运行环境，**可以安装并运行 Applet** | ✅ **只有这种能用** |

> 三种卡都可以做成"白色 ID-1 塑料卡"（85.6 × 54.0 mm），厚度也一样。**外观、包装、卖家的话都不可靠。**

## 2.2 JavaCard 里有什么

🧩 **图 2-1**　JavaCard 的内部结构

> **图 2-1**：芯片 → JavaCard 运行环境（JVM）→ 一个 Applet（AID `A000000247100101`，属于包 `A0000002471001`）→ Applet 自己管着 DG1/DG2/DG11/DG12/EF.COM/SOD 这些数据。
![02-card-javacard.png](../images/tutorial/zh/02-card-javacard.png)


关键是中间那层 **JVM**（JavaCard 运行环境）。因为它存在，卡才能：

- 接收并执行 APDU 命令（第 1 部分讲过）
- **被安装新的程序**——这就是 `applet install` 干的事
- 在程序内部维护一套结构化数据（我们的 DG）

没有这层的卡，上面三件事一件也做不了。

## 2.3 门禁卡里有什么

🧩 **图 2-2**　门禁卡的内部结构

> **图 2-2**：芯片 → 只有一个射频序列号（UID）和若干存储块。**没有 JVM、没有 Applet、不能安装程序**，读卡器直接按块读写。
![03-card-access.png](../images/tutorial/zh/03-card-access.png)


门禁卡本质是"**带无线功能的存储块**"。它能做的事很有限：把固定的一串字节读出来，或者改写某几个块。它不理解"命令"，更不会执行程序。

**这就是为什么它对本项目毫无用处**——我们的 Applet 装不进去，DG 也没地方放。

## 2.4 唯一可靠的判据：让卡自己说话

既然外观不可信，那就只信**卡对命令的响应**。

判断一条命令就够了——本项目内置的 GlobalPlatformPro 的 `--info`：

```cmd
passport-tool.exe gp --info
```

🧩 **图 2-3**　同一个命令，两种结果

> **图 2-3**：左边是真 JavaCard——刷出 `CPLC`、`GP Version`、`JavaCard v3` 等一大段信息；右边是普通卡——`No response` 或超时。
![04-gp-info-compare.png](../images/tutorial/zh/04-gp-info-compare.png)


**能刷出下面这些，才是 JavaCard**（这是本教程实测的 J3R180 输出，节选）：

```
CPLC: ICFabricator=4790
      ICType=D321
      ICSerialNumber=50029421
Tag 60: 1.2.840.114283.2.2.3
-> GP Version: 2.3
Tag 6: 1.2.840.114283.4.2.85
-> GP SCP02 (i=55)
Tag 66: 1.3.6.1.4.1.42.2.110.1.3
-> JavaCard v3
```

对照着看，只要出现 **`GP Version`** 或 **`JavaCard`** 字样，这张卡就是对的。

> 📎 完整输出在附件 **[`card-info-sample.txt`](../attachments/card-info-sample.txt)** 里（4 KB）。买卡或验卡时拿它逐行对照：
> 你自己的卡能刷出同样这些行，就是同一类卡；刷不出来就是买错了。

> ⚠️ 这条命令需要"读卡器 + 驱动 + 本工具"，所以**买之前当场测不了**。两个变通办法：
> 1. 买的时候**让卖家提供一张 `gp --info` 的输出截图**（卖家有测试环境）；
> 2. 买回来先按第 4 部分把环境装好，跑这条命令验证——**在写卡之前验证，成本最低**。

## 2.5 接触式与非接触式：本项目用非接触式

电子护照卡通常是 **CPU 非接触式**卡。这是第二个高频踩坑点。

| | 接触式 | 非接触式 |
|---|---|---|
| 怎么连 | 卡片上的**金色触点**与读卡器金属针接触 | 靠近读卡器感应区，靠无线电波 |
| 标准 | ISO/IEC 7816 | ISO/IEC 14443 |
| 频率 | **没有射频**，靠电气连接 | **13.56 MHz**（绝大多数） |
| 本项目 | 能用但没必要 | ✅ **本项目用这种** |

另外还有一种**双界面卡**：卡面上有触点，卡里同时埋着天线线圈，两种读法都支持。你的 J3R180 就是这类（也可能只是纯非接触式）——**本项目一律按非接触式用**。

🧩 **图 2-4**　同一张卡的两面

> **图 2-4**：左边是**金色触点**那一面（双界面卡的接触接口）；右边是**黑色磁条**那一面（磁条和芯片完全无关，别把它当成触点）。
![15-card-faces.jpg](../images/tutorial/zh/15-card-faces.jpg)


**要点：频率必须对上。** 市面上有一种便宜的门禁读卡器是 **125 kHz** 的（读 EM4100 之类），它读不了 13.56 MHz 的卡——**不是坏了，是频率根本不同**。

所以买读卡器时确认两点：

1. 支持 **PC/SC**（Windows 下能被当作智能卡读卡器识别）
2. 能读 **13.56 MHz、ISO14443 A/B** 的非接触卡

> 结论：**买一个能读非接触式 ID 卡、支持 PC/SC 的读卡器**。卡放在感应区就行，不用对准触点，也不怕插拔磨损。

🧩 **图 2-5**　把卡放到读卡器上

> **图 2-5**：蓝框是白卡，放平整即可；下面的黑色机身是读卡器。非接触式读卡时不需要把卡插进任何卡槽。
![16-card-on-reader.jpg](../images/tutorial/zh/16-card-on-reader.jpg)


## 2.6 TK 值和 GP 密钥：卡能不能被"换锁"

每张 GP 卡出厂时都带着一组**默认密钥**，业内叫传输密钥（Transport Key，简称 TK）。它是卡片管理（装/删 Applet）的"密码"。

你的 J3R180 实测有三组，各占一个槽位：

```
Version: 255 (0xFF) ID: 1 (0x01) type: DES3  length: 16  (factory key)
Version: 255 (0xFF) ID: 2 (0x02) type: DES3  length: 16  (factory key)
Version: 255 (0xFF) ID: 3 (0x03) type: DES3  length: 16  (factory key)
```

这三个槽位，正对应配置里要填的三项：

| 槽位 | 用途 | 填到 `passport-tool.json` |
|---|---|---|
| ID 1 | 加密密钥 | `cardKeys.keyEnc` |
| ID 2 | MAC 密钥 | `cardKeys.keyMac` |
| ID 3 | 数据加密密钥 | `cardKeys.keyDek` |

三个关键事实：

1. **可以改**：拿到卡后可以把默认密钥换成你自己的（这一步本章不展开）。
2. **改了旧值就失效**：换过锁之后，原来那组 TK 不再能开这张卡。
3. **忘了就报废**：GP 卡没有"恢复出厂"按钮。**新密钥一旦没记下来，这张卡就永久锁死，救不回来。**

> 所以你买卡时一定要问卖家一句：**这组密钥是默认的，还是已经被改过？改过的话值是多少？** 答不上来的卡别买。

## 2.7 买卡避坑清单

下单前把这 6 条对着问，有一条对不上就换一家：

| # | 要确认的 | 合格答案 |
|---|---|---|
| 1 | 是 JavaCard / CPU 卡吗？ | 是，能装 Applet |
| 2 | 支持 GlobalPlatform 吗？版本多少？ | GP 2.2 或 2.3 |
| 3 | 安全通道是哪种？ | SCP02 或 SCP03（本项目默认按 SCP02 的密钥方式填） |
| 4 | **GP 密钥值能不能提供？** | 能（默认值或已改后的值都行，但必须给） |
| 5 | 非接触式，还是双界面？ | 都行；本项目按非接触式读 |
| 6 | 容量够不够装 Applet？ | J3R180 这类 80KB 级别的卡足够 |

> **还有一条：不需要让卡商做任何初始化。** 出厂状态的白卡就够用——Applet 由你自己用 `applet install` 装，数据由你自己 `init` 写。
> 让卖家**别去动它**：它一旦改了初始密钥，你就得追问新值，问不到这张卡就废了。

## 2.8 本部分小结

四句话：

1. **空白卡外观分不出来**——门禁卡、存储卡、JavaCard 都是白塑料卡
2. **只有 JavaCard 能装 Applet**，其余两种对本项目毫无用处
3. **判据只有一个**：`gp --info` 能不能刷出 `GP Version` / `JavaCard`
4. **一定要向卖家要 GP 密钥**，并且记住：**改过的密钥忘了就锁卡，不可恢复**

⏱ **5 分钟速览**：买 JavaCard + 要 GP 密钥 + 非接触式读卡器，三件事问清楚就能下单。

---

> 下一部分：**读卡器怎么读它**。为什么必须知道 MRZ 才能读卡，护照底部那两行字符每一位是什么意思。

---

# 第 3 部分 读卡器怎么读它：MRZ、BAC 与术语

第 1 部分说过：读卡器要"过 BAC 认证"才能读数据。这一部分解释**BAC 用的东西从哪来**，顺带把证件下面那两行神秘字符讲清楚。

## 3.1 一张证件上有两个"读区"

🧩 **图 3-1**　视读区与机读区

> **图 3-1**：护照资料页上半部分是**视读区**（照片、姓名、生日、签发机关，给人看的）；底部两条字符是**机读区（MRZ）**，给机器看的。
![05-mrz-areas.jpg](../images/tutorial/zh/05-mrz-areas.jpg)


| | 视读区 | 机读区（MRZ） |
|---|---|---|
| 给谁看 | 人（边检、酒店前台） | 机器（读卡器、闸机） |
| 形式 | 印刷文字 + 照片 | 定长的大写字母/数字/`<` |
| 容错 | 人眼能猜 | 一位错就整行无效 |

## 3.2 MRZ 是什么

MRZ（Machine Readable Zone，机读区）把关键信息用**固定长度**编码，好处是机器不用做文字识别，直接按位置取值。

最常见三种格式：

| 格式 | 行数 × 每行字符 | 总长 | 典型用在 |
|---|---|---|---|
| **TD3** | 2 × 44 | **88** | **护照**（本教程以它为准） |
| TD2 | 2 × 36 | 72 | 部分身份证件 |
| TD1 | 3 × 30 | **90** | 身份证、通行证（**本项目样例就是这种**） |

## 3.3 逐段看 TD3（2 行 × 44 字符）

🧩 **图 3-2**　TD3 逐段标注

> **图 3-2**：用护照测试页的 MRZ 逐一框出各字段。
![06-mrz-td3.png](../images/tutorial/zh/06-mrz-td3.png)


**第 1 行**（44 字符）：

| 位置 | 内容 |
|---|---|
| 1–2 | 证件类型，护照是 `P` |
| 3–5 | 签发国代码，中国是 `CHN` |
| 6–44 | 姓名：`姓<<名`，不足补 `<` |

**第 2 行**（44 字符）：

| 位置 | 内容 |
|---|---|
| 1–9 | 证件号 |
| 10 | 证件号校验位 |
| 11–13 | 国籍 |
| 14–19 | 出生日期 `YYMMDD` |
| 20 | 出生日期校验位 |
| 21 | 性别（`M`/`F`/`<`） |
| 22–27 | 有效期至 `YYMMDD` |
| 28 | 有效期校验位 |
| 29–42 | 个人号（可空） |
| 43 | 个人号校验位 |
| 44 | **复合校验位**（前几段合起来再算一次） |

## 3.4 校验位：一位数字，专门防"抄错"

这里不推公式，只看例子。上面第 2 行里那些"单独占一位"的数字，就是把前面一段算出来的：

| 字段 | 前 n 位实际数值 | 最后一位 = 校验位 |
|---|---|---|
| 证件号 | `CA3273201` | `0` |
| 出生日期 | `810803` | `8` |
| 有效期 | `290117` | `8` |

所以证件号在 MRZ 里写成 `CA3273201` + `0`。读卡器拿到后**重算一遍**，对不上就说明这行脏了或抄错了。

> 本项目样例那串 `CSCA32732010<2901178<8108038<2` 里，`0` / `8` / `8` 就是这三个校验位。

## 3.5 标准情况：MRZ 就是 DG1

标准电子护照里，**DG1 的内容就是这段 MRZ**（88 字符，外面套一层 TLV 标签）。所以资料里经常把两者混着说——"DG1 里的 MRZ"。

## 3.6 例外：长度不同，而且 BAC 只用一部分

本项目的样例卡（往来港澳通行证）用的是 **TD1 风格 90 字符**（3 行 × 30），不是 88。

更要注意的是：**BAC 只用第一行 30 字符里的三个字段**。这 30 个字符的实际切分如下（取自本项目解析器的实现）：

| 位置 | 内容 | 样例值 |
|---|---|---|
| 0–1 | 证件类型 | `CS` |
| 2–10 | 证件号 | `CA3273201` |
| 11 | 证件号校验位 | `0` |
| 12 | 分隔符 | `<` |
| 13–18 | 有效期 | `290117` |
| 19 | 有效期校验位 | `8` |
| 20 | 分隔符 | `<` |
| 21–26 | 出生日期 | `810803` |
| 27 | 出生日期校验位 | `8` |
| 28 | 分隔符 | `<` |
| 29 | 第 30 位（本工具不解析） | `2` |

> 第 30 位是什么？本项目的解析器**不使用它**，所以本教程也不猜——它不影响写卡和读卡。

🧩 **图 3-3**　88 字符与 90 字符对照

> **图 3-3**：上图是护照 TD3（2×44），下图是通行证（3×30），高亮"30 字符第一行"。
![07-mrz-30-vs-90.png](../images/tutorial/zh/07-mrz-30-vs-90.png)


🧩 **图 3-4**　通行证的实物长这样

> **图 3-4**：往来港澳通行证（样本），尺寸 **85.6 × 54.0 mm**。红框里就是那 30 个字符。
![17-permit-30char.jpg](../images/tutorial/zh/17-permit-30char.jpg)


**这条推论很重要**：因为 BAC 只认那三个字段，所以换数据时 `release\mrz.txt` 和 `release\dg1.bin` **必须一起改**。只改一个，就会出现"BAC 能过、DG1 里却还是旧内容"的怪现象。

## 3.7 BAC：读卡之前先"对暗号"

BAC 全称 Basic Access Control，作用一句话：**证明你手上确实有这张证件的信息**，否则不许读。

它只用三个种子：

| 种子 | 从哪来 |
|---|---|
| **证件号** | MRZ |
| **出生日期** | MRZ |
| **截止日期** | MRZ |

读卡器用这三个字段算出密钥，和卡上的对一遍，一致才放行。

> 这就是"没有 MRZ 就读不了卡"的原因——这个设计本来是为了让**捡到护照的人无法读取芯片**。你作为测试卡的主人，MRZ 就在你手上。

`init` 命令里的 `--mrz` 参数，就是把这**三个字段**交给程序。

## 3.8 DG 速览：本项目只用 4 个数据组

| DG | 内容 | 本项目 | 怎么看 |
|---|---|---|---|
| **DG1** | MRZ | ✅ | 第 5 部分逐字节拆 |
| **DG2** | 人像 | ✅ | 第 5 部分 |
| **DG11** | 姓名等附加信息 | ✅ | 第 5 部分 |
| **DG12** | 签发信息 | ✅ | `lds parse --dg12` |
| DG3/DG4 | 指纹、虹膜 | ❌ 不支持 | — |
| DG5–DG10、DG13–DG16 | 其他（签名、照片变体等） | 未使用 | 见 [ICAO Doc 9303 官方页面](https://www.icao.int/Security/FAL/TRIP) |

另外两个不是 DG，但必须认识：

| | 作用 |
|---|---|
| **EF.COM** | 卡上的"目录"：声明这张卡有哪些 DG |
| **SOD** | 各 DG 的哈希 + 签名，供 Passive Authentication 用（本项目自签名，PA 预期失败） |

## 3.9 本部分小结

1. **MRZ 是给机器读的定长字符串**：标准护照 TD3（2×44=88），通行证常用 TD1（3×30=90）
2. **每段末尾那位数字是校验位**：证件号 `CA3273201` 的校验位是 `0`
3. **标准情况 MRZ 就是 DG1**；本项目样例的 BAC 只用第一行 30 字符里的**证件号/生日/有效期**
4. **BAC 用这三个种子对暗号**，对不上就不许读卡

⏱ **5 分钟速览**：MRZ 是"证件底部给机器看的那几行"；BAC 用其中三个字段当密码；DG1 里存的就是它。

## 3.10 测试时怎么"造"一张证件：打印件 + 白卡

标准护照资料页是 **125 × 88 mm**，比 ID-1 卡（**85.6 × 54.0 mm**）大一圈。但**你不需要真的做一本证件**——用"打印件 + 白卡"就能模拟：

| 要素 | 用什么模拟 |
|---|---|
| 视读区（照片、文字） | 测试页按实际尺寸打印出来 |
| 机读区（MRZ） | 同上，印在测试页底部 |
| 芯片里的数据 | 一张 JavaCard 白卡（真正的数据在芯片里） |

具体做法：

1. 按实际尺寸打印测试页
   - 护照 TD3 示例 → **125 × 88 mm**（附件 [`passport-sample-print.png`](../attachments/passport-sample-print.png)）
   - 通行证（ID-1）→ **85.6 × 54.0 mm**（附件 [`permit-sample-print.png`](../attachments/permit-sample-print.png)）
2. 打印件放在读卡器旁边或装进卡套，当作"看得见的那一面"
3. 白卡插进读卡器，作为"芯片那一面"

🧩 **图 3-5**　打印件 + 白卡

> **图 3-5**：上半是**白卡**（芯片数据在卡里），下半是**打印出来的测试页**（视读区素材）。两者配合起来，就是"一张证件"。
![18-print-plus-card.jpg](../images/tutorial/zh/18-print-plus-card.jpg)


这样既不用做证件本，也完全不接触真实证件。

> 尺寸提示：ID-1 尺寸的打印件可以直接塞进常见的卡套；护照页尺寸的打印件适合平放在读卡器扫描窗旁边。

---

# 第 4 部分 从零写出一张卡

卡买了、概念也清楚了。这一部分全部是**可复制粘贴**的命令，做完你的卡就写好了。

> 本部分假设：你已经下载了 `passport-tool-0.1.0-windows-x64.zip` 并解压。

## 4.1 先确认你的起点

| 起点 | 特征 | 要做什么 |
|---|---|---|
| **A. 全新空卡** | 从没装过本项目的 Applet | 先 `applet install`，再 `init` |
| **B. 以前写过** | 卡上已有 Applet | 直接 `init`，**不用重装** |

不确定的话，4.6 步的 `applet status` 会告诉你。

## 4.2 打开 cmd 并进入程序目录

按 `Win + R`，输入 `cmd`，回车。然后输入：

```cmd
cd /d d:\passport-tool-0.1.0-windows-x64\passport-tool
```

三个注意点：

- `/d` 是**必须的**——cmd 里换盘符（C: → D:）不加 `/d` 会失败
- 路径以你自己的解压位置为准。判据很简单：**执行后 `dir` 里能看到 `passport-tool.exe`**
- 如果你的解压工具没生成 `passport-tool-0.1.0-windows-x64` 这一层，就去掉它，直接 `cd /d d:\passport-tool`

确认一下：

```cmd
dir passport-tool.exe
```

✅ 应该列出这个文件。

## 4.3 第一条命令：看它能不能跑

```cmd
passport-tool.exe --version
```

🧩 **图 4-1**　版本与免责声明

> **图 4-1**：终端里出现版本号 + 版权 + 一长段 `DISCLAIMER`（FOR TESTING AND EDUCATION ONLY）。
![08-version.png](../images/tutorial/zh/08-version.png)


✅ 看到 `passport-tool 0.1.0-alpha` 就说明程序正常。那段免责声明是**故意每次都打印**的，提醒你只能用在测试卡上。

> 💡 cmd 里**不需要**加 `.\`（那是 PowerShell 的规矩）。照上面写就行。

## 4.4 生成工作目录

```cmd
passport-tool.exe quick-starter
```

🧩 **图 4-2**　quick-starter 的输出

> **图 4-2**：终端输出 `Keys copied: 5 files` / `✅ Quick start completed!`，并显示探测到的读卡器。
![09-quickstarter.png](../images/tutorial/zh/09-quickstarter.png)


✅ 它会建出这些东西：

| 生成物 | 是什么 |
|---|---|
| `passport-tool.json` | 配置文件（下一步要改） |
| `release\` | 10 个文件：一整套公开测试数据 |
| `release\keys\` | 5 个公开测试密钥 |

## 4.5 填入 GP 密钥

```cmd
notepad passport-tool.json
```

找到 `cardKeys`，把三个空字符串换成**你这张卡的密钥**：

```json
{
  "workDir": "./release",
  "cardKeys": {
    "keyEnc": "你的密钥1",
    "keyMac": "你的密钥2",
    "keyDek": "你的密钥3"
  },
  "readerIndex": 0,
  "readerName": "",
  "appletAID": "A0000002471001"
}
```

填写要点：

- 每项是 **32 个十六进制字符**（= 16 字节），不要空格、不要 `0x`
- 三个值可能相同也可能不同，**以卖卡人给你的为准**
- 存盘后关掉记事本

🧩 **图 4-3**　在记事本里填 cardKeys

> **图 4-3**：三个字段填好后的样子（值已打码）。
![10-cardkeys.png](../images/tutorial/zh/10-cardkeys.png)


> ⚠️ 这里填错不影响看数据，但会让下一步的 Applet 操作直接失败，报 `GP keys are not configured` 或认证失败。

## 4.6 确认卡上有没有 Applet

```cmd
passport-tool.exe applet status
```

🧩 **图 4-4**　两种结果

> **图 4-4**：`Installed : YES`（可跳到 4.7）或 `Installed : NO`（先装）。
![11-applet-status.png](../images/tutorial/zh/11-applet-status.png)


如果显示 `NO`，装一次（**空卡只需要做一次**）：

```cmd
passport-tool.exe applet install
```

✅ 看到 `Applet installed.` 就成功了。

## 4.7 写数据（个人化）

> 🔴 **这一步会擦掉卡上原有数据。确认读卡器里是测试卡。**

```cmd
passport-tool.exe init --mrz "CSCA32732010<2901178<8108038<2" --all -y
```

三个参数的意思：

| 参数 | 含义 |
|---|---|
| `--mrz "..."` | 用这串 MRZ 算出 BAC 的三个种子（第 3 部分讲过） |
| `--all` | 把 `release\` 里所有数据都写进去 |
| `-y` | 跳过"你确定吗"的确认 |

> ⚠️ **双引号不能省。** MRZ 里有 `<`，cmd 会把它当成重定向符号——不加引号会报 `The system cannot find the file specified.`（这条我在 cmd 里实测过）

🧩 **图 4-5**　init 的过程

> **图 4-5**：`PUT DATA completed.` → `BAC successful!` → 逐个 `Loaded: dg1.bin (95 bytes)` → `All DGs written successfully.` → `✅ Init completed successfully!`
![12-init.png](../images/tutorial/zh/12-init.png)


✅ 看到 `✅ Init completed successfully!` 就写完了。

> 💡 **以后再写一次**：直接重跑这一条命令即可，**不用删 Applet、不用加别的参数**。

## 4.8 读回来确认

```cmd
passport-tool.exe read --all
```

🧩 **图 4-6**　read --all 的结果

> **图 4-6**：读卡过程 + 生成 `read_report.txt`。
![13-readall.png](../images/tutorial/zh/13-readall.png)


结果不是打在屏幕上，而是写成了文件：

```cmd
notepad release\read_report.txt
```

✅ 报告里能看到 7 项：EF.COM、DG1、DG2、DG11、DG12、DG15、SOD。

## 4.9 可选：装 AA 私钥并验证

```cmd
passport-tool.exe aa install
```

```cmd
passport-tool.exe aa do
```

✅ 看到 `Signature:  ✅ Valid` 说明卡能用自己的私钥签挑战值。

> ⚠️ 如果在这之前用过 `init --force`（它会重装 Applet），卡上的 AA 私钥会被清掉，**必须重新 `aa install`**。

## 4.10 ✅ 全部检查点

| 检查 | 期望 |
|---|---|
| `passport-tool.exe --version` | 打印版本号 |
| `release\` 里的文件 | 10 个数据文件 + `keys\` 5 个密钥 |
| `applet status` | `Installed : YES` |
| `init` 最后一行 | `✅ Init completed successfully!` |
| `read_report.txt` | 有 7 个 DG |
| `aa do`（可选） | `✅ Valid` |

六项都打勾，卡就做好了。

---

> 下一部分：卡里那些 `.bin` 到底长什么样、怎么解码成看得懂的信息。

---

# 第 5 部分 卡里到底存了什么：DG1/DG2/DG11 的二进制与解码

前面一直说"把 DG 写进卡"，这一部分把 `release\` 里那三个 `.bin` 拆开给你看。

先记住一句话：**所有 DG 都是 TLV 格式**——`Tag`（标签，说明"这是什么"）+ `Length`（有多长）+ `Value`（内容）。看懂了这一层，所有 DG 都能自己读。

## 5.1 先看"目录"：EF.COM

```cmd
passport-tool.exe dumpbin release\ef.com.bin
```

一共只有 26 字节：

```
60 18                      ┐ 60 = EF.COM 本体，18 = 长度 24 字节
   5F 01 04 30 31 30 37    │ 5F01 = LDS 版本，长度 4，内容 ASCII "0107" → LDS 1.7
   5F 36 06 30 34 30 30 30 30   │ 5F36 = Unicode 版本，内容 "040000" → 4.0.0
   5C 06 61 75 6B 6C 6F 77 │ 5C = 标签列表，6 个：61 75 6B 6C 6F 77
```

最后那 6 个字节就是"目录"，对应关系是：

| 标签 | 含义 |
|---|---|
| `61` | DG1（MRZ） |
| `75` | DG2（人像） |
| `6B` | DG11（姓名等） |
| `6C` | DG12（签发信息） |
| `6F` | DG15（AA 公钥） |
| `77` | SOD |

> 所以"卡上有哪些数据"不用猜，EF.COM 里写着。读卡器也是先读它，再决定去读哪些 DG。

## 5.2 DG1：三层套娃，里面就是 MRZ

```cmd
passport-tool.exe dumpbin release\dg1.bin
```

输出前几行：

```
File size: 95 bytes

00000000: 61 5D 5F 1F 5A 43 53 43 41 33 32 37 33 32 30 31  a]_.ZCSCA3273201
00000010: 30 3C 32 39 30 31 31 37 38 3C 38 31 30 38 30 33  0<2901178<810803
00000020: 38 3C 32 4C 4C 4D 47 4C 4A 50 4B 4D 48 4F 4D 5A  8<2LLMGLJPKMHOMZ
```

右列那串 ASCII 已经露馅了。逐字节拆开：

| 字节 | 含义 |
|---|---|
| `61` | DG1 标签 |
| `5D` | 长度 **93** 字节（后面所有内容） |
| `5F 1F` | MRZ 标签（两字节标签） |
| `5A` | MRZ 内容长度 **90** 字节 |
| `43 53 43 41 …` | 90 个 ASCII 字符，就是 MRZ |

算一下：`1 + 1 + 2 + 1 + 90 = 95` 字节，和文件大小一致 ✅

把 `5A` 后面那 90 个字符取出来就是：

```
CSCA32732010<2901178<8108038<2LLMGLJPKMHOMZHENGJIAN<<YANGBENFABB161111<<<...
```

它的**前 30 个字符**（`CSCA32732010<2901178<8108038<2`），正是 `release\mrz.txt` 里的内容，也是 BAC 用的那一行——这就是第 3 部分讲的"MRZ = DG1"，以及"BAC 只取其中三个字段"。

想解码成文字，可以直接用 MRZ 命令：

```cmd
passport-tool.exe mrz --mrz "CSCA32732010<2901178<8108038<2"
```

```
Document Number: CA3273201
Birth Date:      810803
Expiry Date:     290117
```

🧩 **图 5-1**　DG1 的三层结构

> **图 5-1**：`61` → `5D` → `5F1F` → `5A` → 90 字符，逐层高亮。
![14-dg1-tlv.png](../images/tutorial/zh/14-dg1-tlv.png)


## 5.3 DG2：不是"一张 JPG"，而是"人脸记录 + JPEG"

这是最容易误解的一个。很多人以为 DG2 就是一张照片文件，其实它套了三层：

```
75 82 0F 7A           ┐ 75 = DG2 本体，长度 3962
   7F 61 82 0F 75     │ 7F61 = 生物特征信息组，长度 3961
      02 01 01         │ 组数 = 1
      7F 60 82 0F 6D   │ 7F60 = 生物特征信息，长度 3949
         A1 0E         │ A1 = 头模板，长度 14（声明格式等）
            81 01 02   │
            82 01 00   │
            87 02 01 01│
            88 02 00 08│
         5F 2E 82 0F 58│ 5F2E = 数据块，长度 3928
            46 41 43 00 30 31 30 …   ← 46 字节的 ISO 19794-5 人脸记录头（"FAC" + 版本 "010"）
            FF D8 FF E0 00 10 4A 46 49 46 …  ← 这里才是 JPEG（JFIF）
```

要点两条：

1. **图像数据块 `5F 2E` 里有 46 字节的"记录头"**，真正的 JPEG 从第 47 个字节才开始（以 `FF D8 FF` 开头，紧跟 `JFIF`）。
2. 所以"把 DG2 的数据直接改名成 .jpg"是打不开的——**必须先剥掉 TLV 和外层记录头**。

用工具做这件事：

```cmd
passport-tool.exe lds parse --dg2
```

```
=== DG2 Parse ===
File: .\release\dg2.bin
Size: 3966 bytes
Image Format: JPEG (detected)
Width:  270 pixels
Height: 352 pixels
Image Data Size: 3882 bytes
```

把照片导出来看：

```cmd
passport-tool.exe lds extract --dg2
```

```
Output: .\release\dg2.jpg
Image size: 270x352, 3882 bytes
```

✅ `release\dg2.jpg` 就是卡里那张人脸。可以双击打开确认。

> 数字对得上：数据块 3928 字节 − 记录头 46 字节 = **3882 字节**，正好是导出的 JPEG 大小。

## 5.4 DG11：名字同时存了中文和拼音

`release\dg11.bin` 只有 44 字节，是全套数据里最小的一个：

```
6B 2A                      ┐ 6B = DG11 本体，长度 42
   5C 04 5F 0E 5F 0F      │ 5C = 标签列表：5F0E（姓名）、5F0F（其他姓名）
   5F 0E 0C               │ 5F0E = 姓名，长度 12
      E8 AF 81 E4 BB B6 E6 A0 B7 E6 9C AC   ← UTF-8："证件样本"（4 个汉字 × 3 字节）
   5F 0F 12               │ 5F0F = 其他姓名，长度 18
      5A 48 45 4E 47 4A 49 41 4E 3C 3C 59 41 4E 47 42 45 4E  ← ASCII："ZHENGJIAN<<YANGBEN"
```

用工具看：

```cmd
passport-tool.exe lds parse --dg11
```

```
=== DG11 Parse ===
File: .\release\dg11.bin
Size: 44 bytes

Pinyin Name:  ZHENGJIAN<<YANGBEN
Chinese Name: 证件样本
```

要点：**中文名是 UTF-8 编码**（`E8 AF 81` 就是"证"），所以 4 个汉字占 12 字节；拼音是纯 ASCII，`<<` 用来分隔姓和名（和第 3 部分 MRZ 里的写法一致）。

## 5.5 SOD：哈希与签名

SOD 不含个人信息，它装的是"各 DG 的指纹 + 一个签名"。

```cmd
passport-tool.exe lds parse --sod
```

```
=== SOD Parse ===
File: .\release\sod.bin
Size: 1666 bytes

Digest Algorithm:   SHA-256
Signature Algorithm: RSA

Certificate:
  Subject:  C=XX, O=Not a real authority, OU=Test Card,
            CN=TEST ONLY - Passport Test CA 001
  ...

Data Group Hashes (5 entries):
  0x01: 32 bytes
  0x02: 32 bytes
  0x0B: 32 bytes
  0x0C: 32 bytes
  0x0F: 32 bytes
```

两个观察：

1. 证书的 Subject 明确写着 **`TEST ONLY`**、`Not a real authority`——本项目**故意**不用真实机构名字。
2. 因为是自签名证书，**Passive Authentication 必然失败**。这是设计取舍，不是 bug：测试卡不该假装能通过 PA。

## 5.6 本部分小结

| 文件 | 大小 | 结构要点 | 怎么读 |
|---|---|---|---|
| `dg1.bin` | 95 B | `61` → `5D` → `5F1F` → `5A` → 90 字符 MRZ | `dumpbin` / `mrz` |
| `dg2.bin` | 3966 B | 三层 TLV + 46 字节记录头 + JPEG(270×352) | `lds parse --dg2` / `lds extract --dg2` |
| `dg11.bin` | 44 B | `5F0E` 中文（UTF-8）+ `5F0F` 拼音（ASCII） | `lds parse --dg11` |
| `ef.com.bin` | 26 B | `5C` 后面 6 个标签 = 目录 | `lds parse --efcom` |
| `sod.bin` | 1666 B | 5 个 DG 哈希 + 自签名证书 | `lds parse --sod` |

⏱ **5 分钟速览**：所有 DG 都是 `Tag + Length + Value`；DG1 里是 MRZ，DG2 里是"记录头 + JPEG"，DG11 里是中文名 + 拼音。

---

# 第 6 部分 常见问题

按"现象 → 原因 → 怎么办"排列。报错信息可以直接在本页搜索（`Ctrl + F`）。

## 程序跑不起来

**① 双击 `passport-tool.exe`，窗口一闪就没了**
→ 这是命令行程序，没有图形界面。
→ 打开 `cmd`，`cd` 到程序目录后再执行。

**② `'passport-tool.exe' 不是内部或外部命令，也不是可运行的程序`**
→ 你不在程序目录里（或文件名打错）。
→ `dir passport-tool.exe` 确认文件在；不在就重新 `cd /d d:\passport-tool-0.1.0-windows-x64\passport-tool`。

**③ `cd` 之后提示还在 `C:\Users\...`**
→ cmd 换盘符没加 `/d`。
→ 用 `cd /d d:\...`。

**④ 报 `无法将"passport-tool.exe"项识别为 cmdlet…`**
→ 你在 **PowerShell** 里，不是 cmd。
→ 要么改用 cmd，要么在 PowerShell 里写成 `.\passport-tool.exe`。

## 命令参数问题

**⑤ `The system cannot find the file specified.`（明明文件都在）**
→ MRZ 里的 `<` 被 cmd 当成重定向符号了——你漏了双引号。
→ 写成 `--mrz "CSCA32732010<2901178<8108038<2"`，引号不能省。

**⑥ `GP keys are not configured…`**
→ `passport-tool.json` 的 `cardKeys` 还是空的（这是故意的，工具不再内置任何默认密钥）。
→ 按 4.5 步填三个 32 位十六进制值。

**⑦ `AA private key not found: .\release\keys\aa_private.der`**
→ 缺 AA 私钥文件。`quick-starter` 正常会放好。
→ 手动补：`passport-tool.exe lds export --aa`

## 读卡器与卡

**⑧ `No smart card reader found`**
→ 读卡器没被系统识别。
→ 依次查：插紧没有 → 驱动装没有 → 有没有被别的软件（网银、读卡器自带工具）占用。

**⑨ `applet A0000002471001 is not installed on this card`**
→ 卡上还没装本项目的 Applet。
→ `passport-tool.exe applet install`（空卡只需一次）。

**⑩ `Error: PUT DATA (MRZ initialization) was rejected by the applet`**
→ 卡上是旧版本的 Applet，和新客户端对不上。
→ `applet delete` → `applet install` → 重新 `init`。

**⑪ `GET CHALLENGE` 返回 `6982` / BAC 反复失败**
→ 老版本的已知问题：上一条命令的认证状态残留在卡里。
→ 当前版本每条命令前后都会自动给卡断电复位；若仍出现，把卡拔出再插一次重试。

**⑫ 换成更大的人像后写不进去**
→ 卡上文件的大小在**第一次创建时**就固定了。
→ `applet delete` → `applet install` → 重新 `init`，让它按新尺寸分配。

**⑬ `aa do` 显示 `❌ Invalid`，或第三方工具显示 AA `Suspicious`**
→ 卡上没有 AA 私钥，或卡上 DG15 的公钥和本地私钥不匹配。
→ 重新做一遍：`keygen --aa` → `lds gen --dg15` → `init --all` → `aa install`。

## 数据与配置

**⑭ 换了目录，程序就找不到我的数据了**
→ 配置按**当前目录**解析：`passport-tool.json` 在哪个目录，`release\` 就相对那里。
→ 固定在一个目录里操作，别在不同目录间来回跑。

**⑮ 读回来的 DG1 和 `release\dg1.bin` 不一致 / BAC 能过但内容不对**
→ 你只改了 `mrz.txt`，没重新生成 `dg1.bin`（或反过来）。
→ 两者必须一起改：改 `mrz.txt` 后执行 `lds gen --dg1` 重新生成。

**⑯ 想用第三方读卡器做验收**
→ 教程不展开（避免文档过大）。
→ 仓库里有现成脚本：`scripts\probe.ps1`（19 条断言）和 `scripts\hw-regression.ps1`（一键全回归），说明见 `docs\HARDWARE-TEST.md`。**注意：Windows 安装包里没有这两个脚本，需要从仓库取。**

---

# 附录 A 命令速查

| 想做什么 | 命令 |
|---|---|
| 看版本（含免责声明） | `passport-tool.exe --version` |
| 看帮助 | `passport-tool.exe --help` |
| 生成工作目录 | `passport-tool.exe quick-starter` |
| 看 EF.COM 目录 | `passport-tool.exe lds parse --efcom` |
| 看 DG1 十六进制 | `passport-tool.exe dumpbin release\dg1.bin` |
| 解码一段 MRZ | `passport-tool.exe mrz --mrz "<MRZ>"` |
| 看 DG2 图像信息 | `passport-tool.exe lds parse --dg2` |
| 导出 DG2 人像 | `passport-tool.exe lds extract --dg2` |
| 看 DG11 姓名 | `passport-tool.exe lds parse --dg11` |
| 看 DG12 签发信息 | `passport-tool.exe lds parse --dg12` |
| 看 SOD | `passport-tool.exe lds parse --sod` |
| 查卡上有没有 Applet | `passport-tool.exe applet status` |
| 装 Applet | `passport-tool.exe applet install` |
| 删 Applet | `passport-tool.exe applet delete` |
| **写卡** | `passport-tool.exe init --mrz "<MRZ>" --all -y` |
| **读卡** | `passport-tool.exe read --all` |
| 装 AA 私钥 | `passport-tool.exe aa install` |
| 验证 AA | `passport-tool.exe aa do` |
| 导出测试密钥 | `passport-tool.exe lds export --aa` / `--sod` |
| 看卡的 GP 信息 | `passport-tool.exe gp --info` |

> `hash` / `hexbin` / `dumpbin` / `validate` 这四个命令目前不支持 `--help`，用法见上表。

---

# 附录 B `passport-tool.json` 字段说明

| 字段 | 含义 | 什么时候要改 |
|---|---|---|
| `workDir` | 数据目录，相对当前目录 | 想把数据放到别处时 |
| `cardKeys.keyEnc` | GP 密钥 1，32 位十六进制 | 写卡/装 Applet 前**必须**填 |
| `cardKeys.keyMac` | GP 密钥 2 | 同上 |
| `cardKeys.keyDek` | GP 密钥 3 | 同上 |
| `readerIndex` | 多个读卡器时选第几台（从 0 起） | 插了多个读卡器时 |
| `readerName` | 读卡器名称（可留空） | 一般不用改 |
| `appletAID` | Applet 包 AID，默认 `A0000002471001` | 除非换了 Applet |

---

# 附录 C 术语表

| 术语 | 一句话解释 |
|---|---|
| **ePassport** | 带芯片的电子护照 |
| **JavaCard** | 能安装并运行小程序的智能卡平台 |
| **Applet** | 跑在 JavaCard 里的小程序 |
| **AID** | 应用标识符；本项目：包 `A0000002471001`、实例 `A000000247100101` |
| **APDU** | 读卡器与卡之间的命令/应答格式 |
| **LDS** | 电子护照数据的整体结构（各 DG + EF.COM + SOD） |
| **DG** | Data Group，按内容分组的文件（DG1=MRZ、DG2=人像…） |
| **EF.COM** | 卡上数据的"目录" |
| **SOD** | 安全对象：各 DG 的哈希 + 签名 |
| **MRZ** | 机读区，证件底部给机器读的定长字符串 |
| **TD1 / TD2 / TD3** | MRZ 的三种布局（3×30 / 2×36 / 2×44） |
| **校验位** | MRZ 每段末尾那位数字，用于检错 |
| **BAC** | 读卡前的认证，用证件号/生日/截止日期三个种子 |
| **AA** | 主动认证：卡用私钥签挑战值，证明卡是真的 |
| **PA** | 被动认证：验证 SOD 证书链；本项目自签名，**预期失败** |
| **GP（GlobalPlatform）** | 卡片管理标准，装/删 Applet 靠它 |
| **SCP02** | GP 的一种安全通道协议（本项目实测卡支持 i=55） |
| **CPLC** | 卡的制造信息（IC 型号、序列号、制造日期等） |
| **TK** | Transport Key，出厂默认的 GP 密钥 |
| **UID** | 非接触卡的射频序列号；**和能不能装程序无关** |
| **PC/SC** | Windows 下的智能卡读卡器标准接口 |

---

# 附录 D 附件与素材

| 附件 | 用途 |
|---|---|
全部 5 个，按你需要它们的顺序排列：

| # | 附件 | 用途 |
|---|---|---|
| ① | [`permit-sample-print.png`](../attachments/permit-sample-print.png) | 往来港澳通行证测试页，按 **85.6 × 54.0 mm** 打印，与本教程样例数据完全对应 |
| ② | [`passport-sample-print.png`](../attachments/passport-sample-print.png) | 中国护照测试页（TD3 示例），按 **125 × 88 mm** 打印，用于对照第 3 部分的 TD3 讲解 |
| ③ | [`card-info-sample.txt`](../attachments/card-info-sample.txt) | **J3R180 的 `gp --info -v` 实测输出**（已脱敏）。买卡/验卡时拿自己的卡跑同一条命令逐行对照：有 `GP Version` / `JavaCard` 才是对的卡 |
| ④ | [`passport-tool.template.json`](../attachments/passport-tool.template.json) | 带注释的配置模板：`_` 开头的键会被程序忽略，可以整行删掉，也可以留着当注释 |
| ⑤ | [`one-page-checklist.md`](../attachments/one-page-checklist.md) | 一页纸清单：买卡 / 准备 / 写卡 / 排错，可打印 |

> 两张测试页都是**合成样本**（卡面上印着"证件样本"），不含真实个人信息。
> [`card-info-sample.txt`](../attachments/card-info-sample.txt) 里的 GP 密钥已打码为 `<REDACTED-32HEX>`；**你自己跑出来的不会打码，发到网上前必须删掉那几行。**

---

> 全部内容到此结束。如果发现文档与程序实际行为不一致，以程序 `--help` 输出和仓库 `docs\VALIDATION.md` 为准，并欢迎提 issue。
