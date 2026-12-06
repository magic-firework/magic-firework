# Every documentation gate is a Java test in the Gradle build

English | [中文](2026-12-06-doc-gate-family-verdicts.zh.md)

This record settles how documentation rules are enforced here: one host, one language, one naming scheme. It belongs to the documentation and toolchain area, is written 2026-12-06, and judges enforcement only; every gate it names is in place, and each change that landed one made the tree match its row.

## Problem

Three toolchains answer the same question on three branches: Java tests inside `./gradlew test` here, Node and TypeScript scripts on `origin/docs/word-ceilings`, and Python scripts under `tools/` on `origin/main`. A family that exists on another branch and not here has no home, and the cheapest way to close it — copy the script — buys a second runtime in the build and a check CI must be taught to run.

## Decision

One host and one language: every documentation gate is a Java class in `src/test/java/com/magic/firework/docs`, run by `./gradlew test` and reachable through `./gradlew build`. There is no Node, no Python, no commit hook and no second command; the JDK the build already needs is the only toolchain.

A rule family this branch lacks is written in Java in that same package, and a family both branches carry becomes one Java gate rather than two. Naming follows the subject the way the scripts name it, so `verify-doc-refs` is `VerifyDocRefs` and `verify-md-wrap` is `VerifyMdWrap`. The one parser is the `Markdown` reader, and a check needing more of CommonMark extends it.

| # | Concern | Java gate | Remote reference | Disposition | Basis |
| --- | --- | --- | --- | --- | --- |
| 1 | Directory links and anchors | `VerifyDocRefs` | `verify-doc-refs.ts` | MERGE | C3 |
| 2 | Package contract README, six sections | `VerifyPackageReadmes` | none | KEEP | C1 |
| 3 | Every page is read by a gate | `VerifyDocCoverage` | `verify-doc-coverage.ts` | KEEP | C1 |
| 4 | A folder is reachable through its map page | `VerifyDocHomes` | `verify-doc-homes.ts` | KEEP | C1 |
| 5 | Translation pair and its record | `VerifyTranslationPairing` | four `scripts/i18n` modules | MERGE | C3 |
| 6 | Word budgets | `VerifyDocBudgets` | `verify-doc-budgets.ts` | KEEP | C3 |
| 7 | One paragraph per line | `VerifyMdWrap` | `verify-md-wrap.ts` | ADOPT | C2 |
| 8 | Chinese typography | `VerifyCjkTypography` | none | KEEP | C1 |
| 9 | First heading names the file | — | `verify-doc-titles.ts` | DROP | C6 |
| 10 | A fenced block carries a tag from the closed list | `VerifyDocCodeBlocks` | `verify-doc-code-blocks.ts` | KEEP | C1 |
| 11 | Content-format meaning | — | `verify-content-tokens.ts` | DROP | C6 |
| 12 | Empty catch explains itself | `VerifyEmptyCatch` | `verify-empty-catch.ts` | MERGE | C2 |
| 13 | Command table and registered tasks agree | `VerifyScriptNames` | `verify-script-names.ts` | KEEP | C1 |
| 14 | Java and editor style | Checkstyle plus Spotless | `config/eclipse-formatter.xml` | MERGE | C3 |
| 15 | Gate host and toolchain | Gradle `test` alone | `package.json`, `tsconfig.json`, `python3` | KEEP | C5 |

A disposition says what happens to the family here:

- KEEP — the gate is the rule; nothing comes from the other branch.
- MERGE — the gate keeps its checks and takes what the other branch adds.
- ADOPT — the gate keeps its name and takes the other branch's rule text.
- DROP — not taken here; the row and the list below say why.

The basis applies in order and the first hit decides:

- C1 — only one branch checks it, so that branch's rule is the rule.
- C2 — the other branch's rule covers this one, so its text is taken.
- C3 — each branch checks what the other does not, so one gate carries both.
- C4 — the Markdown base follows the branch keeping more rules; an even split means one parser plus the other's rules.
- C5 — a toolchain needing a new runtime loses to the one needing none.
- C6 — the family has no subject here, or its rule contradicts a convention this repository fixes.

What each disposition carries:

- Row 3 — `VerifyDocCoverage` judges the one `DocSet` walk against an exclusion table with a reason per entry.
- Row 4 — `VerifyDocHomes` takes a folder's map page as its index, `docs/AGENTS.md` for `docs/` and `README.md` below it; `.agents/**` is excluded rather than growing index pages, because a skill folder's entry point is its `SKILL.md`.
- `VerifyDocRefs` keeps three checks of its own — an `<a id>` anchor counts as a heading, a target resolving outside the repository fails, a target holding a space is reported rather than skipped — and extends the reader to what a full parse gives for free: setext headings, autolinks, a link inside a nested list.
- `VerifyTranslationPairing` keeps the canonical record and the scope including decision records under `.agents/notes/`, and takes generated-region parity, per-side link locale and dead targets, the single legal cross-locale link, and deltas naming the side that moved. It takes no re-record mode: a gate never writes a file, so the canonical record stays something it prints and a person pastes, which is what keeps [the bilingual contract](../../../docs/i18n/README.md) true.
- `VerifyMdWrap` takes the paragraph rule, so a setext heading and a two-line HTML block stop being false positives while a lazy blockquote continuation starts being one.
- Row 9 — not taken: three templates already fix what an H1 says, and the file name is in every path.
- Row 10 — `VerifyDocCodeBlocks` takes a closed list: `json` parses with Gson, `bash` and `sh` pass `bash -n`, and `java`, `text` and `markdown` label blocks that show rather than run.
- Row 11 — not taken: `docs/content-format.md` is not this branch's, and the page and its gate arrive with the content system.
- `VerifyEmptyCatch` carries the empty-catch rule, stated in `docs/linting.md`: an empty catch names the parameter `ignored` and says why nothing is required.
- Row 13 keeps its subject on this build: the command table in `AGENTS.md` and the tasks `build.gradle` registers must name each other.
- Row 14 splits by what each tool sees, and both tools are in the build: Checkstyle keeps naming, imports, banned APIs, and the `Throwable` rule, while `config/eclipse-formatter.xml` is the canonical wrapping and `spotlessCheck` inside `check` enforces it, so `LineLength` and `Indentation` left the Checkstyle file.

Every row is in place: each named gate is a class in `src/test/java/com/magic/firework/docs`, and each listed check is one that gate enforces. The tree matches the table, so a row changes only with the gate or the tool it names.

This decision covers enforcement and names; which documents arrive from another branch is settled in [surplus documents](2026-12-06-surplus-documents.md).

## Alternatives considered

- Keep the Node scripts and run them beside Gradle, rejected on C5: it buys a faithful CommonMark parse and five rules already in the table, at the price of two runtimes in the build, an `npm ci` before a hook can run, and gates CI must be taught beside `./gradlew build`.
- Two rule sets, one per branch, rejected because two implementations of one rule diverge the first time either is edited, and the gate a contributor runs stops matching the gate CI runs.
- Revisit rows 1 and 7 when a maintained CommonMark parser is on the JVM classpath: `VerifyDocRefs` and `VerifyMdWrap` then read a real tree instead of a line-oriented reader, and nothing else in the table changes.
