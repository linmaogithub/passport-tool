# 免责声明 / DISCLAIMER

> 本文件中英文并列，如两者冲突，以中文为准。本文不构成法律意见。

## 中文

### 1. 用途限制

`passport-tool`（以下简称“本软件”）**仅**用于：

- 在受控的实验室或开发环境中；
- 对你**合法拥有或获授权使用**的 JavaCard 测试卡；
- 进行 ICAO 9303 测试数据的生成、写入、读取与联调。

本软件**不得**用于：

- 读取、复制、克隆、修改或伪造任何**真实**身份证件、护照、签证、通行证或政府签发的凭证；
- 制作可被当作真实证件使用的卡片或纸质样张；
- 规避任何国家的出入境、身份认证或安全控制系统；
- 任何违反当地法律法规的用途。

### 2. 测试卡标识义务

如果你使用本软件制作物理样张，你**必须**：

- 在样张显著位置标注 `TEST CARD — NOT VALID FOR TRAVEL`（或中文“测试卡 — 不可用于旅行”）；
- 不得复现真实证件上的任何安全特征，包括但不限于全息图、UV 图案、水印、凹版印刷、动感图、触觉特征；
- 不得将样张出示为身份证明、旅行证件或任何形式的官方凭证；
- 确保样张与真实证件在视觉上一眼可区分。

### 3. 密码学边界

- 本软件使用**自签名证书**生成 SOD，因此**不能**通过 Passive Authentication（PA）。这是测试卡场景的设计取舍，不是缺陷。
- 本软件不提供、也不应被期望提供：ICAO PKI 证书链校验、EAC 真实校验、PACE 认证。
- 仓库/发行包中可能包含**公开的测试密钥**。它们只能用于隔离的测试环境，**绝不能**用于任何生产系统。
- 公开仓库只包含明确标注的公开测试密钥（`PUBLIC TEST KEY — NO SECURITY VALUE`），不包含真实卡私钥；真实使用请用 `keygen --aa` / `keygen --sod` 生成并妥善保管。

### 4. 无担保

本软件按“现状”提供，不附带任何明示或默示的担保，包括但不限于适销性、特定用途适用性和不侵权担保。
作者与贡献者不对因使用本软件产生的任何直接、间接、偶然、特殊或后果性损失承担责任。

### 5. 合规责任

使用本软件即表示你确认：

- 你有权处理所使用的卡片与数据；
- 你已了解并遵守所在司法辖区关于身份证件、密码设备、个人信息保护的法律法规；
- 你自行承担因使用本软件产生的一切法律责任。

如果你所在的国家/地区限制此类工具的持有或使用，请不要下载或使用本软件。

---

## English

### 1. Permitted use

`passport-tool` (the "Software") is intended **solely** for generating, writing, reading, and testing ICAO 9303 test data on JavaCard **test cards that you own or are authorized to use**, in a controlled laboratory or development environment.

You **must not** use the Software to:

- read, copy, clone, alter, or forge any **real** identity document, passport, visa, travel permit, or government-issued credential;
- produce cards or printed specimens that could be presented as genuine documents;
- bypass border control, identity verification, or security systems;
- violate any applicable law or regulation.

### 2. Specimen marking

Any physical specimen you produce must prominently bear `TEST CARD — NOT VALID FOR TRAVEL` (or the Chinese equivalent), must not reproduce any security feature of a real document (holograms, UV, watermarks, intaglio, kinograms, tactile features), and must never be presented as proof of identity or as a travel document.

### 3. Cryptographic limitations

The Software signs SODs with a **self-signed certificate** and therefore **cannot** pass Passive Authentication (PA). This is a deliberate trade-off for test cards, not a defect. The Software does not provide, and should not be expected to provide, ICAO PKI chain validation, real EAC verification, or PACE.

Any test keys shipped with the Software are for isolated test environments only and must never be used in production.

### 4. No warranty

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE, AND NON-INFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR CONTRIBUTORS BE LIABLE FOR ANY CLAIM, DAMAGES, OR OTHER LIABILITY ARISING FROM, OUT OF, OR IN CONNECTION WITH THE SOFTWARE OR THE USE OF THE SOFTWARE.

### 5. Your responsibility

By using the Software you confirm that you are authorized to handle the cards and data involved, that you will comply with all applicable laws regarding identity documents, cryptographic devices, and personal data, and that you accept full responsibility for your use of the Software.

Do not download or use the Software if such tools are restricted in your jurisdiction.
