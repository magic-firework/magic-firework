# Documents from another branch arrive only with the code or rule they document

English | [中文](2026-12-06-surplus-documents.zh.md)

This record settles which documents this repository takes from the other branches and which it leaves where they are. It belongs to the documentation and toolchain area and is written 2026-12-06; it judges documents only, while [gate families](2026-12-06-doc-gate-family-verdicts.md) settles how the pages here are checked.

## Problem

Two branches carry documents this one does not: `origin/docs/word-ceilings` holds eleven pages and skills beyond this branch's set, and `origin/main` adds four files of its own. Taking them wholesale imports the code they describe, or a second copy of a fact this repository already owns, and both drift. Leaving them undecided means the next reader copies one in by hand and creates the second copy anyway.

## Decision

A document arrives only when two conditions hold together: the code or the rule it documents arrives in the same change, and the document lands as a whole triplet — English side, Chinese counterpart, consistency record — with a ceiling in `DocBudgets` and the gate that reads it. A NOT-TAKEN verdict stands only while the home it names still holds the fact; a reader who finds that home silent reopens the row.

| Document | Verdict | Where the fact lives, or when it arrives |
| --- | --- | --- |
| `README.md` with its pair and record | NOT-TAKEN | Build and requirements are the Commands and CI paragraphs of `AGENTS.md`; the licence is `LICENSE`, named by its vendoring rule; the pre-commit hook belongs to a host this repository does not carry |
| `docs/architecture.md` | TAKEN | Arrived with the content system whose dependency direction it states |
| `docs/content-format.md` | TAKEN | Arrived with the content system; the schemas under `src/main/resources/schemas` are its structural half |
| `docs/defensive-patterns/README.md`, `general.md` | NOT-TAKEN | The one rule the folder owns, the empty catch, is stated in `docs/linting.md`; a second defect class is what creates the folder |
| `docs/terminology.md` | NOT-TAKEN | `docs/i18n/terminology.md` is the one table |
| `docs/i18n/translation-prompt.md` | NOT-TAKEN | A prompt for another branch's model call; the procedure here is the skill's `references/translation-quality.md` |
| `.agents/skills/code-review/` | NOT-TAKEN | The commit and pull-request rules of `AGENTS.md`, and the slop checklist in `docs/AGENTS.md` |
| `.agents/skills/commit-policy/` | NOT-TAKEN | The commit and pull-request rules of `AGENTS.md` |
| `.agents/skills/pre-push-checks/` | NOT-TAKEN | The Commands and run-relevant-checks-locally sections of `AGENTS.md` |
| `.agents/skills/postmortem/` | NOT-TAKEN | No page class here records what happened; the tier table in `docs/AGENTS.md` has no home for one, and adding that home is its own decision |
| `.agents/skills/dsh-trim-cot-leakage/` | NOT-TAKEN | Imported from another project: its examples cite paths and tools that do not exist here |
| `CHANGELOG.md` | NOT-TAKEN | Pre-1.0 with no released version; the first entry belongs to the release that creates it |
| `comments.md`, `constraints.md` | NOT-TAKEN | Parameters of the Python compliance scripts; the rules that survive are `docs/linting.md` and the Checkstyle configuration |
| `docs/engineering-review.md` | NOT-TAKEN | A review snapshot of another branch's code; decisions here live in `.agents/notes/` |

Two verdicts are in use:

- TAKEN — the document travels with the code that gives it a subject, as a whole triplet.
- NOT-TAKEN — the fact already has a home here, and a second copy would drift from that home.

The merge that brought the content system brought every other row in as well, since a merge cannot refuse a file the other side added; this change deleted them again, so each NOT-TAKEN row is a deletion the reviewer can see rather than a verdict nobody carried out. Nothing here changes which gates exist; [the gate record](2026-12-06-doc-gate-family-verdicts.md) settles those.

## Alternatives considered

- Take every page and settle each one afterwards: it costs two files and a record per page to host facts about code this branch does not have, and `docs/terminology.md` would fork from `docs/i18n/terminology.md` on its first edit.
- Take `defensive-patterns` alone, because an empty-catch gate cites it: the rule needs one home, and `docs/linting.md` already is that home for Java rules, so the second home is exactly what this record forbids.
- Revisit when a NOT-TAKEN home goes silent: the content JSON schemas have no Java validator now that the Python one left, so the row that names `docs/linting.md` for script parameters is the first to re-read.
