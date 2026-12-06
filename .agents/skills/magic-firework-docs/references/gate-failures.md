# Gate failures

One section per gate, in the order the gates run. Each gives a real message, what produced it, and the fix. The standard the gates serve is [docs/AGENTS.md](../../../../docs/AGENTS.md); the gate-by-gate description is [docs/doc-gates.md](../../../../docs/doc-gates.md).

## G1 links

```text
docs/x.md:42  ../docs/nope.md  target file does not exist
docs/x.md:42  #anchor  no heading or <a id> in docs/y.md declares that anchor
docs/x.md:42  ../../outside.md  resolves outside the repository
docs/x.md:42  my file.md  a link target may not contain a space; wrap it in <...> or write %20
```

The path was mistyped, the file was renamed, or the anchor no longer exists. Fix the link, or create the target in the same change. A renamed file is fixed in one commit together with every inbound link. Links count wherever they sit, including a quote line and a line that starts with `<`, and a target wrapped in `<>` is resolved like any other; a target with a raw space is reported instead of skipped, because no Markdown reader would follow it.

## G2 package contract

```text
src/main/java/com/magic/firework/README.md  every Java package needs a contract README
src/main/java/com/magic/firework/README.md:12  section 2 is "Semantics"; the contract's six sections are [...], in that order
src/main/java/com/magic/firework/README.md:1  the contract's six sections are [...], in that order; only 0 are present
src/main/java/com/magic/firework/README.md:23  "Known Limitations" reads as a limitations section; the canonical name is "Limitations"
src/main/java/com/magic/firework/README.md:8  the Summary runs to 120 words; the limit is 100
src/main/java/com/magic/firework/README.md:30  Model Experience blocks are [...]; a canonical Model Experience is [...]
```

Copy the six section names from the message. The line is the first heading that departs from the contract, or the last heading when sections are missing entirely. A package with no agent-visible context uses one sentence and is registered in `PackageContracts.TERSE` with its reason; the registration and the README change together.

## G3 bilingual pair

```text
docs/x.zh.md  missing Chinese counterpart of docs/x.md
docs/x.zh.md:1  no level-one title; add "# <title>" and put the switcher on the next line
docs/x.zh.md:3  the switcher must be exactly: [English](x.md) | 中文
docs/x.md:3  the switcher must be exactly: English | [中文](x.zh.md)
docs/x.zh.md:14  structure token 7 does not mirror docs/x.md:12: English has list bullet 1 3, Chinese has list bullet 1 2
docs/x.zh.md:9  structure token 5 (table 2x2) has no English counterpart in docs/x.md
docs/x.i18n.yaml  missing consistency record; create it with exactly: ...
docs/x.i18n.yaml:8  section "/usage" no longer matches the pair (the English side changed); replace the file with exactly: ...
docs/x.zh.md:14  section "/usage" is in the pair but missing from docs/x.i18n.yaml
docs/x.i18n.yaml:8  section "/usage" is in the record but the pair no longer has it
docs/x.i18n.yaml:5  a section key line was expected, found "  en: 0123"
docs/AGENTS.md  exempt from pairing, so it must carry no .zh.md and no .i18n.yaml
```

Paste what the gate printed; never hand-edit a hash. A structure token counts headings, fences, tables, lists, and links in document order, so a missing list item is reported at its position on both sides, not at its text. A missing level-one title is its own failure, so a switched-off title never reads as a broken switcher.

## G4 word budget

```text
docs/x.md:142  1201 words exceeds the ceiling of 900; relocate detail to its owner, condense, and raise the ceiling only with a reason
docs/x.md  no word budget is registered for this document
```

Relocate first, condense second, raise the ceiling last and only with a reason in the diff. A ceiling measures the English side in words and the line names where the count crosses it; a Chinese counterpart inherits the same ceiling and is not measured again.

## G5 line wrap

```text
docs/x.md:9  hard-wrapped paragraph continues on line 10; keep one paragraph on one physical line and let the editor wrap
docs/x.md:9  hard-wrapped paragraph continues on lines 10-12; ...
```

Join the wrapped lines. The run is reported once, at its first line, and a list continuation counts as wrapped text while a new list item does not. A pair cannot align one unit per line if one side is wrapped and the other is not.

