# 双语文档

[English](README.md) | 中文

本仓库除 agent 指令之外的每一份文档都同时维护英文与简体中文。本页定义配对契约与执行它的门禁；[translation-rules.md](translation-rules.zh.md) 说明怎么翻译，[terminology.md](terminology.md) 是术语权威，[style-samples.md](style-samples.md) 负责校准语气。

## 配对契约

- 两种语言地位相同。一次改动可以先落在任意一侧，另一侧从它翻译而来。两个文件谁也不高于谁，把它们绑在一起的是"必须说同一件事"。
- 一对是同一目录下的三个同级文件——`foo.md`、`foo.zh.md` 与 `foo.i18n.yaml`。没有 locale 目录，没有中英混排文件，一对整体合并。
- `foo.i18n.yaml` 是一致性记录。它按标题分节，为仍然承载正文的每一节各存一个哈希，两侧各一。改动一侧却不重录，门禁就会失败，因此记录的 diff 就是"我确认这两份说的一致"这句可审阅的话。
- 语言切换行是标题之后的第一行：英文侧写 `English | [中文](foo.zh.md)`，中文侧写 `[English](foo.md) | 中文`。
- 结构镜像：标题层级与顺序、列表种类与项数、表格形状、围栏代码块逐字节一致、链接目标与 fragment 完全相同。段落边界允许不同，因为两种语言可能需要不同的切分，结构签名也不统计段落数。
- 两侧都保持一个段落一个物理行，与换行门禁对每份文档的要求一致。

## 门禁查什么

`./gradlew test` 对每一份在范围内的文档运行双语门禁。它会报告缺少对侧、缺少记录或记录过期、缺少切换行，以及任何没有镜像的结构 token。两侧还会各自受检：指向范围内的相对链接必须写本侧的文件，它的目标必须存在，`<!-- BEGIN GENERATED slug -->` 生成区必须成对、slug 一致，并且两侧内容相同。记录过期时，它把规范文件打印出来供粘贴；门禁从不写文件。

极限要说清楚：门禁绿只说明"在这份内容上确认过一致"，不说明译文好。哈希与结构判不了含义、术语与语气，那一半归评审。

## 范围与豁免

在范围内：`docs/` 下全部文档、`.agents/notes/` 下仍然有效的决策记录、`.agents/skills/` 下的文档，以及每个包的 `README.md`。

豁免项各自在 `PairManifest` 里写明理由：agent 指令（`AGENTS.md`、`docs/AGENTS.md`、`.agents/notes/AGENTS.md`）、全部 skill 文档，以及本来就是双语同文件的 [terminology.md](terminology.md) 与 [style-samples.md](style-samples.md)。被豁免的文档不得携带对侧。

## 分工

日常改动一次翻完变更内容，依据 [terminology.md](terminology.md) 与最近的[语气样例](style-samples.md)，绝不整篇重译，因为整篇重译会把旧文已经通过的评审丢掉。

评审负责含义、术语、语气，以及门禁判不了的那些排版规则。评审对某个译法作出决定时，要更新 [terminology.md](terminology.md)，而不是只改手上这一份。
