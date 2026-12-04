# Translation quality

The gates measure completeness, structure, and the record. This page covers the half they cannot judge: whether the two sides say the same thing well. The binding rules are [docs/i18n/translation-rules.md](../../../../docs/i18n/translation-rules.md); this page is the procedure that applies them.

## Triage first

- Updating an existing pair: make the smallest edit that covers the diff. Read what changed on the authored side, rewrite only the semantic units it touched, and leave every other unit's reviewed wording alone.
- Writing a new pair: use the two passes below, section by section, keeping each section's structure locked as you go rather than repairing structure at the end.
- Deleting or renaming a document: delete or rename its counterpart and its record in the same change, or the gate reports an incomplete pair.

## Pass one: restate

Read one semantic unit — a paragraph, a list item, a table row — then close it and write it as a technical author in the target language. Match the register of the nearest sample in [docs/i18n/style-samples.md](../../../../docs/i18n/style-samples.md). Do not keep the source sentence order when the target language wants another; the structure gate does not count sentences, and the meaning lives in the clause, not the word order.

## Pass two: verify clause by clause

Reopen the source and walk the written unit against it:

- Nothing added: no behaviour, prerequisite, warning, version claim, or example that the source does not carry.
- Nothing dropped: every clause of the source survives, including a qualification buried in a parenthetical.
- Terms follow `terminology.md`, including the first-occurrence annotation, which appears once and only at the first occurrence.
- Inline code spans, commands, paths, ids, and versions are byte-identical.
- Links keep their target and fragment, with `.md` on the English side and `.zh.md` on the Chinese side.

When a check fails, rewrite the sentence in the target language rather than patching words into it; a patched sentence reads like a translation.

## Then read the counterpart alone

Read the finished file without the source beside it. Anything that only reads badly in isolation — a dangling reference, a repeated subject, a paragraph that opens with a conjunction — is fixed here, in the target language's own terms.

## Pending terms

An unlisted term with a citable Chinese precedent takes that rendering, cited in the pull request. One without precedent stays in English and is listed under pending terms in `terminology.md`. Never invent a rendering in body text: an invented term is indistinguishable from a decision nobody made.

## When review disagrees

Evaluate the comment on its merits. A reviewer's rendering decision is applied to `terminology.md`, not only to the file under discussion, or the next translator reintroduces the term that was rejected. Then re-record the pair, because the meaning changed.

## What "done" means

A bilingual engineer reading either file alone gets the same facts, the same caveats, and the same tone, and nothing extra. That is the standard; the record is the evidence that someone checked it.
