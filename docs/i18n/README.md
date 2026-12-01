# Bilingual documentation

English | [中文](README.zh.md)

This repository maintains every document in scope in English and Simplified Chinese. This page states the pairing contract, the gate that enforces it, the scope, and the exclusions; [translation-rules.md](translation-rules.md) governs how a counterpart is written; [terminology.md](../terminology.md) is the terminology source of truth. Either language may be authored first, and the counterpart is written in the same change.

## The pairing contract

- **Both languages carry equal authority.** Either side may be authored and reviewed first, and that side is the source for that update. Neither file outranks the other; what binds them is that they must say the same thing.
- **A pair is three sibling files.** The English `foo.md`, the Chinese `foo.zh.md`, and a consistency record `foo.i18n.yaml`, all in one directory. No locale directories, no separate translation repository, no interleaved bilingual files. A pair merges whole: no change lands one language without the other two files.
- **The consistency record.** `foo.i18n.yaml` holds one entry per heading section that still carries language-specific content. The key is the English side's heading-slug path (`/` for text before the first heading; a repeated path gets `~2`, `~3`, …), and the entry holds one hash per side:

  ```yaml
  /foo:
    en: 41d772192075e133
    zh: dda91c6c670cfd9d
  /foo/usage:
    en: 86940bea4a3c7ed6
    zh: de78429597783c7f
  ```

  Section `i` of one side pairs with section `i` of the other. Each side's hash covers every top-level block of the section except fenced code blocks, the language switcher, and generated regions, content the gate already requires to be identical across the pair. A section with no remaining blocks has no entry. Editing a code block, regenerating a region, or fixing a link's locale leaves the record unchanged, and edits to different sections change separate record lines, so Git's default text merge composes them. A record conflicts only when both branches changed hashed content in the same section; resolve the Markdown, then re-record the pair. An out-of-sync pair is patched minimally against the edited side's diff, never re-translated whole; the gate names each changed section.
- **Language switcher.** The Chinese file links back immediately after its H1 heading with `[English](foo.md) | 中文`. The English file reciprocates there with `English | [中文](foo.zh.md)`. The switcher is the only legal cross-locale link, and the gate checks its exact text and position.
- **Structure mirrors the counterpart.** Heading depths and order, list kinds and ordered-list starts, item counts, table row and column counts, verbatim code blocks, and semantic link targets with their query and fragment match one to one. A relative document link into the corpus uses `.md` on the English side and `.zh.md` on the Chinese side; a target outside the corpus keeps its authored path. See [translation-rules.md](translation-rules.md) for the preservation rules.

## The gate: verify-translation-pairing

`npm run i18n:check` runs the gate in [`scripts/i18n/`](../../scripts/i18n) over the whole corpus; `npm ci` installs its dependencies, and CI runs it before Gradle. It enforces the contract mechanically:

1. Every document in scope has a complete pair. README discovery matches the basename case-insensitively, so a future `sub/readme.md` enters scope without a manifest edit.
2. Every pair artifact that exists is complete and consistent: the three files are present, the record is canonical and its entries equal the entries computed from the current contents, both sides carry the language switcher, every ordinary relative document link uses its own side's locale, generated regions are byte-identical after locale normalization, and the structural signatures agree in order.
3. Files listed in [`manifest.json`](../../scripts/i18n/manifest.json) as excluded have no `.zh.md` and no `.i18n.yaml`; an excluded document that gains either is reported, never deleted.

`npm run i18n:list` prints one row per pair, `ok`, `missing`, `out-of-sync`, or the class of the first violation. It never fails; the rows that are not `ok` identify what the normal check rejects.

`npm run i18n:check -- <pair...>` checks only the named pairs, where any of the three files or the bare stem names a pair, so an update loop verifies its own pair in seconds. `npm run i18n:write -- <pair...>` re-records the named pairs after the counterpart has been brought along; it requires names, and it writes nothing for a pair that still violates structure, the switcher, or a link locale. That YAML diff is the reviewable act of confirming consistency.

The practical rule this gate creates: **when a change edits either side of a paired document, the same change updates the counterpart in one terminology-guided pass and re-records the pair with `npm run i18n:write -- <pair>`.** A pair left out of sync is red in CI.

The gate's limit, stated plainly: **a green gate means the pair was confirmed consistent at these exact contents, not that the confirmation was sound.** It checks hashes and Markdown structure; it cannot judge whether the two sides say the same thing, or whether the wording is accurate, well-termed, and natural. A re-recorded pair with a sloppy counterpart passes the gate and must not pass review.

## Scope and exclusions

**Scope**: the root `README.md`, every non-vendor README at any depth, and every active document under `docs/**`. Discovery is automatic, so a new document under `docs/` enters scope the moment it lands; the manifest holds no per-file rollout list.

**Discovery exclusions**: `.git`, `.gradle`, `build`, `out`, `bin`, `run`, `logs`, `.pi`, `.vscode`, `.settings`, `.ruff_cache`, `node_modules`, and `scripts/fixtures`. These trees hold build output, local state, or fixture corpora, not evolving documents.

**Outside scope**: the root `AGENTS.md`, `comments.md`, and `.agents/skills/**` are session and process instructions rather than maintained pages, so they stay single-language; scope covers the root `README.md` and every page under `docs/**`.

Generated regions carry no translated prose: a generator writes identical bytes into both sides and localizes only paired-document links. Regenerating a region therefore never requires a manual Chinese update or a new record. This repository has no generator yet; the region grammar is pinned by the gate's tests so that the first generator cannot disagree with the check.

**Excluded** (never paired, and the gate rejects a `.zh.md` or `.i18n.yaml` for them):

- [AGENTS.md](../AGENTS.md) — the documentation standard, maintained in English because it states rules for maintainers rather than content a reader consumes in one language.
- [engineering-review.md](../engineering-review.md) — a frozen review snapshot, not an evolving document.
- [terminology.md](../terminology.md) — bilingual by construction: one table holding both languages.
- [terminology.md](terminology.md) — the imported reference glossary, bilingual by construction.
- [style-samples.md](style-samples.md) — bilingual by construction: English source and Chinese sample side by side.
- [translation-prompt.md](translation-prompt.md) — the prompt template of a translation pipeline, whose body enters a model request verbatim.

**Universal requirement**: every current or future document in scope merges as a complete bilingual pair.

## Division of labor

A change updates the counterpart directly in one terminology-guided pass after loading [terminology.md](../terminology.md); it does not delegate to a separate translation review. The gate owns pair completeness, recorded hashes, the switcher, link locales, generated-region equality, and the structural signature. Review owns everything the signature cannot encode: whether the two sides say the same thing, whether the terms match the glossary, and whether the prose reads as native technical writing. The prompt pipeline mentioned in the imported pages is not part of this repository; no such pipeline runs here.
