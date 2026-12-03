# README.md

English | [中文](README.zh.md)

This repository maintains every document in scope in English and Simplified Chinese. [translation-rules.md](translation-rules.md) governs how a counterpart is written; [terminology.md](../terminology.md) is the terminology source of truth. Either language may be authored first, and the counterpart is written in the same change.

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

  Section `i` of one side pairs with section `i` of the other. Each side's hash covers every top-level block of the section except fenced code blocks, the language switcher, and generated regions. A section with no remaining blocks has no entry. Editing a code block, regenerating a region, or fixing a link's locale leaves the record unchanged, and edits to different sections change separate lines, so Git's text merge composes them. A record conflicts only when both branches changed hashed content in the same section; resolve the Markdown, then re-record the pair. An out-of-sync pair is patched minimally against the edited side's diff, never re-translated whole; the gate names each changed section.
- **Language switcher.** The Chinese file links back immediately after its H1 heading with `[English](foo.md) | 中文`. The English file reciprocates there with `English | [中文](foo.zh.md)`. The switcher is the only legal cross-locale link, and the gate checks its exact text and position.
- **Structure mirrors the counterpart.** Heading depths and order, list kinds and ordered-list starts, item counts, table row and column counts, verbatim code blocks, and semantic link targets with their query and fragment match one to one. A relative document link into the corpus uses `.md` on the English side and `.zh.md` on the Chinese side; a target outside the corpus keeps its authored path. See [translation-rules.md](translation-rules.md) for the preservation rules.

## The gate: verify-translation-pairing

`npm run i18n:check` runs the gate in `scripts/i18n/` over the whole corpus; `npm ci` installs its dependencies, and CI runs it before Gradle. It enforces the contract mechanically:

1. Every document in scope has a complete pair. README discovery matches the basename case-insensitively.
2. Every pair artifact that exists is complete and consistent: the three files are present, the record is canonical and its entries equal the entries computed from the current contents, both sides carry the language switcher, every ordinary relative document link uses its own side's locale and resolves to a file on disk, generated regions are byte-identical after locale normalization, and the structural signatures agree in order.
3. Files listed in [`manifest.json`](../../scripts/i18n/manifest.json) as excluded have no `.zh.md` and no `.i18n.yaml`; an excluded document that gains either is reported, never deleted.

`npm run i18n:list` prints one row per pair, `ok`, `missing`, `out-of-sync`, or the class of the first violation. It never fails.

`npm run i18n:check -- <pair...>` checks only the named pairs, where any of the three files or the bare stem names a pair. `npm run i18n:write -- <pair...>` re-records the named pairs after the counterpart has been brought along; it requires names, and it writes nothing for a pair that still violates structure, the switcher, or a link locale. That YAML diff is the reviewable act of confirming consistency.

The practical rule this gate creates: **when a change edits either side of a paired document, the same change updates the counterpart in one terminology-guided pass and re-records the pair with `npm run i18n:write -- <pair>`.**

The gate's limit, stated plainly: **a green gate means the pair was confirmed consistent at these exact contents, not that the confirmation was sound.** It checks hashes and Markdown structure; review owns everything the signature cannot encode, namely whether the two sides say the same thing, whether the terms match the glossary, and whether the prose reads as native technical writing. A re-recorded pair with a sloppy counterpart passes the gate and must not pass review.

## Scope and exclusions

**Scope**: the root `README.md`, every non-vendor README at any depth, and every active document under `docs/**`. Discovery is automatic; the manifest holds no per-file rollout list.

**Discovery exclusions**: `.git`, `.gradle`, `build`, `out`, `bin`, `run`, `logs`, `.pi`, `.vscode`, `.settings`, `.ruff_cache`, `node_modules`, and `scripts/fixtures`. These trees hold build output, local state, or fixture corpora.

**Outside scope**: the root `AGENTS.md` and `.agents/skills/**` are session and process instructions rather than maintained pages, so they stay single-language.

Generated regions carry no translated prose: a generator writes identical bytes into both sides and localizes only paired-document links, so regenerating a region requires neither a manual Chinese update nor a new record. This repository has no generator yet; the region grammar is pinned by the gate's tests so that the first generator cannot disagree with the check.

**Excluded** (never paired, and the gate rejects a `.zh.md` or `.i18n.yaml` for them):

An exclusion here is a pairing decision, not a reprieve from review: the documentation gates read their own list in `scripts/doc-scope.ts`, so an unpaired page is still judged for its links, its paragraphs, its code blocks, and its title.

- [AGENTS.md](../AGENTS.md) — the documentation standard, maintained in English because it states rules for maintainers rather than content a reader consumes in one language.
- [terminology.md](../terminology.md) — bilingual by construction: one table holding both languages.
- [terminology.md](terminology.md) — the imported reference glossary, bilingual by construction.
- [style-samples.md](style-samples.md) — bilingual by construction: English source and Chinese sample side by side.
- [translation-prompt.md](translation-prompt.md) — the prompt template of a translation pipeline, whose body enters a model request verbatim. No such pipeline runs here.
