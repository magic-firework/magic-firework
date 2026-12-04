# Documentation gates

English | [中文](doc-gates.zh.md)

Six checks run inside `./gradlew test`, so `./gradlew build` and CI fail on a broken document without a second command to remember. This page says what each one enforces, how to read its failure, and what it deliberately leaves to review. The standard the checks serve is [AGENTS.md](AGENTS.md).

## The six gates

| Gate | What it checks | A failure means |
| --- | --- | --- |
| G1 links | Every relative link, image, and reference definition resolves, and a `#fragment` names a real heading anchor or `<a id>` | A reader clicks into a 404, or lands nowhere in the page |
| G2 package contract | Every Java package has a `README.md` with the six sections, their exact names and order, a Summary under 100 words, and the registered Model Experience form | A package's contract is missing or has drifted in shape |
| G3 bilingual pair | Three sibling files, the language switcher, a mirrored structure signature, and a consistency record that matches both sides | One language was edited without the other, or the pair was never confirmed |
| G4 word budget | Every document is registered in `DocBudgets` and stays under its ceiling; the Chinese side is measured in characters | A page grew past its guardrail, or a new page skipped the decision |
| G5 line wrap | One paragraph per physical line | A wrapped paragraph cannot align against a translated counterpart |
| G6 Chinese typography | No full-width ASCII, one half-width space around Latin and digits, full-width sentence marks, 你 rather than 您 | The Chinese side reads like a machine transposition |

## Reading a failure

- `docs/x.md:42  ../docs/nope.md  target file does not exist` — fix the path or create the file. A link that resolves outside the repository is reported the same way.
- `docs/x.md:42  #anchor  no heading or <a id>` — the heading exists in the target but not with that anchor. Check the target's heading text before editing the link.
- `src/main/java/.../README.md  level-two sections are [...]` — compare against the six names the gate prints; a renamed section is a contract change, not a typo.
- `docs/x.zh.md  structure token 7 does not mirror docs/x.md` — the sides diverged at that token, counting heading depths, fenced blocks, tables, lists, and links in document order.
- `docs/x.i18n.yaml  the record no longer matches the pair` — the message prints the exact file to write. Pasting it is the statement that you confirmed the pair.
- `docs/x.zh.md:12  a Han character touches a Latin letter or digit` — add one half-width space; check the typography section of [translation-rules.md](i18n/translation-rules.md) for the rest.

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

## Running one gate

```sh
./gradlew test --tests "com.magic.firework.docs.*"   # the six documentation gates only
./gradlew build                                      # everything, including the coverage gate
```

The gates read the working tree, so a document edit makes `test` out of date and reruns them; there is no cache to clear.
