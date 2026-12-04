---
name: magic-firework-docs
description: Write, revise, translate, or review any document in the Magic Firework repository — package contract READMEs, docs/ how-tos, decision records, and the English/Chinese pairs — using the repository's tier rules, the three package-README exclusions, the certified doc gates, and the two-pass translation workflow. Use when adding a package, changing a document, translating a side, or repairing a failing doc gate.
---

# Magic Firework documentation

## Summary

Every document here has one owner, one shape, and a Chinese counterpart, and six gates check the mechanical half of that. Read the owning standard before writing, then follow this workflow: place the fact, write to the template, translate in one pass, paste the record the gate prints, and run the gates.

## Before writing

Read in this order: [docs/AGENTS.md](../../../docs/AGENTS.md) for where a fact lives and what a package README owes, [docs/i18n/translation-rules.md](../../../docs/i18n/translation-rules.md) for how to translate, [docs/i18n/terminology.md](../../../docs/i18n/terminology.md) for binding terms, and the nearest sample in [docs/i18n/style-samples.md](../../../docs/i18n/style-samples.md) for register. Never restate what one of those files already says.

## Seven rules

- One fact, one home: package contract beside the classes, procedure in `docs/`, decision in `.agents/notes/`, standing order in `AGENTS.md` with a link.
- A package README never restates comments or JSDoc, never restates a generated catalog, and never describes another package.
- A bilingual pair changes as a whole: `foo.md`, `foo.zh.md`, and `foo.i18n.yaml` in the same change.
- Update a pair with the smallest edit that covers the diff; a whole-file re-translation throws away the review the old text already passed.
- Terms come from `terminology.md`. An unlisted term with no citable Chinese precedent stays English and joins the pending-terms list.
- The consistency record is written by pasting what the gate prints, never by hand-editing a hash.
- Datagen output is regenerated, never hand-edited.

## Templates

Open the template for the document kind before writing; it carries the skeleton and the rules for its sections.

- [Package contract README](templates/package-contract.md) — a `README.md` beside a Java package's classes.
- [Bilingual pair](templates/bilingual-pair.md) — the three files, the switcher, and the record step.
- [How-to](templates/how-to.md) — a procedure under `docs/`.
- [Decision record](templates/decision-record.md) — a dated note under `.agents/notes/`.

## References

- [Gate failures](references/gate-failures.md) — each gate's real failure text, its cause, and its fix.
- [Translation quality](references/translation-quality.md) — the two-pass procedure, the clause-level checklist, and how a review decision reaches the terminology table.

## Finishing

Run the gates before claiming a document is done:

```sh
./gradlew test --tests "com.magic.firework.docs.*"   # the six documentation gates
```

A gate failure carries the file, the line, and what to change; [gate failures](references/gate-failures.md) reads each message. A green run means the pair was confirmed consistent at these contents, not that the prose is good — meaning, terminology, and tone stay with review.

## Dev Note

None.
