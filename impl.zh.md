# 双语文档的实现方案

[English](impl.md) | 中文

## 摘要

本文规定如何实现 [intent.zh.md](intent.zh.md) 描述的机制：模块划分、数据、算法、命令行状态，以及让每条不变式响亮失败的测试。本文给参数与约定，不给特定仓库的策略；范围清单与预算属于实现该机制的仓库。

## 模块划分

解析与比较放在纯模块里，命令行包装层独占所有读写。

| 模块 | 负责 | 副作用 |
| --- | --- | --- |
| `translation-pairing.ts` | 发现范围、生成区域语法、结构签名、解析助手 | 无 |
| `translation-pairing-record.ts` | section 切分、哈希、记录的解析、渲染与 diff | 无 |
| `translation-links.ts` | locale 感知的链接解析与字节保真重写 | 读取仓库 |
| `verify-translation-pairing.ts` | 命令行状态、遍历语料、退出码 | 读写 |
| `translation-brief.ts` | 恢复上次确认状态、产出最小更新简报 | 读取 git 历史 |
| `translation-prompt.ts` | 模板渲染与响应解析 | 无 |

## 数据模型

整个机制由五个值承载；没有任何东西按文件内容建索引。

```ts
interface PairPaths { source: string; zh: string; meta: string }
type SectionHashes = { en: string; zh: string }
type Record = ReadonlyMap<string, SectionHashes>
interface Region { slug: string; begin: number; end: number; text: string }
```

## Section 哈希

在每个标题处切分两侧，把第 `i` 个 section 与第 `i` 个 section 配对，标题数量不同就拒绝继续。

每侧对自己顶层块按换行拼接后求哈希，排除围栏代码块与生成区域，因为结构签名已经要求这两类内容两侧相同。

```ts
function sectionHash(blocks: string[]): string {
  return createHash('sha256').update(blocks.join('\n')).digest('hex').slice(0, 16)
}
```

section 以英文标题路径为键，路径由标题 slug 的深度栈拼成；同一路径重复出现时追加 `~2`、`~3` 等后缀。

两侧都没有剩余块的 section 不产生条目，因此只放代码的 section 永远不会冲突。

frontmatter 不算 section：只把它哈希进开头的 `/` 条目，这样翻译标题会被发现，而 section 键保持稳定。

记录文本保持规范形态：固定的头部注释、每个 section 一个键、恰好两行哈希，于是手工修改与重排会失败而不是通过。

```yaml
/architecture/seams:
  en: 1d425c445bfcc931
  zh: 834d486f88e68edf
```

## 链接归一化

对同一个目标，英文侧链接 `foo.md`，中文侧链接 `foo.zh.md`，所以两侧在哈希或签名比较之前都先归一化到同一个语义目标。

只在可证明不改变解析结果时接受重写：完整、无 title、与其 opener 同行的 destination，且原文与替换文本都只落在 `[A-Za-z0-9._/:#%-]` 之内。

当重写无法证明是解析中性时，重新解析归一化后的文本，而不是平移节点偏移量。

```ts
normalizeLinkEdits(markdown, tree, context): { content: string; edits: Edit[] }
// accept an edit only when isParseNeutralEdit() holds; otherwise re-parse
```

## 结构签名

按文档顺序收集五个序列，逐元素比较；出现分歧时报告第一个不同位置的下标与两侧的值。

| 字段 | 从哪收集 | 比较方式 |
| --- | --- | --- |
| 标题 | 每个标题的层级 | 序列相等 |
| 代码 | 每个围栏的 info string 与正文 | 字节相等 |
| 表格 | 行数与列数 | 序列相等 |
| 列表 | 种类、起始编号、条目数 | 序列相等 |
| 链接 | 解析后的仓库内路径加 query 与 fragment | 序列相等 |

按节点偏移排除语言切换行，让唯一合法的跨语种差异不再算作差异。

比较之前先把引用式链接解析到它的定义，使 `[x][ref]` 与 `[x](url)` 得到同一个结果。

不收集标题文本、链接文本、段落数量与 section 内部的块顺序：那些属于作者。

## 生成区域

区域以 `<!-- BEGIN GENERATED <slug> -->` 开始，以 `<!-- END GENERATED <slug> -->` 结束，两者各自独占一行。

