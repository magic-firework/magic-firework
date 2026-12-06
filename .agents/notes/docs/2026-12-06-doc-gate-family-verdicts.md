# Keep the documentation gates in the Gradle host and take the remote rules that host can carry

English | [中文](2026-12-06-doc-gate-family-verdicts.zh.md)

This record settles, family by family, which of two complete documentation rule sets this repository keeps: the Java gates under `src/test/java/com/magic/firework/docs`, or the Node scripts under `scripts/` on `origin/docs/word-ceilings`. It belongs to the documentation and toolchain area, it is written 2026-12-06, and it judges rules only — no gate moves in this change.

## Problem

Both branches ship a rule set that works on its own branch, so nothing in the repository says which one is the standard. A reader who picks the wrong set either edits a check the build never runs or writes a second implementation of a check that already passes, and the two sets then drift page by page. Without a per-family verdict, whichever branch reaches CI first becomes the standard by accident. The mod implementation behind M0–M3 is not judged here; only the documentation and toolchain layers are.

## Decision

The comparison is three-way and read from local refs: the local Java gates, the Node scripts plus Python content check on `origin/docs/word-ceilings`, and the Python-only variant on `origin/main`. Every row ends in one of four verdicts and one of five criteria, so a reader can re-check the reasoning without redoing the audit.

| # | Concern | Local: Java test | Remote: Node script | Verdict | Basis |
| --- | --- | --- | --- | --- | --- |
| 1 | Markdown base, links and anchors | `Markdown`, `MarkdownLinkGate`, `GithubSlug` | mdast, `verify-doc-refs.ts` | MERGE | C3 |
| 2 | Package contract README, six sections | `PackageReadmeGate`, `JavaPackages`, `PackageContracts` | `verify-doc-coverage.ts`, `verify-doc-homes.ts` | MERGE | C3 |
| 3 | Bilingual pair and consistency record | `BilingualPairGate`, `PairRecord`, `PairManifest`, `PairScope`, `PairSignature` | four `scripts/i18n` modules, `manifest.json` | MERGE | C3 |
| 4 | Word budgets | `DocBudgetGate`, `DocBudgets` | `verify-doc-budgets.ts`, `doc-budgets.json` | KEEP-LOCAL | C3 |
| 5 | One paragraph per line | `MdWrapGate` | `verify-md-wrap.ts` | TAKE-REMOTE | C2 |
| 6 | Chinese typography | `CjkTypographyGate`, `CjkTypography` | none | KEEP-LOCAL | C1 |
| 7a | First heading names the file | none | `verify-doc-titles.ts` | TAKE-REMOTE | C1 |
| 7b | Verifiable fenced blocks | none | `verify-doc-code-blocks.ts` | TAKE-REMOTE | C1 |
| 7c | Content-format meaning | none | `verify-content-tokens.ts` | TAKE-REMOTE | C1 |
| 7d | Empty catch explains itself | Checkstyle `EmptyCatchBlock` | `verify-empty-catch.ts` | TAKE-REMOTE | C2 |
| 7e | Command table matches its script list | none | `verify-script-names.ts` | DROP-BOTH | C5 |
| 8 | Java and editor style | `config/checkstyle/checkstyle.xml` | `config/eclipse-formatter.xml` under Spotless | MERGE | C3 |
| 9 | Gate host and toolchain | Gradle `test` alone | `package.json`, `tsconfig.json`, `python3`, `.githooks/pre-commit` | KEEP-LOCAL | C5 |
| 10 | Maintained page set | doc-gates, linting, testing, failure-handling, four i18n pages | architecture, content-format, defensive-patterns twice, terminology, translation-prompt, four i18n pages | MERGE | C3 |
| 11 | Agent documents and skills | `AGENTS.md` absorbs `README.md`, one skill, notes rules | `README.md` kept, five more skills, no notes rules | MERGE | C3 |

The criteria apply in order, and the first hit decides:

- C1 — one side owns the check, so that side wins.
- C2 — the remote check covers the local one, so the remote wins.
- C3 — each side checks something the other does not, so merge and list both gaps.
- C4 — the Markdown base follows the side keeping more rules; an even split means one parser plus the other side's rules.
- C5 — a side needing a runtime no surviving row needs loses to the side needing none.

What row 1 keeps follows C4: the surviving rules split between the two sides, so the base is one parser and the other side's rules. The parser is the Java reader, because row 9 keeps the Gradle host, and the remote ref rules come across as rules — an unresolved relative target fails, a fragment must name a heading in its target — while three local checks stay: an `<a id>` anchor counts as a heading, a target resolving outside the repository fails, and a target holding a space is reported instead of skipped.

The remaining merges add from the remote side: row 2 takes coverage and folder homes, so every page is judged or excluded with a reason and every folder index lists the pages beside it in both locales; row 3 takes generated-region parity, per-side link locale and dead targets, the one legal cross-locale link, record deltas that name the side that moved, and a re-record mode; row 8 takes the Eclipse profile as the canonical wrapping, run by Spotless so that canonical means one rendered form rather than many that pass; rows 10 and 11 take a page or a skill only where it documents code this repository has.

The local side holds row 4 without a merge: it alone requires a ceiling for every document, so a new page cannot pass by silence. Row 7e is dropped on both sides because its subject is `package.json`, which a Gradle host does not have, and no surviving row needs Node.

## Alternatives considered

- Host everything on the Node side, rejected on C5: it buys a faithful CommonMark parse and five extra rules at the price of two more runtimes inside the build, an `npm ci` before the commit hook can run, and gates CI must be taught to run beside `./gradlew build`.
- Keep both sets, one per branch, rejected because two implementations of one rule disagree the first time either is edited, and the gate a contributor runs stops matching the gate CI runs.
- Revisit row 1 when a maintained CommonMark parser is on the JVM classpath: rows 5 and 7a to 7c then stop depending on a hand-written reader, and the base switches to that parser without adopting Node.
