# 每一道文档门禁都是 Gradle 构建里的 Java 测试

[English](2026-12-06-doc-gate-family-verdicts.md) | 中文

本记录定下文档规则在这里如何执行：一个宿主、一种语言、一套命名，无论某条规则最初来自哪条分支。它属于文档与工具链领域，写于 2026-12-06，只判定执行方式，本次变更不移植任何门禁。

## 问题

三套工具链在三条分支上回答同一个问题：这里的 Java 测试跑在 `./gradlew test` 里，`origin/docs/word-ceilings` 上是 Node 与 TypeScript 脚本，`origin/main` 的 `tools/` 下是 Python 脚本。于是只存在于另一条分支、本分支没有的关注点就没有归处，而补上它最省事的办法，即抄一份脚本，会换来构建里多一个运行时、多一处定义报告格式，以及一套要教 CI 去跑的检查。

## 决策

一个宿主、一种语言：每一道文档门禁都是 `src/test/java/com/magic/firework/docs` 下的一个 Java 类，由 `./gradlew test` 运行，并通过 `./gradlew build` 到达。没有 Node，没有 Python，没有提交钩子，也没有第二条命令；构建本来就需要的 JDK 是唯一的工具链。

本分支缺少的规则族写进同一个包里的 Java，两条分支都有的族则合成一道 Java 门禁，而不是两道。命名跟随所查的对象，与脚本的叫法一致，于是 `verify-doc-refs` 是 `VerifyDocRefs`，`verify-md-wrap` 是 `VerifyMdWrap`。唯一的解析器是 `Markdown` 读取器：每道门禁都通过它读取，某个检查需要更多 CommonMark 时就扩展它，而不是再加一个解析器。

| # | 关注点 | Java 门禁 | 远端参考 | 判定 | 依据 |
| --- | --- | --- | --- | --- | --- |
| 1 | 目录内的链接与锚点 | `VerifyDocRefs` | `verify-doc-refs.ts` | MERGE | C3 |
| 2 | 包契约 README 的六节 | `VerifyPackageReadmes` | 无 | KEEP | C1 |
| 3 | 每一页都被检查或被排除 | `VerifyDocCoverage` | `verify-doc-coverage.ts` | PORT | C1 |
| 4 | 目录归处可由索引页抵达 | `VerifyDocHomes` | `verify-doc-homes.ts` | PORT | C1 |
| 5 | 翻译对及其记录 | `VerifyTranslationPairing` | `scripts/i18n` 的四个模块 | MERGE | C3 |
| 6 | 字数预算 | `VerifyDocBudgets` | `verify-doc-budgets.ts` | KEEP | C3 |
| 7 | 一行一段 | `VerifyMdWrap` | `verify-md-wrap.ts` | ADOPT | C2 |
| 8 | 中文排版 | `VerifyCjkTypography` | 无 | KEEP | C1 |
| 9 | 首个标题等于文件名 | `VerifyDocTitles` | `verify-doc-titles.ts` | PORT | C1 |
| 10 | 围栏代码块可验证 | `VerifyDocCodeBlocks` | `verify-doc-code-blocks.ts` | PORT | C1 |
| 11 | 内容格式的语义 | `VerifyContentTokens` | `verify-content-tokens.ts` | PORT | C1 |
| 12 | 空 catch 要自证 | `VerifyEmptyCatch` | `verify-empty-catch.ts` | MERGE | C2 |
| 13 | 命令表与已注册任务一致 | `VerifyScriptNames` | `verify-script-names.ts` | PORT | C1 |
| 14 | Java 与编辑器风格 | Checkstyle 加 Spotless | `config/eclipse-formatter.xml` | MERGE | C3 |
| 15 | 门禁宿主与工具链 | 只有 Gradle 的 `test` | `package.json`、`tsconfig.json`、`python3` | KEEP | C5 |

判定说明该关注点在这里怎么落地：

- KEEP：Java 门禁就是规则本身，不从另一条分支取任何东西。
- MERGE：Java 门禁保留自己的检查，并收下另一条分支新增的那些。
- ADOPT：该族保留自己的 Java 门禁，但用另一条分支的规则文本替换自己的。
- PORT：目前还没有门禁，表里的名字就是它落地时采用的名字，于是缺失的门禁不会读成一个通过的页面。

依据按顺序适用，先命中先定：

- C1：只有一条分支有该检查，那条分支的规则就是规则。
- C2：另一条分支的规则覆盖了本条，于是取它的文本。
- C3：两侧各有对方没有的检查，于是一道门禁承载两者。
- C4：Markdown 基底跟随规则留存较多的一条分支；两侧各留一半时，用一个解析器加另一条分支的规则。
- C5：某套工具链需要的运行时不是构建已有的，它就输给不需要额外运行时的那套。

各条合并与采用带来什么：

- `VerifyDocRefs` 保留自己的三条检查：`<a id>` 锚点算作标题、目标解析到仓库之外算失败、目标里带空格时报出而不是跳过；并把读取器扩展到完整解析白送的那些结构，即 setext 标题、autolink、嵌套列表里的链接。
- `VerifyMdWrap` 采用段落规则，于是 setext 标题与两行 HTML 块不再是误报，而引用块里的惰性续行开始被算作违规。
- `VerifyTranslationPairing` 保留规范记录，以及把 `.agents/notes/` 下决策记录纳入的范围，并收下生成区块对齐、每侧链接的 locale 与死链、唯一合法的跨语言链接、指出哪一侧变动的差异，以及重新记录模式。
- `VerifyEmptyCatch` 承载空 catch 规则，因此空 catch 必须把参数命名为 `ignored` 并说明为什么不需要处理；那个只要有任何注释就放行的 Checkstyle 模块不能顶替它。
- 第 14 行按两个工具各自看得见的东西分工。Checkstyle 保留命名、import 与禁用 API 这几个族；Eclipse 配置成为规范换行形式，由 Spotless 执行，使「规范」意味着一份渲染结果，而不是多种能通过的形式。
- 第 13 行在本构建里保留自己的对象：`AGENTS.md` 里的命令表与 `build.gradle` 注册的任务必须互相点名。

上列六行 PORT，以及上文某道门禁尚未实施的检查项，在这棵工作树里都还没有落地。表格与那份清单陈述的是规则集合；把它们移植进来的那次变更，才让工作树与之一致。

本决策只管执行与命名，不管内容。页面集合仍按本分支的来，包括四篇 how-to、四篇 i18n、一个技能、决策记录规则；另一条分支的页面只在它记录的代码一并到来时才收。

## 曾考虑的替代方案

- 保留 Node 脚本、与 Gradle 并列运行，按 C5 否决：它换来忠实的 CommonMark 解析与表里已有的五条规则，代价是构建里多两个运行时、钩子运行前先要 `npm ci`，以及 CI 必须学会在 `./gradlew build` 旁边再跑一套门禁。
- 两套规则各留一条分支，否决：同一条规则的两种实现在任意一侧被改动时就开始分歧，贡献者跑的检查也不再等于 CI 跑的检查。
- 第 1 行与第 7 行的复活条件：当 JVM 类路径上出现仍在维护的 CommonMark 解析器时，`VerifyDocRefs` 与 `VerifyMdWrap` 改为读真实语法树而不读面向行的读取器，表里其余各行不变。
