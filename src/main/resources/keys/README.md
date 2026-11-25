# PUBLIC TEST KEYS — NO SECURITY VALUE

这个目录里的密钥是**公开的测试密钥**，随项目一起分发，用于 `quick-starter` 的样例和
本地联调。它们不具备任何安全价值，任何拿到本仓库的人都可以使用同一组密钥。

- 不要用这些密钥保护真实数据；
- 不要把真实卡片的 GP 密钥、AA 私钥或 SOD 私钥放进本目录；
- 真实测试卡请用 `passport-tool keygen --aa` / `keygen --sod` 生成自己的密钥；
- 如果要在团队内区分不同卡片，给每组测试密钥加前缀并记录 SHA-256 指纹。

## 文件与指纹

| 文件 | 用途 | SHA-256 |
|---|---|---|
| `aa_private.der` | AA 测试私钥（PKCS#8） | `8defc8b2425f236a48c8930fd265e617afddef577a2770ec71c1eb60a8be8fd2` |
| `aa_public.der` | AA 测试公钥（X.509） | `658a979b4178d21f6c1d25ef772ba1c66c6b53067fbcdc5cdaeccd879c70a334` |
| `sod_private.der` | SOD 自签名测试私钥 | `35c0bbe26adb1e370f785d18cbdbd7dce9d6ba11af9f5b53a878e03fbb3324cc` |
| `sod_cert.der` | SOD 自签名测试证书 | `27fe2ff54c70edf4c8cb87045539d66b78eebf4176ac003e8fb2f9a15191d968` |
| `sod_public.der` | SOD 测试公钥 | `d9a63255fea369f778a756d6c9bd1a081527875dffe9aa92f80d12ba92ecb1d1` |
| `quickstart/release/sod.bin` | 用上述证书签名的样本 SOD | `2cea706c7f8e57079ec43e4e5c32c29a81e0452cc58da7a83b7b089da26e3e43` |

`sod_cert.der` 的 Subject 必须是：

```
CN=TEST ONLY - Passport Test CA 001, OU=Test Card, O=Not a real authority, C=XX
```

如果它包含任何真实国家机构名称，请重新执行 `keygen --sod` 并重新生成样本 SOD。

## 为什么带一套完整样本

ePassport 的 LDS 结构、BAC、SOD 对第一次接触的人并不直观。`quick-starter` 提供一套
**完整、可跑通**的模拟数据（DG1/2/11/12/15、EF.COM、SOD、MRZ、人像），让使用者可以先
`lds parse` 看结构，再换自己的数据。样本只用于测试，不对应任何真实人员。

## 许可

密钥本身不受版权保护；随项目按根目录 `LICENSE`（Mulan PSL v2）分发。
