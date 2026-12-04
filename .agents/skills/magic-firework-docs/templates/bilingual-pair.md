# Template: bilingual pair

Every in-scope document is three sibling files. Copy this skeleton, then translate, then paste the record the gate prints.

## The three files

```markdown
docs/example.md          # English source
docs/example.zh.md       # Chinese counterpart
docs/example.i18n.yaml   # consistency record, written from the gate's output
```

## The two headings

```markdown
# Example title

English | [中文](example.zh.md)
```

```markdown
# 示例标题

[English](example.md) | 中文
```

The switcher is the first line after the title in both files, and the Chinese file always links back.

## The record

The gate prints the record when one is missing or stale. Replace the file's contents with what it printed, and change nothing else:

```text
# Bilingual-pair consistency record.
# Source: docs/example.md
# After editing either side, keep both sides saying the same thing and paste
# the canonical record the bilingual gate prints.
/example-title/section:
  en: 0123456789abcdef
  zh: fedcba9876543210
```

## Two-pass checklist

- Pass one: restate each semantic unit as a native technical author, matching the nearest sample in `docs/i18n/style-samples.md`.
- Pass two: check every clause against the source — nothing added, nothing dropped, every term per `terminology.md`, every inline code span verbatim.
- Last: read the counterpart alone, without the source beside it, and fix what only reads badly in isolation.
- Structure mirrors: same heading depths, same list kinds and counts, same table shape, byte-identical code fences, link targets with `.md` against `.zh.md`.
