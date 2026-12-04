# Translation rules

English | [中文](translation-rules.zh.md)

How to translate between the two sides of a pair. Rule levels follow RFC 2119 usage: MUST and MUST NOT block a merge, SHOULD needs a stated reason to deviate, and MAY is discretionary.

## Faithfulness

- The counterpart MUST say what the authored side says: no added behavior, prerequisite, warning, version claim, or example, and none of them dropped.
- If the pair disagrees on substance, neither language wins by default. Fix the side that is wrong, then bring the other along in the same change.
- The counterpart SHOULD read as natural technical writing in its own language, not as a word-by-word gloss, and it keeps the register: terse stays terse.
- Translate the idea, not the idiom, when a sentence leans on a figure of speech from the source language.

## Voice

- The register is calibrated by [style-samples.md](style-samples.md). Where a sample and a prose rule disagree, the sample wins.
- Write as a technical author restating the content, while preserving every source clause; fluency never justifies losing a clause.
- Give each sentence an explicit actor when the target language would otherwise obscure it. In Chinese, name the system, the gate, or the reviewer instead of leaving an abstract subject.
- Prefer established engineering idiom over a calque, and unpack a noun chain the target language cannot carry.
- Split a long paragraph by semantic unit. Paragraph boundaries MAY differ from the source, and the structure signature does not count them.

## Structure preservation

The pairing gate compares heading depths, fenced code blocks, table shapes, list kinds, ordered-list starts, item counts, and link targets. Everything else is preserved by hand:

- fenced code blocks byte for byte, comments included;
- inline code spans — commands, keys, paths, ids, versions — verbatim;
- link targets with the same path and fragment, written with `.md` on the English side and `.zh.md` on the Chinese side;
- link text translated;
- heading text translated at the same depth;
- emphasis markers on the same spans as the source.

## Terminology

- [terminology.md](terminology.md) is the authority in both directions. Load it before translating, because the terms you do not notice are the ones that drift.
- Every listed term follows its row, including the "never render as" column and the first-occurrence annotation, which appears once.
- An unlisted term MAY take an established rendering from a major Chinese vendor or open-source documentation source, cited in the pull request. Without such a precedent it MUST stay in English and join the pending-terms list.
- Neither direction may invent a rendering inline. A decided term enters [terminology.md](terminology.md) in the same change.

## Typography

These rules bind the Chinese side; the English side follows the ordinary Markdown conventions.

- One half-width space stands between Chinese text and a Latin word or a numeral, and never next to full-width punctuation.
- Chinese prose uses full-width punctuation; half-width marks stay inside code spans and inside quoted English.
- Full-width letters and digits never appear, and proper nouns keep their canonical casing.
- The second person is 你, never 您.
- Parallel items take the enumeration comma, and an em dash is rare because a colon, a comma, or parentheses usually reads better.
- Emphasis markers stay on the same span as the source; Chinese has no italics, so the rendered emphasis may look identical.

## Quality bar

A pair is done when a bilingual engineer reading either file alone gets the same facts, the same caveats, and the same tone, and nothing extra. The gate covers completeness, the record, and structure; review covers list and table order, noncanonical numbering, inline code, emphasis, meaning, terminology, and tone.

## References

- 中文文案排版指北 — the community standard for mixed CJK and Latin spacing and punctuation.
- MDN zh-CN translation guide — spacing, punctuation, and glossary practice.
- Kubernetes zh-cn localization guide — terminology and first-occurrence practice from the largest Chinese localization team.
- Vue.js docs-zh-cn 翻译须知 — per-term translate-or-keep decisions and tone.
- W3C clreq and GB/T 15834—2011 — the formal typographic baselines.
- GB/T 19682-2005 — the three base requirements: faithfulness, terminology consistency, and fluency.