## G6 Chinese typography

```text
docs/x.zh.md:12:5  a Han character touches a Latin letter or digit; leave one half-width space ("…用Fabric加…")
docs/x.zh.md:14:5  use the full-width mark after Chinese prose ("…服务端,…")
docs/x.zh.md:16:3  full-width ASCII (１); write half-width letters and digits ("…共 １２３…")
docs/x.zh.md:18:2  use U+4F60 (ni) as the second person, not U+60A8 ("请…")
docs/x.zh.md:20:7  trailing whitespace
docs/x.zh.md:41  the file must end with exactly one newline
```

The column and the quoted text are the exact character, which is what makes a violation findable in a paragraph that occupies one long line. Inline code spans, link targets, and HTML tags are exempt, so a command or a path never trips this gate, and so is an indented code block. The rules behind each message are the typography section of [translation-rules.md](../../../../docs/i18n/translation-rules.md).

## G7 page coverage

```text
CHANGELOG.md  no documentation gate reads this page; move it under a gate root, or record it in DocCoverage with the reason it stays unjudged
CHANGELOG.md  the DocCoverage entry has no reason; a page stays unjudged only with the reason it does
CHANGELOG.md  DocCoverage records a page no walk finds; delete the entry, or restore the page it describes
docs/x.md  DocBudgets records a ceiling for a page no gate reads; judge the page, or record the exclusion
CHANGELOG.md  excluded from pairing and read by no other gate; judge it, or record the reason in DocCoverage
```

Every page the one walk finds needs an owner: a gate root in `DocCoverage` (`AGENTS.md`, `.agents/`, `docs/`, the two production source sets) or an exclusion there with a reason. The gate decides membership only, so a recorded reason is a claim review reads, not a fact the gate checks. A ceiling or a pairing exemption may only name a page a gate reads, which is what keeps `DocBudgets` and `PairManifest` from outliving the pages they name.

## G8 folder index

```text
docs/AGENTS.md  no map page: every folder holding documents has one, docs/AGENTS.md for docs/ and README.md below it
docs/i18n/README.md  no map page: every folder holding documents has one, docs/AGENTS.md for docs/ and README.md below it
docs/AGENTS.md  docs/testing.md is not listed in this index; add a row, or move the page out of the folder
docs/i18n/README.zh.md  docs/i18n/terminology.zh.md is not listed in this index; add a row, or move the page out of the folder
```

A folder is reachable only through its map page, and the index has to name every page the folder holds. Each locale side has its own index: the Chinese index links the Chinese page where one exists and the English page where it does not. `.agents/` is exempt because a skill folder is entered through its `SKILL.md`, and a page that is the index never has to list itself.

## G9 code blocks

```text
docs/x.md:12  fenced block has no language; allowed: json, bash, sh, java, text, markdown
docs/x.md:12  fenced block language "yaml" is not verifiable; allowed: json, bash, sh, java, text, markdown
docs/x.md:12  json does not parse: <the parser's first line>
docs/x.md:12  bash -n rejected the block: <the shell's first line>
docs/x.md:12  bash -n could not run: <the environment's message>
```

The language list is closed. `json` is parsed and `bash` and `sh` are checked with `bash -n`, which reads the block and runs none of it; `java`, `text`, and `markdown` say the block only shows something. An environment that cannot start the shell is a violation, not a skip, because a gate that silently stops checking is worse than one that fails.

## G10 command names

```text
AGENTS.md  the ## Commands section is missing; the command table is where every documented command lives
docs/x.md:12  ./gradlew <task> names no task; build.gradle declares [...] and the build provides [...]
build.gradle  task "verifyCoverageScope" is declared but no document names it; document it, or delete the task
```

The `## Commands` section of `AGENTS.md` is the command table. A `./gradlew <task>` anywhere in the corpus must name a task `build.gradle` declares with `tasks.register` or `tasks.named`, or one Gradle, a plugin, or Loom provides and `ScriptTasks` records with its reason. A flag such as `--stop` is not a task. The reverse direction is checked too: a declared task nobody documents is dead weight or a missing instruction.
