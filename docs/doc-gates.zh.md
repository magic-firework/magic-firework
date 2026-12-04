# 文档门禁

[English](doc-gates.md) | 中文

六项检查在 `./gradlew test` 里运行，因此 `./gradlew build` 与 CI 会在文档坏掉时失败，不需要再记第二条命令。本页说明每项检查强制什么、失败怎么读，以及它有意留给评审的部分。这些检查服务的标准见 [AGENTS.md](AGENTS.md)。

## 六项门禁

| 门禁 | 检查什么 | 失败意味着 |
| --- | --- | --- |
| G1 链接 | 每个相对链接、图片与引用定义都能解析，无论它出现在散文、列表、引用块还是 HTML 行里；`#fragment` 指向真实的标题锚点或 `<a id>` | 读者点进 404，或者在页面里落不到任何位置 |
| G2 包契约 | 每个 Java 包都有 `README.md`，六个章节的名称与顺序正确，Summary 不超过 100 词，Model Experience 形式与登记一致 | 包的契约缺失，或者形状已经漂移 |
| G3 双语配对 | 三个同级文件、语言切换行、镜像的结构签名，以及与两侧内容一致的记录 | 一侧被改了而另一侧没跟，或者这一对从未被确认 |
| G4 字数预算 | 每份文档都在 `DocBudgets` 登记，其英文侧按词数不超上限；中文对应文件继承同一上限 | 页面越过了护栏，或者新页面跳过了这个决定 |
| G5 段落换行 | 一个段落一个物理行，覆盖散文、引用块与列表续行 | 被硬换行的段落无法与译文对齐 |
| G6 中文排版 | 无全角字母数字、中英与数字两侧留半角空格、中文用全角标点、第二人称统一用「你」 | 中文侧读起来像机器转写 |

## 读失败信息

每条违例都给出文件名与行号；字符级规则再补上列号，并抄出出事位置前后的文字。

- `docs/x.md:42  ../docs/nope.md  target file does not exist`——改路径或补文件。
- `docs/x.md:42  ../docs/nope.md  resolves outside the repository`——链接跑到仓库之外，改成指向受版本控制的文件。
- `docs/x.md:42  my file.md  a link target may not contain a space; wrap it in <...> or write %20`——带空格的目标在任何 Markdown 阅读器里都不是链接，因此门禁直接报这个目标，而不是跳过它。
- `docs/x.md:42  #anchor  no heading or <a id> in docs/y.md declares that anchor`——目标里没有这个锚点。先看目标的标题文字，再改链接。
- `src/main/java/.../README.md:12  section 2 is "Semantics"; the contract's six sections are [...]`——与消息打印的六个名字对照；章节改名属于契约变更，不是笔误。
- `docs/x.zh.md:14  structure token 7 does not mirror docs/x.md:12: English has list bullet 1 3, Chinese has list bullet 1 2`——两侧在这个 token 上分叉，计数按文档顺序覆盖标题层级、围栏代码块、表格、列表与链接，两条行号都会打印出来供对照。
- `docs/x.i18n.yaml:8  section "/usage" no longer matches the pair (the English side changed)`——记录会说明是哪一侧动了，并打印应当粘贴的规范记录。
- `docs/x.zh.md:14  section "/usage" is in the pair but missing from docs/x.i18n.yaml`——粘贴门禁打印的那份记录。
- `docs/x.md:142  1201 words exceeds the ceiling of 900`——越过上限就发生在这一行；先把内容搬回它该在的地方，再考虑压缩。
- `docs/x.md:12  hard-wrapped paragraph continues on lines 13-15`——把段落接回去；连续折行只报一次，位置在段首。
- `docs/x.zh.md:12:34  a Han character touches a Latin letter or digit; leave one half-width space ("用Fabric")`——补一个半角空格；列号与引文就是出事的那处字符。

有两类消息保留文件级，两种都会说明原因。目标尚不存在——中文对应文件、`.i18n.yaml`、缺失的包 `README.md`——报在要创建的路径上。注册表条目指向不存在的目标，包括 `PairManifest`、`DocBudgets` 与 `PackageContracts.TERSE`，报在失效的键名上，因为真正要改的那一行在 Java 里。

## 修复一对文档

1. 先改你正在写的那一侧，再按 [translation-rules.md](i18n/translation-rules.zh.md) 让另一侧说同一件事。
2. 运行 `./gradlew test --tests "com.magic.firework.docs.*"`，读出门禁打印的记录。
3. 用打印内容替换 `.i18n.yaml`，其他什么都不要动。
4. 再运行一次同一条命令；记录与内容一致、结构镜像之后，这一对就是绿的。

## 门禁判不了什么

- 含义：哈希只确认这一对在这些内容上被评审过，不确认译文正确。
- 术语与语气：一个术语可以写得前后一致，却仍然是错的术语。
- 列表与表格顺序、非规范编号、强调标记，以及散文中行内代码的位置。
- 中文规则交给读者的排版：顿号、破折号、专有名词大小写。
- 写成 HTML 的 `<a href>` 链接：只有 `[text](target)` 这种形式会被解析。

## 运行单个门禁

```sh
./gradlew test --tests "com.magic.firework.docs.*"   # the six documentation gates only
./gradlew build                                      # everything, including the coverage gate
```

门禁读的是工作区，所以改完文档 `test` 就会过期并重跑，没有缓存要清。
