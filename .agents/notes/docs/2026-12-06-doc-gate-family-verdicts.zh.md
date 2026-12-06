# 把文档门禁留在 Gradle 宿主里，只收入该宿主能承载的远端规则

[English](2026-12-06-doc-gate-family-verdicts.md) | 中文

本记录逐族定下本仓库保留哪一套文档规则：`src/test/java/com/magic/firework/docs` 下的 Java 门禁，还是 `origin/docs/word-ceilings` 上 `scripts/` 下的 Node 脚本。它属于文档与工具链领域，写于 2026-12-06，且只判定规则，本次变更不搬动任何门禁。

## 问题

两条分支各自带着能跑通的一套规则，因此仓库里没有任何东西说明哪一套是标准。选错一侧的读者，要么改一处构建根本不跑的检查，要么把一个已经通过的检查再实现一遍，随后两套规则逐页漂移。没有逐族的判定，先跑到 CI（持续集成）的那条分支就会意外成为标准。M0–M3 背后的 mod（模组）实现不在本次判定范围内，这里只看文档层与工具链层。

## 决策

比较是三方的，全部从本地 ref 读取：本地 Java 门禁、`origin/docs/word-ceilings` 上的 Node 脚本加 Python 内容检查，以及 `origin/main` 上只有 Python 的变体。每一行都以四个判定之一和五条准则之一收尾，读者可以据此复核推理，不必重做这次审计。

| # | 关注点 | 本地：Java 测试 | 远端：Node 脚本 | 判定 | 依据 |
| --- | --- | --- | --- | --- | --- |
| 1 | Markdown 基底、链接与锚点 | `Markdown`、`MarkdownLinkGate`、`GithubSlug` | mdast、`verify-doc-refs.ts` | MERGE | C3 |
| 2 | 包契约 README 的六节 | `PackageReadmeGate`、`JavaPackages`、`PackageContracts` | `verify-doc-coverage.ts`、`verify-doc-homes.ts` | MERGE | C3 |
| 3 | 翻译对与一致性记录 | `BilingualPairGate`、`PairRecord`、`PairManifest`、`PairScope`、`PairSignature` | `scripts/i18n` 的四个模块、`manifest.json` | MERGE | C3 |
| 4 | 字数预算 | `DocBudgetGate`、`DocBudgets` | `verify-doc-budgets.ts`、`doc-budgets.json` | KEEP-LOCAL | C3 |
| 5 | 一行一段 | `MdWrapGate` | `verify-md-wrap.ts` | TAKE-REMOTE | C2 |
| 6 | 中文排版 | `CjkTypographyGate`、`CjkTypography` | 无 | KEEP-LOCAL | C1 |
| 7a | 首个标题等于文件名 | 无 | `verify-doc-titles.ts` | TAKE-REMOTE | C1 |
| 7b | 可验证的围栏代码块 | 无 | `verify-doc-code-blocks.ts` | TAKE-REMOTE | C1 |
| 7c | 内容格式的语义 | 无 | `verify-content-tokens.ts` | TAKE-REMOTE | C1 |
| 7d | 空 catch 要自证 | Checkstyle 的 `EmptyCatchBlock` | `verify-empty-catch.ts` | TAKE-REMOTE | C2 |
| 7e | 命令表与其脚本清单一致 | 无 | `verify-script-names.ts` | DROP-BOTH | C5 |
| 8 | Java 与编辑器风格 | `config/checkstyle/checkstyle.xml` | `config/eclipse-formatter.xml`，由 Spotless 执行 | MERGE | C3 |
| 9 | 门禁宿主与工具链 | 只有 Gradle 的 `test` | `package.json`、`tsconfig.json`、`python3`、`.githooks/pre-commit` | KEEP-LOCAL | C5 |
| 10 | 维护页集合 | doc-gates、linting、testing、failure-handling、i18n 四页 | architecture、content-format、defensive-patterns 两页、terminology、translation-prompt、i18n 四页 | MERGE | C3 |
| 11 | agent 文档与技能 | `AGENTS.md` 吸收 `README.md`、一个技能、决策记录规则 | 保留 `README.md`、多五个技能、无决策记录规则 | MERGE | C3 |

准则按顺序适用，先命中先定：

- C1：该关注点只有一侧有检查，该侧胜。
- C2：远端检查覆盖本地检查，取远端。
- C3：两侧各有对方没有的检查项，合并并逐项列出两侧缺口。
- C4：Markdown 基底跟随生存规则较多的一侧；两侧各留一半时，改为一侧解析器加另一侧的规则。
- C5：某侧要求的运行时不为其任何生存行所需，则该侧输给不需要额外运行时的一侧。

第 1 行留下什么由 C4 决定：生存规则在两侧分开，因此基底是一个解析器加另一侧的规则。解析器是 Java 读取器，因为第 9 行把宿主留在 Gradle；远端的链接规则以规则形式搬入：相对目标解析不到就失败，fragment 必须在目标页里指到某个标题。同时保留三条本地检查：`<a id>` 锚点算作标题、目标解析到仓库之外算失败、目标里带空格时报出而不是跳过。

其余合并项从远端侧补入：第 2 行取覆盖与目录归属，于是每一页都被检查或被记录理由排除，每个目录索引都列出同目录的页面，两侧各一份；第 3 行取生成区块的对齐、每侧链接的 locale 与死链、唯一合法的跨语言链接、指出哪一侧变动的记录差异，以及重新记录模式；第 8 行取 Eclipse 配置作为规范换行形式，由 Spotless 执行，使「规范」意味着一份渲染结果，而不是多种能通过的形式；第 10 行与第 11 行只在页面或技能记录了本仓库确实存在的代码时才收入。

本地侧不需要合并就守住第 4 行：只有它要求每份文档都有上限，新页面无法靠沉默通过。第 7e 行两侧都不要，因为它的对象是 `package.json`，Gradle 宿主里没有这个文件，而任何生存行都不需要 Node。

## 曾考虑的替代方案

- 全部托管到 Node 侧，按 C5 否决：它换来忠实的 CommonMark 解析与五条额外规则，代价是构建里多两个运行时、提交钩子运行前要先 `npm ci`，以及 CI 必须学会在 `./gradlew build` 之外再跑一套门禁。
- 两套并存、各留一条分支，否决：同一条规则的两种实现在任意一侧被改动时就开始分歧，贡献者跑的检查也不再等于 CI 跑的检查。
- 第 1 行可复活的条件：当 JVM 类路径上出现仍在维护的 CommonMark 解析器时，第 5 行与第 7a 至 7c 行不再依赖手写读取器，基底可以换成该解析器，而不必引入 Node。
