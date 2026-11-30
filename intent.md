# Bilingual documentation intent

English | [中文](intent.zh.md)

## Summary

This document states the intent behind the bilingual documentation mechanism: why one document is maintained in two languages, which properties make the two files one artifact, and what the automatic checks decide. It is written for a reimplementation; the operative contract in this repository stays [docs/i18n/README.md](docs/i18n/README.md).

## Problem

A second language fails in predictable ways. The authored side changes and the counterpart is forgotten. Both sides keep their structure but disagree on a fact. A translation reads well and says something the source never said. A generated table is translated by hand and stops matching its generator. A reviewer approves both files after reading one of them.

Each of those failures is either mechanically decidable or not. The mechanism places every decidable one under a check and states the remaining ones as review obligations, so that a passing check never implies a reviewed pair.

## Invariants

1. A pair is three sibling files: `foo.md`, `foo.zh.md`, and `foo.i18n.yaml`, in one directory. A change merges all three.
2. Either language may be authored first, and that side is the source for that update. Neither file outranks the other.
3. Structure matches one to one: heading depths and order, list kinds and item counts, table row and column counts, link targets with their query and fragment, and fenced code blocks byte for byte.
4. Heading text, link text, and prose are translated; code, paths, identifiers, and version numbers are copied.
5. The record states what was confirmed, never that the two sides are equivalent.
6. Generated content is written into both sides by its generator. Nobody translates it, and nobody edits it by hand.
7. A run over named pairs never substitutes for the corpus-wide run, and no check substitutes for review.

## Non-goals

1. Deciding whether the two sides say the same thing.
2. Requiring prose to correspond sentence by sentence; paragraph boundaries may differ.
3. Replacing terminology, style, or translation-quality review.
4. Keeping one language as the master and treating the other as a derived artifact.
5. Storing translated text in the record.

## Records and checks

| Artifact | Holds | Fails when |
| --- | --- | --- |
| `foo.md` and `foo.zh.md` | one document in two languages | either side is missing, or an excluded document gains a counterpart |
| `foo.i18n.yaml` | one entry per confirmed section, keyed by the English heading path, holding one hash per side | an entry differs from the current contents, or the file is not in canonical form |
| Structural signature | heading depths, code fences, table dimensions, list kinds and counts, link targets | any sequence diverges |
| Generated regions | identical bytes on both sides after locale link normalization | any other difference |
| Language switcher | the one legal cross-locale link, after the H1 | missing, or pointing at the wrong file |

## Reported failures

A failure names the file, the section or line, and the next action.

```
foo.md: incomplete pair — missing foo.zh.md, foo.i18n.yaml (pairs merge whole)
foo.i18n.yaml: out of sync — section /architecture/seams changed since confirmation (zh); bring the other side along, then re-record
foo.zh.md:37: link target "architecture.md" uses the wrong locale; expected "architecture.zh.md"
```

## Division of work

| Decision | Owner |
| --- | --- |
| Pair completeness, section hashes, structural signature, region equality, switcher target | `verify-translation-pairing` |
| Which side is wrong when the two disagree | reviewer, after which the wrong side is corrected |
| Whether the counterpart says what the source says | reviewer |
| Whether the wording is accurate, well-termed, and natural | reviewer |
| Whether a re-recorded pair was actually read | reviewer |

## Acceptance

A reimplementation is complete when each of these holds:

1. A document in scope without a counterpart fails the corpus-wide check, and is reported as missing instead of falling back to the other language.
2. Editing one side alone fails, naming the changed section and the side that changed.
3. Two branches that edit different sections merge without a conflict in the record.
4. A relative document link that uses the wrong locale fails with its line number and the expected target.
5. A hand-edited record fails as non-canonical, even when every hash is correct.
6. A pair re-recorded without reading the counterpart passes, and the check's success message states that it cannot judge meaning.

## Decisions left to the implementing repository

1. Where the record lives, and whether one record covers several languages.
2. Whether re-recording requires naming each pair, or a corpus-wide form is enough.
3. Which directories are in scope, and whether scope grows automatically with new files.
4. Whether an extended translation workflow exists at all, or the author of each change writes the counterpart directly.
