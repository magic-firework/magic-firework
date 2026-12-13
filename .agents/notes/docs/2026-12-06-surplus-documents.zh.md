# 另一条分支的文档只随它记录的代码或规则到来

[English](2026-12-06-surplus-documents.md) | 中文

本记录定下本仓库从另一条分支收哪些文档、把哪些留在原处。它属于文档与工具链领域，写于 2026-12-06；它只判定文档，页面在这里如何被检查定在 [门禁族](2026-12-06-doc-gate-family-verdicts.zh.md)。

## 问题

两条分支带着本分支没有的文档：`origin/docs/word-ceilings` 在本分支的集合之外另有十一个页面与技能，`origin/main` 又自带四个文件。整体照收，等于把它们描述的代码、或本仓库已有事实的第二份拷贝一并搬进来，两者都会漂移。放着不定，下一个读者会手工抄一份进来，第二份拷贝照样出现。

## 决策

一篇文档只在两个条件同时成立时到来：它记录的代码或规则在同一次变更里到达，且文档以完整三件套落地，即英文侧、中文对应文件、一致性记录，并带上 `DocBudgets` 里的上限与读它的那道门禁。一条 NOT-TAKEN 只在它点名的归属仍然持有该事实时成立；读者在那个归属处读不到，就重开这一行。

| 文档 | 判定 | 事实所在，或何时到来 |
| --- | --- | --- |
| `README.md` 及其配对与记录 | NOT-TAKEN | 构建与要求写在 `AGENTS.md` 的 Commands 与 CI 段落；许可证是 `LICENSE`，由它的 vendor 规则点名；提交钩子属于本仓库不携带的宿主 |
| `docs/architecture.md` | TAKEN | 随陈述其依赖方向的内容系统到来 |
| `docs/content-format.md` | TAKEN | 随内容系统到来；`src/main/resources/schemas` 下的 schema 是它的结构一半 |
| `docs/defensive-patterns/README.md`、`general.md` | NOT-TAKEN | 该目录唯一拥有的规则即空 catch，写在 `docs/linting.md`；第二个缺陷类才是创建该目录的理由 |
| `docs/terminology.md` | NOT-TAKEN | `docs/i18n/terminology.md` 是唯一的那张表 |
| `docs/i18n/translation-prompt.md` | NOT-TAKEN | 另一条分支模型调用的提示词；这里的做法是技能的 `references/translation-quality.md` |
| `.agents/skills/code-review/` | NOT-TAKEN | `AGENTS.md` 的提交与拉取请求规则，以及 `docs/AGENTS.md` 的 slop 清单 |
| `.agents/skills/commit-policy/` | NOT-TAKEN | `AGENTS.md` 的提交与拉取请求规则 |
| `.agents/skills/pre-push-checks/` | NOT-TAKEN | `AGENTS.md` 的 Commands 与 Run relevant checks locally 两节 |
| `.agents/skills/postmortem/` | NOT-TAKEN | 这里没有记录「发生了什么」的页面类别，`docs/AGENTS.md` 的分层表没有它的归属，补上这个归属是另一个决定 |
| `.agents/skills/dsh-trim-cot-leakage/` | NOT-TAKEN | 从另一个项目导入：它的示例引用了这里不存在的路径与工具 |
| `CHANGELOG.md` | NOT-TAKEN | 1.0 之前没有发布版本；第一条记录属于创建它的那次发布 |
| `comments.md`、`constraints.md` | NOT-TAKEN | Python 合规脚本的参数；活下来的规则在 `docs/linting.md` 与 Checkstyle 配置里 |
| `docs/engineering-review.md` | NOT-TAKEN | 另一条分支代码的评审快照；这里的决策住在 `.agents/notes/` |

两种判定在用：

- TAKEN：该文档连同赋予它对象的代码一起到来，且以完整三件套落地。
- NOT-TAKEN：该事实在这里已经有归属，第二份拷贝会与那个归属漂移。

带来内容系统的那次合并也把其余每一行都带了进来，因为合并无法拒绝另一方新增的文件；本次改动又把它们删掉，因此每条 NOT-TAKEN 都是评审者看得见的一次删除，而不是没人执行的判定。这里不改动门禁的构成；那些由[门禁记录](2026-12-06-doc-gate-family-verdicts.zh.md)决定。

## 曾考虑的替代方案

- 全收再逐个存废：每个页面要两个文件加一份记录，去承载本分支还没有的代码的事实，而 `docs/terminology.md` 会在第一次编辑时与 `docs/i18n/terminology.md` 分叉。
- 只收 `defensive-patterns`，因为空 catch 门禁引用了它：规则只需要一个归属，而 `docs/linting.md` 已经是 Java 规则的归属，第二个归属正是本记录要禁止的。
- 复活条件：某条 NOT-TAKEN 的归属变得沉默时重读该行；Python 校验器离开后内容 JSON schema 已没有 Java 校验器，因此点名 `docs/linting.md` 承载脚本参数的那一行最先需要重读。
