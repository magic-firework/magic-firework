# Bilingual documentation implementation

English | [中文](impl.zh.md)

## Summary

This document specifies how to build the mechanism described in [intent.md](intent.md): the modules, the data, the algorithms, the command-line states, and the tests that make each invariant fail loudly. It gives parameters and contracts, not repository-specific policy; scope lists and budgets belong to the implementing repository.

## Module layout

Keep parsing and comparison in pure modules, so the command-line wrapper owns every read and write.

| Module | Owns | Side effects |
| --- | --- | --- |
| `translation-pairing.ts` | discovery scope, generated-region grammar, structural signature, parse helpers | none |
| `translation-pairing-record.ts` | section split, hashing, record parse, render, and diff | none |
| `translation-links.ts` | locale-aware link resolution and byte-preserving rewrite | repository reads |
| `verify-translation-pairing.ts` | command-line states, corpus walk, exit codes | reads and writes |
| `translation-brief.ts` | last-confirmed recovery and the minimal update brief | git history reads |
| `translation-prompt.ts` | template rendering and response parsing | none |

## Data model

Five values carry the whole mechanism; nothing indexes by file content.

```ts
interface PairPaths { source: string; zh: string; meta: string }
type SectionHashes = { en: string; zh: string }
type Record = ReadonlyMap<string, SectionHashes>
interface Region { slug: string; begin: number; end: number; text: string }
```

## Section hashing

Split both sides at every heading, pair section `i` with section `i`, and refuse to continue when the heading counts differ.

Each side hashes its top-level blocks joined by a newline, excluding fenced code blocks and generated regions, because the structural signature already requires those to be identical.

```ts
function sectionHash(blocks: string[]): string {
  return createHash('sha256').update(blocks.join('\n')).digest('hex').slice(0, 16)
}
```

Key a section by the English heading path, built from a depth stack of heading slugs; append `~2`, `~3`, and so on when a path repeats.

A section with no remaining blocks on either side gets no entry, so a section that only holds code never conflicts.

Front matter is not a section: hash it once into the leading `/` entry, which catches a translated title while leaving section keys stable.

Record text stays canonical, with fixed header comments, one key per section, and exactly two hash lines, so that hand edits and reorderings fail rather than pass.

```yaml
/architecture/seams:
  en: 1d425c445bfcc931
  zh: 834d486f88e68edf
```

## Link normalization

An English side links `foo.md` and a Chinese side links `foo.zh.md` for the same target, so both sides are normalized to one semantic target before hashing or signature comparison.

Accept a rewrite only when it provably keeps the parse: a complete, title-free destination on its opener's line, whose authored and replacement text both stay inside `[A-Za-z0-9._/:#%-]`.

When a rewrite is not provably parse-neutral, parse the normalized text again instead of shifting node offsets.

```ts
normalizeLinkEdits(markdown, tree, context): { content: string; edits: Edit[] }
// accept an edit only when isParseNeutralEdit() holds; otherwise re-parse
```

## Structural signature

Collect five sequences in document order and compare them element by element; a divergence reports the first differing index with both values.

| Field | Collected from | Comparison |
| --- | --- | --- |
| headings | depth of every heading | sequence equality |
| code | info string and body of every fence | byte equality |
| tables | row count and column count | sequence equality |
| lists | kind, start number, item count | sequence equality |
| links | resolved repository path plus query and fragment | sequence equality |

Exclude the language switcher by node offset, so the one legal cross-locale difference stops being a difference.

Resolve a link reference through its definition before comparing, so `[x][ref]` and `[x](url)` produce one result.

Do not collect heading text, link text, paragraph counts, or block order inside a section: those belong to the author.

## Generated regions

A region opens with `<!-- BEGIN GENERATED <slug> -->` and closes with `<!-- END GENERATED <slug> -->`, each on its own line.