拒绝没有开头的结束标记、没有结尾的开始标记、嵌套的开始标记、slug 不匹配，以及任何看起来像标记却解析不成的行。

区域的渲染也走解析它的那个模块，因此生成器与检查不可能对"什么算区域"产生分歧。

要求两侧在链接 locale 归一化之后字节相同，并把所有需要翻译的正文放在标记之外。

## 发现与完整性

1. 在任意层级大小写不敏感地匹配 `readme(\.md|\.zh\.md|\.i18n\.yaml)`，加上指定的根文档。
2. 纳入文档根、决策记录根与包源码根下的每一份文档。
3. 排除依赖树、构建产物、vendor 源码与冻结归档。
4. manifest 只保留排除清单，不留逐文件上线条目。
5. 用 `.zh.md` 文件与 `.i18n.yaml` 记录的并集构造配对锚点，于是删掉一半的配对能从任一残留物抓到。
6. 已排除配对的文档出现对侧时报错，范围内每个源缺少对侧也报错。

任何已存在的配对都要求三元组完整：缺记录是违规，不是隐性确认。

## 命令行状态

五种调用各自有范围与失败码，使窄范围运行不会被读成全库通过。

| 调用 | 范围 | 失败行为 |
| --- | --- | --- |
| 无参数 | 全部范围内源与配对锚点 | 以退出码 1 结束，每条违规一行 |
| `--list` | 同上 | 永不失败；打印状态与计数 |
| 指名配对 | 仅指名的配对 | 锚点被排除或不存在时退出码 2 |
| `--write <pair...>` | 指名的配对，可创建记录 | 缺少对侧时退出码 2 |
| `--cached <files>` | 仅给定的记录 | 违规时退出码 1 |

```sh
verify-translation-pairing                 # whole corpus, exit 1 on violation
verify-translation-pairing --list          # report only, never fails
verify-translation-pairing <pair...>       # named pairs, exit 2 on misuse
verify-translation-pairing --write <pair>  # re-record, requires explicit names
verify-translation-pairing --cached <file> # staged records, pre-commit
```

在指名运行的成功消息里说明全库运行仍然适用。

## 记录与恢复

1. 读取指名配对的两侧；任一侧不可读就立即失败。
2. 从当前内容计算记录，绝不从上一份记录计算。
3. 渲染规范文本；已经一致时跳过写入。
4. 写入记录，然后要求同一次改动里完整检查通过。
5. 出现偏差时，从"内容能产生当前记录条目"的最新提交恢复上一次确认的文本，并在最窄可映射的粒度上修改对侧。

恢复流程只在显式请求下运行，且绝不允许整体重写任一份文档。

## 失败处理

- 对侧不可读时在任何写入之前抛出；不会有半份记录落盘。
- 标题数量不匹配时抛出，并带上两侧的数量与路径。
- 区域标记畸形时抛出，绝不静默修复。
- 无法证明解析中性的重写退回重新解析；绝不凭猜测平移偏移量。
- 已排除配对的文档出现对侧时只报告；检查永不删除多余的文件。
- 指名锚点不存在时退出码 2，让误用与违规保持可区分。

## 测试义务

每个纯模块都带能在结果错误时失败的测试，因为这类缺陷否则会静默通过。

1. 缺少对侧的源让全库运行失败，并被报告为缺失。
2. 只改一侧时失败，并指出变更的 section 与变更的那一侧。
3. 两个分支修改不同 section 时留下互不相干的记录行，合并不冲突。
4. 用了错误 locale 的链接失败，并给出行号与期望目标。
5. 哈希全对但格式非规范的记录失败。
6. 生成区域在 locale 路径之外有差异时失败，只有 locale 路径不同时通过。
7. 已排除配对的文档出现对侧或记录时失败。

每条失败消息配一个反例，并先制造该违规再相信这项检查。

## 实施顺序

1. 发现与配对锚点，连同 manifest。
2. section 切分与记录，加上规范渲染。
3. 结构签名。
4. 链接归一化与它的解析中性守卫。
5. 生成区域与它的语法。
6. 命令行状态与退出码。
7. 恢复简报，置于显式请求之后。

在第 4 步之后停下来，对整个语料跑一遍检查，再开始做恢复；一个能正确报告的机制，在没有修复路径时就已经有用。
