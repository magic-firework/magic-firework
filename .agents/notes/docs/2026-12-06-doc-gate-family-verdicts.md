# Every documentation gate is a Java test in the Gradle build

English | [中文](2026-12-06-doc-gate-family-verdicts.zh.md)

This record settles how documentation rules are enforced here: one host, one language, one naming scheme, whichever branch a rule first arrived on. It belongs to the documentation and toolchain area, it is written 2026-12-06, and it judges enforcement only — this change ports no gate.

## Problem

Three toolchains answer the same question on three branches: Java tests inside `./gradlew test` here, Node and TypeScript scripts on `origin/docs/word-ceilings`, and Python scripts under `tools/` on `origin/main`. A family that exists on another branch and not here therefore has no home, and the cheapest way to close it — copy the script — buys a second runtime inside the build, a second place where a report shape is defined, and a check CI has to be taught to run.

## Decision

One host and one language: every documentation gate is a Java class in `src/test/java/com/magic/firework/docs`, run by `./gradlew test` and reachable through `./gradlew build`. There is no Node, no Python, no commit hook and no second command; the JDK the build already needs is the only toolchain.

A rule family this branch lacks is written in Java in that same package, and a family both branches carry becomes one Java gate rather than two. Naming follows the subject the way the scripts name it, so `verify-doc-refs` is `VerifyDocRefs` and `verify-md-wrap` is `VerifyMdWrap`. The one parser is the `Markdown` reader: every gate reads through it, and a check that needs more of CommonMark extends it rather than adding a second parser.

| # | Concern | Java gate | Remote reference | Disposition | Basis |
| --- | --- | --- | --- | --- | --- |
| 1 | Directory links and anchors | `VerifyDocRefs` | `verify-doc-refs.ts` | MERGE | C3 |
| 2 | Package contract README, six sections | `VerifyPackageReadmes` | none | KEEP | C1 |
| 3 | Every page is checked or excluded | `VerifyDocCoverage` | `verify-doc-coverage.ts` | PORT | C1 |
| 4 | Folder homes reachable by index | `VerifyDocHomes` | `verify-doc-homes.ts` | PORT | C1 |
| 5 | Translation pair and its record | `VerifyTranslationPairing` | four `scripts/i18n` modules | MERGE | C3 |
| 6 | Word budgets | `VerifyDocBudgets` | `verify-doc-budgets.ts` | KEEP | C3 |
| 7 | One paragraph per line | `VerifyMdWrap` | `verify-md-wrap.ts` | ADOPT | C2 |
| 8 | Chinese typography | `VerifyCjkTypography` | none | KEEP | C1 |
| 9 | First heading names the file | `VerifyDocTitles` | `verify-doc-titles.ts` | PORT | C1 |
| 10 | Fenced blocks are verifiable | `VerifyDocCodeBlocks` | `verify-doc-code-blocks.ts` | PORT | C1 |
| 11 | Content-format meaning | `VerifyContentTokens` | `verify-content-tokens.ts` | PORT | C1 |
| 12 | Empty catch explains itself | `VerifyEmptyCatch` | `verify-empty-catch.ts` | MERGE | C2 |
| 13 | Command table and registered tasks agree | `VerifyScriptNames` | `verify-script-names.ts` | PORT | C1 |
| 14 | Java and editor style | Checkstyle plus Spotless | `config/eclipse-formatter.xml` | MERGE | C3 |
| 15 | Gate host and toolchain | Gradle `test` alone | `package.json`, `tsconfig.json`, `python3` | KEEP | C5 |

A disposition says what happens to the family here:

- KEEP — the Java gate is the rule; nothing comes from the other branch.
- MERGE — the Java gate keeps its checks and takes the ones the other branch adds.
- ADOPT — the family keeps its Java gate and takes the other branch's rule text in place of its own.
- PORT — no gate exists yet, and the name in the table is the one it takes, so a missing gate never reads as a passing page.

The basis applies in order and the first hit decides:

- C1 — one branch has the check, so that branch's rule is the rule.
- C2 — the other branch's rule covers this one, so its text is taken.
- C3 — each branch checks something the other does not, so one gate carries both.
- C4 — the Markdown base follows the branch keeping more rules; an even split means one parser plus the other branch's rules.
- C5 — a toolchain needing a runtime the build does not already have loses to the one needing none.

What each merge and adopt carries:

- `VerifyDocRefs` keeps three checks of its own — an `<a id>` anchor counts as a heading, a target resolving outside the repository fails, a target holding a space is reported rather than skipped — and extends the reader to what a full parse gives for free: setext headings, autolinks, a link inside a nested list.
- `VerifyMdWrap` takes the paragraph rule, so a setext heading and a two-line HTML block stop being false positives while a lazy blockquote continuation starts being one.
- `VerifyTranslationPairing` keeps the canonical record and the scope that includes decision records under `.agents/notes/`, and takes generated-region parity, per-side link locale and dead targets, the single legal cross-locale link, deltas that name the side that moved, and a re-record mode.
- `VerifyEmptyCatch` carries the empty-catch rule, so an empty catch names the parameter `ignored` and says why nothing is required; the Checkstyle module that accepts any comment does not stand in for it.
- Row 14 splits by what each tool can see. Checkstyle keeps naming, imports and the banned-API families; the Eclipse profile becomes the canonical wrapping, run by Spotless so canonical means one rendered form instead of many that pass.
- Row 13 keeps its subject on this build: the command table in `AGENTS.md` and the tasks `build.gradle` registers must name each other.

Neither the six PORT rows nor a check listed above that its gate does not yet enforce is in place in this tree. The table and that list state the rule set; the change that ports them is the change that makes the tree match.

This decision covers enforcement and names, not content. The page set stays this branch's — the four how-tos, the four i18n pages, one skill, the notes rules — and a page from another branch arrives only with the code it documents.

## Alternatives considered

- Keep the Node scripts and run them beside Gradle, rejected on C5: it buys a faithful CommonMark parse and five rules that are already in the table, at the price of two runtimes inside the build, an `npm ci` before a hook can run, and gates CI must be taught beside `./gradlew build`.
- Two rule sets, one per branch, rejected because two implementations of one rule diverge the first time either is edited, and the gate a contributor runs stops matching the gate CI runs.
- Revisit rows 1 and 7 when a maintained CommonMark parser is on the JVM classpath: `VerifyDocRefs` and `VerifyMdWrap` then read a real tree instead of a line-oriented reader, and nothing else in the table changes.
