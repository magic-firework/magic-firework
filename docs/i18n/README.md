# Bilingual documentation

English | [中文](README.zh.md)

Every document in this repository except agent instructions is maintained in English and Simplified Chinese. This page defines the pairing contract and the check that enforces it; [translation-rules.md](translation-rules.md) says how to translate, [terminology.md](terminology.md) is the terminology authority, and [style-samples.md](style-samples.md) calibrates voice.

## The pairing contract

- Both languages carry equal authority. A change may be authored in either language first, and the counterpart is translated from it. Neither file outranks the other; what binds them is that they must say the same thing.
- A pair is three sibling files — `foo.md`, `foo.zh.md`, and `foo.i18n.yaml` — in the same directory. There are no locale directories and no interleaved bilingual files, and a pair merges whole.
- `foo.i18n.yaml` is the consistency record. It holds one entry per heading section that still carries prose, with one hash per side. Editing a side without re-recording it fails the check, so the record's diff is the reviewable statement "I confirmed these two say the same thing".
- The language switcher is the first line after the title: `English | [中文](foo.zh.md)` in English, `[English](foo.md) | 中文` in Chinese.
- Structure mirrors the counterpart: heading depths and order, list kinds and item counts, table shapes, fenced code blocks byte for byte, and link targets with their exact fragments. Paragraph boundaries may differ, because a language may need a different split, and the signature does not count them.
- Both sides keep one paragraph per physical line, which is the same rule the line-wrap gate applies to every document.

## What the check enforces

`./gradlew test` runs the bilingual gate over every in-scope document. It reports a missing counterpart, a missing or stale record, a missing switcher, and any structure token that fails to mirror. Each side is judged on its own as well: a relative link into the corpus must name that side's file, its target must exist, and a `<!-- BEGIN GENERATED slug -->` region must be balanced, slug-matched, and identical on both sides. A stale record is reported with the canonical file printed for pasting; the gate never writes a file.

The limit, stated plainly: a green pair was confirmed consistent at these exact contents, not confirmed to be good. Hashes and structure cannot judge meaning, terminology, or tone, and review owns that half.

## Scope and exemptions

In scope: everything under `docs/`, active decision records under `.agents/notes/`, documents under `.agents/skills/`, and every package `README.md`.

Exempt, each with its reason in `PairManifest`: the agent instructions (`AGENTS.md`, `docs/AGENTS.md`, `.agents/notes/AGENTS.md`), every skill document, and the two files that are bilingual by construction, [terminology.md](terminology.md) and [style-samples.md](style-samples.md). An exempt document may not carry a counterpart.

## Division of labour

Routine work translates the changed content in one pass guided by [terminology.md](terminology.md) and the nearest [style sample](style-samples.md); it never re-translates a whole file, because a re-translation throws away the review the old text already passed.

Review owns meaning, terminology, tone, and the typography the gate cannot judge. A reviewer's rendering decision updates [terminology.md](terminology.md), not only the file at hand.