Reject an unopened end marker, an unclosed begin marker, a nested begin marker, a slug mismatch, and any line that begins like a marker without parsing as one.

Render regions through the same module that parses them, so a generator and the check cannot disagree about what counts as a region.

Require identical bytes across the pair after locale link normalization, and place all translatable prose outside the markers.

## Discovery and completeness

1. Match `readme(\.md|\.zh\.md|\.i18n\.yaml)` case-insensitively at any depth, plus the named root documents.
2. Include every document under the documentation, decision-record, and package-source roots.
3. Exclude dependency trees, build output, vendored sources, and frozen archives.
4. Keep the manifest to an exclusion list alone, with no per-file rollout entries.
5. Build pair anchors from the union of `.zh.md` files and `.i18n.yaml` records, so a half-deleted pair is caught from either remnant.
6. Report a counterpart found for an excluded document, and report a missing counterpart for every in-scope source.

Require a complete trio for any pair that exists at all: a missing record is a violation, not an implicit confirmation.

## Command-line states

Five invocations, each with its own scope and failure code, so a narrow run never reads as a corpus-wide pass.

| Invocation | Scope | Failure |
| --- | --- | --- |
| no arguments | every in-scope source and pair anchor | exit 1 with one message per violation |
| `--list` | the same | never fails; prints status and counts |
| named pairs | the named pairs only | exit 2 for an excluded or absent anchor |
| `--write <pair...>` | the named pairs, creating records | exit 2 when a counterpart is missing |
| `--cached <files>` | the given records only | exit 1 on violation |

```sh
verify-translation-pairing                 # whole corpus, exit 1 on violation
verify-translation-pairing --list          # report only, never fails
verify-translation-pairing <pair...>       # named pairs, exit 2 on misuse
verify-translation-pairing --write <pair>  # re-record, requires explicit names
verify-translation-pairing --cached <file> # staged records, pre-commit
```

State in the success message of a named run that the corpus-wide run still applies.

## Recording and recovery

1. Read both sides of the named pair; fail loud when either is unreadable.
2. Compute the record from the current contents, never from the previous record.
3. Render the canonical text; skip the write when it already matches.
4. Write the record, then require a full check to pass in the same change.
5. On drift, recover the last confirmed text from the newest commit whose contents produce the recorded entries, and patch the counterpart at the narrowest mapped granularity.

Keep the recovery pass behind an explicit request, and never let it rewrite either document wholesale.

## Failure handling

- An unreadable counterpart throws before any record is written; no partial record reaches disk.
- A heading count mismatch throws with both counts and both paths.
- A malformed region marker throws; never repair it silently.
- A rewrite that cannot be proven parse-neutral falls back to a re-parse; never shift offsets on a guess.
- An excluded document with a counterpart is reported; the check never deletes the extra file.
- An absent named anchor exits 2, so misuse stays distinguishable from a violation.

## Test obligations

Each pure module carries tests that fail on a wrong result, because these defects otherwise pass silently.

1. A source without a counterpart fails the corpus-wide run and is reported as missing.
2. Editing one side alone fails, naming the changed section and the side that changed.
3. Two branches editing different sections leave independent record lines and merge without conflict.
4. A link that uses the wrong locale fails with its line number and the expected target.
5. A record with correct hashes but non-canonical formatting fails.
6. A generated region that differs outside locale paths fails, and one that differs only in locale paths passes.
7. A pair of excluded documents fails when a counterpart or record appears.

Add one negative case per failure message, and prove each by making the violation before trusting the check.

## Sequencing

1. Discovery and pair anchors, with the manifest.
2. Section split and the record, plus canonical rendering.
3. The structural signature.
4. Link normalization with its parse-neutrality guard.
5. Generated regions and their grammar.
6. The command-line states and exit codes.
7. The recovery brief, behind an explicit request.

Stop after step 4 and run the check on the whole corpus before adding recovery; a mechanism that reports correctly is useful without its repair path.
