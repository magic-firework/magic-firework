# Documentation gates

English | [中文](doc-gates.zh.md)

Ten checks run inside `./gradlew test`, so `./gradlew build` and CI fail on a broken document without a second command to remember. This page says what each one enforces, how to read its failure, and what it deliberately leaves to review. The standard the checks serve is [AGENTS.md](AGENTS.md).

## The ten gates

| Gate | What it checks | A failure means |
| --- | --- | --- |
| G1 links | Every relative link, image, and reference definition resolves wherever it sits — prose, list, quote, or an HTML block — and a `#fragment` names a real heading anchor or `<a id>` | A reader clicks into a 404, or lands nowhere in the page |
| G2 package contract | Every Java package has a `README.md` with the six sections, their exact names and order, a Summary under 100 words, and the registered Model Experience form | A package's contract is missing or has drifted in shape |
| G3 bilingual pair | Three sibling files, the language switcher, a mirrored structure signature, a consistency record that matches both sides, each side's own link locale and link targets, and generated regions that are balanced and identical | One language was edited without the other, a side links the other side's file, or a generated table drifted |
| G4 word budget | Every document is registered in `DocBudgets` and its English side stays under the ceiling in words; a Chinese counterpart inherits the same ceiling | A page grew past its guardrail, or a new page skipped the decision |
| G5 line wrap | One paragraph per physical line, in prose, quotes, list continuations, and a lazy quote continuation; a setext heading and an HTML block are not paragraphs | A wrapped paragraph cannot align against a translated counterpart |
| G6 Chinese typography | No full-width ASCII, one half-width space around Latin and digits, full-width sentence marks, 你 rather than 您 | The Chinese side reads like a machine transposition |
| G7 page coverage | Every page the one walk finds sits under a gate root, or is recorded in `DocCoverage` with the reason it stays unjudged; a ceiling and a pairing exemption may only name a page a gate reads | A page landed where no gate reads it, or a registry outlived its page |
| G8 folder index | Every folder holding documents has a map page — `docs/AGENTS.md` for `docs/`, a `README.md` below it — and the index names every page the folder holds, each locale side in its own index | A reader cannot reach a page from the folder it lives in |
| G9 code blocks | Every fence carries a language from the closed list `json`, `bash`, `sh`, `java`, `text`, `markdown`; `json` parses, and `bash` and `sh` pass `bash -n` | An example that claims to run is unverifiable, so it rots without anyone noticing |
| G10 command names | `AGENTS.md` carries the `## Commands` section, every `./gradlew <task>` any page names is a task the build declares or Gradle provides, and every declared task is named by some page | A documented command does not exist, or a task nothing documents is still in the build |

## Reading a failure

Every violation names the file and the line; a character-level rule adds the column and quotes the text around it.

- `docs/x.md:42  ../docs/nope.md  target file does not exist` — fix the path or create the file.
- `docs/x.md:42  ../docs/nope.md  resolves outside the repository` — the link leaves the repository; point it at a tracked file.
- `docs/x.md:42  my file.md  a link target may not contain a space; wrap it in <...> or write %20` — a spaced target is not a link to any Markdown reader, so the gate reports the target instead of skipping it.
- `docs/x.md:42  #anchor  no heading or <a id> in docs/y.md declares that anchor` — the heading exists in the target but not with that anchor. Check the target's heading text before editing the link.
- `src/main/java/.../README.md:12  section 2 is "Semantics"; the contract's six sections are [...]` — compare against the six names the message prints; a renamed section is a contract change, not a typo.
- `docs/x.zh.md:14  structure token 7 does not mirror docs/x.md:12: English has list bullet 1 3, Chinese has list bullet 1 2` — the sides diverged at that token, counting heading depths, fenced blocks, tables, lists, and links in document order, and both lines are printed to compare.
- `docs/x.zh.md:12  link target "y.md" uses the wrong locale; expected "y.zh.md"` — each side links its own file; only the switcher crosses the pair.
- `docs/x.md:7  generated region "table" differs from docs/x.zh.md:9; regenerate it on both sides` — the region is a generator's output on both sides, so a hand edit to one side is the defect.
- `docs/x.i18n.yaml:8  section "/usage" no longer matches the pair (the English side changed)` — the record names the side that moved and prints the canonical record to paste.
- `docs/x.zh.md:14  section "/usage" is in the pair but missing from docs/x.i18n.yaml` — paste the record the gate prints.
- `docs/x.md:142  1201 words exceeds the ceiling of 900` — the ceiling is crossed on that line; relocate detail to its owner before condensing.
- `docs/x.md:12  hard-wrapped paragraph continues on lines 13-15` — join the paragraph; a run of wrapped lines is reported once, at its first line.
- `docs/x.zh.md:12:34  a Han character touches a Latin letter or digit; leave one half-width space ("用Fabric")` — add one half-width space; the column and the quoted text are the exact character.
- `CHANGELOG.md  no documentation gate reads this page; move it under a gate root, or record it in DocCoverage with the reason it stays unjudged` — the page has no owner; moving it under a gate root is the usual fix.
- `docs/AGENTS.md  docs/testing.md is not listed in this index; add a row, or move the page out of the folder` — the folder's map page is silent about a page it holds.
- `docs/x.md:12  fenced block language "yaml" is not verifiable; allowed: json, bash, sh, java, text, markdown` — the language list is closed: a block is either checkable or labelled `text` because it only shows something.
- `docs/x.md:12  bash -n rejected the block: ...` — the shell cannot parse the block. The gate runs `bash -n`, so nothing in the block executes.
- `docs/x.md:12  ./gradlew <task> names no task; build.gradle declares [...] and the build provides [...]` — the message lists every task that exists; rename the command or declare the task.
- `build.gradle  task "verifyCoverageScope" is declared but no document names it; document it, or delete the task` — a task nobody documents is either dead weight or a missing instruction.

Two kinds of message stay file-level, and both say why. A target that does not exist yet — the Chinese counterpart, the `.i18n.yaml`, a missing package README, a missing index — is reported at the path to create. A registry entry that names nothing, in `PairManifest`, `DocBudgets`, `DocCoverage`, `ScriptTasks`, or `PackageContracts.TERSE`, is reported at its stale key, because the line to change is in Java or in `build.gradle`.

## Repairing a pair

1. Change the side you are authoring and make the other side say the same thing, following [translation-rules.md](i18n/translation-rules.md).
2. Run `./gradlew test --tests "com.magic.firework.docs.*"` and read the record the gate prints.
3. Replace the `.i18n.yaml` contents with what it printed, and change nothing else.
4. Run the same command again; the pair is green when the record matches and the structure mirrors.

## What the gates cannot judge

- Meaning: a hash confirms the pair was reviewed at these contents, not that the translation is right.
- Terminology and tone: a term can be written consistently and still be the wrong term.
- List and table order, noncanonical numbering, emphasis, and inline code inside prose.
- The typography the Chinese rules leave to a reader: enumeration commas, dashes, proper-noun casing.
- `<a href>` links written as HTML: only the `[text](target)` form is resolved.
- Whether a page belongs under the gate root that reads it, whether an index lists the right pages, and whether a recorded exclusion is honest. Membership and reachability are mechanical; placement is review.

## Running one gate

```sh
./gradlew test --tests "com.magic.firework.docs.*"   # the ten documentation gates only
./gradlew build                                      # everything, including the coverage gate
```

The gates read the working tree, so a document edit makes `test` out of date and reruns them; there is no cache to clear.
