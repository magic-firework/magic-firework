# Gate failures

One section per gate, in the order the gates run. Each gives a real message, what produced it, and the fix. The standard the gates serve is [docs/AGENTS.md](../../../../docs/AGENTS.md); the gate-by-gate description is [docs/doc-gates.md](../../../../docs/doc-gates.md).

## G1 links

```text
docs/x.md:42  ../docs/nope.md  target file does not exist
docs/x.md:42  #anchor  no heading or <a id> in docs/y.md declares that anchor
docs/x.md:42  ../../outside.md  resolves outside the repository
```

The path was mistyped, the file was renamed, or the anchor no longer exists. Fix the link, or create the target in the same change. A renamed file is fixed in one commit together with every inbound link.

## G2 package contract

```text
src/main/java/com/magic/firework/README.md  every Java package needs a contract README
src/main/java/com/magic/firework/README.md  level-two sections are [...]; they must be exactly [...] in that order
src/main/java/com/magic/firework/README.md:12  "Known Limitations" reads as a limitations section; the canonical name is "Limitations"
src/main/java/com/magic/firework/README.md:8  the Summary runs to 120 words; the limit is 100
src/main/java/com/magic/firework/README.md:30  level-four blocks are [...]; a canonical Model Experience has exactly [...]
```

Copy the six section names from the message. A package with no agent-visible context uses one sentence and is registered in `PackageContracts.TERSE` with its reason; the registration and the README change together.

## G3 bilingual pair

```text
docs/x.zh.md  missing Chinese counterpart of docs/x.md
docs/x.i18n.yaml  missing consistency record; create it with exactly: ...
docs/x.i18n.yaml  the record no longer matches the pair; replace the file with exactly: ...
docs/x.zh.md  structure token 7 does not mirror docs/x.md: English has list bullet 1 3, Chinese has list bullet 1 2
docs/x.md  the English file links to its counterpart with exactly: English | [中文](x.zh.md)
docs/AGENTS.md  exempt from pairing, so it must carry no .zh.md and no .i18n.yaml
```

Paste what the gate printed; never hand-edit a hash. A structure token counts headings, fences, tables, lists, and links in document order, so a missing list item is reported at its position, not at its text.

## G4 word budget

```text
docs/x.md  1430 words exceeds the ceiling of 1200; relocate detail to its owner, condense, and raise the ceiling only with a reason
docs/x.md  no word budget is registered for this document
```

Relocate first, condense second, raise the ceiling last and only with a reason in the diff. The Chinese side is measured in characters against twice its English ceiling.

## G5 line wrap

```text
docs/x.md:9  hard-wrapped paragraph; keep one paragraph on one physical line and let the editor wrap
```

Join the wrapped lines. A pair cannot align one unit per line if one side is wrapped and the other is not.

## G6 Chinese typography

```text
docs/x.zh.md:12  a Han character touches a Latin letter or digit; leave one half-width space
docs/x.zh.md:14  use the full-width mark after Chinese prose
docs/x.zh.md:16  full-width ASCII (１); write half-width letters and digits
docs/x.zh.md:18  use U+4F60 (ni) as the second person, not U+60A8
docs/x.zh.md:20  trailing whitespace
```

Inline code spans, link targets, and HTML tags are exempt, so a command or a path never trips this gate. The rules behind each message are the typography section of [translation-rules.md](../../../../docs/i18n/translation-rules.md).
