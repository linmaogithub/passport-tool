## 这个 PR 做了什么

<!-- 一句话说明 -->

## 动机 / 关联 issue

Closes #

## 改动类型

- [ ] 缺陷修复
- [ ] 新功能
- [ ] 重构（不改变行为）
- [ ] 文档
- [ ] 测试 / CI

## 如何验证

<!-- 命令、期望输出、hexdump 对比等；请使用虚构数据 -->

```bash
mvn -B verify
```

## 是否影响现有卡片/数据格式

- [ ] 否
- [ ] 是（请说明：需要重新生成哪些文件、是否要重新写卡）

## 检查清单

- [ ] 没有提交真实证件数据、个人信息、密钥或 `release*/`
- [ ] 新增/修改的代码有测试覆盖（或说明为什么无法测试）
- [ ] `mvn -B verify` 通过
- [ ] 更新了 `CHANGELOG.md`（如适用）
- [ ] 没有新增 `System.exit` / `printStackTrace` / `throws Exception`
- [ ] `passportapplet/` 的改动保留 LGPL 版权头
