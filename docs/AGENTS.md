# AGENTS.md

This page owns two facts: which file holds which kind of fact, and what a sentence in a document must satisfy.

## Ownership

| Fact | Home | Never stated in |
|---|---|---|
| A defect class that must not return | [docs/defensive-patterns/general.md](defensive-patterns/general.md) | session rules, postmortems |
| A rule every session follows | [AGENTS.md](../AGENTS.md), one to three lines each, linking its home | tutorials, examples, step-by-step procedures |
| Architecture and dependency direction | [docs/architecture.md](architecture.md) | module READMEs, format pages |
| Content format semantics | [docs/content-format.md](content-format.md) | module READMEs, gate sources |
| Current type and interface semantics | the module's `README.md`, created with the first contract change, as a pair | architecture pages, gate sources |
| Why this choice, what was rejected | `docs/decisions/YYYY-MM-DD-<topic>.md` | README, code comments |
| What happened | `docs/postmortem/YYYY-MM-DD-<topic>.md` | anywhere else |
| A repeatable procedure | `docs/cookbook/<topic>.md` | `AGENTS.md` |
| Process and criteria | `.agents/skills/<name>/SKILL.md` | copies of `docs/` facts, which stay links |
| A term and its translation | [docs/terminology.md](terminology.md) | per-page spelling choices |
| The pairing contract | [docs/i18n/README.md](i18n/README.md) | per-page restatements of the three files |
| Build and run requirements | [README.md](../README.md) | `docs/` pages |
| A commit's shape and the approvals it needs | [commit-policy](../.agents/skills/commit-policy/SKILL.md) | commit messages that restate a prefix list |
| A page's word ceiling | [scripts/doc-budgets.json](../scripts/doc-budgets.json) | `docs/AGENTS.md`, `AGENTS.md`, module READMEs |

A folder is a home only through its index page: the folder's `README.md` states what belongs there, names its page-naming pattern, and lists every page it holds. The table names that index page as a link whose text ends in `/`; a home that no page has realized yet stays a path pattern in inline code, and the first page landing there brings the index page with it.

A new fact picks its row before it picks its file. A fact that fits no row means a layer is missing, and the row is added here in the same change.

## Document structure

A document's subject and tree position fix its scope: describe its own subject at the detail that level allows, and its direct children only by purpose, responsibility, and high-level behavior. Lower-level detail belongs to the owning descendant and appears here as a link.

Every in-scope page is one of four classes. A tutorial is one ordered path to a result: classify the reader's starting knowledge and each concept as beginner, intermediate, or advanced, establish prerequisites before the concepts that depend on them, increase difficulty gradually, and move material the result does not need to a later tutorial or a reference. A reference defines a lookup range and the current behavior and has no teaching order. A decision records a choice, its rejected alternatives, and the conditions that would reopen it. A postmortem records what happened, in time order, for readers who were not there. A substantial mix of two classes is split into two pages, and a small section belonging to the other class is labeled as such; if one sentence cannot name the class, two classes are mixed.

## Writing rules

| # | Rule | Review criterion | Check |
|---|---|---|---|
| 1 | State the current state only | no used to, previously, no longer, or this change narration; history belongs to git, decisions, and postmortems | review only |
| 2 | One paragraph per line | the rendered paragraph count equals the source line count | [scripts/verify-md-wrap.ts](../scripts/verify-md-wrap.ts) |
| 3 | One fact, one home | a second occurrence is a link, never a restatement; a page inside a folder home is listed in that folder's index | [scripts/verify-doc-homes.ts](../scripts/verify-doc-homes.ts) for folder homes, plus review |
| 4 | Classify before writing | one sentence names the class: tutorial, reference, decision, or postmortem | review only |
| 5 | Every adjective carries a criterion | delete the criterion and the sentence still stands, so the adjective was decoration | review only |
| 6 | Tables hold list-shaped facts only | causality and tradeoffs are sentences, not cells | review only |
| 7 | Cite a symbol, a heading, or a path, never a line number | the target resolves at HEAD | [scripts/verify-doc-refs.ts](../scripts/verify-doc-refs.ts), plus review |
| 8 | Do not restate code or narrate writing | a paragraph the code or a test already states is deleted; comments and file headers state the contract, never the derivation | review only |
| 9 | Update the documentation with the code | a contract change updates its home in the same commit | review only, via [code-review](../.agents/skills/code-review/SKILL.md) |
| 10 | Describe only the page's own subject | every lower-level fact is a link, and the class does not widen the scope | review only |
| 11 | Cite history by tag, release, or issue | current files use relative links whose text names the target; no bare commit hash and no absolute path in a maintained page | [scripts/verify-doc-refs.ts](../scripts/verify-doc-refs.ts) for links, review for the rest |
| 12 | Title the page with its file name | the first heading equals the file name, including any locale suffix | [scripts/verify-doc-titles.ts](../scripts/verify-doc-titles.ts) |

Rules 1, 4, 5, 6, 8, 9, and 10 are review-only; rules 2, 7, 11, and 12 are decided by the named check, rule 3's check decides its folder half, and review covers what no check can see. A rule whose criterion cannot be applied to a diff does not enter this table.

## Gate limits

A green gate proves only the recorded check on this exact content; it does not prove the fact true, the translation faithful, or the page reviewed. Every gate states in its header the rule text it enforces and its boundary, so a rule change and its gate change are one change.

A gate reads the pages [scripts/doc-scope.ts](../scripts/doc-scope.ts) lists: gate roots, one walk, reasoned exclusions; a page no check reads fails [scripts/verify-doc-coverage.ts](../scripts/verify-doc-coverage.ts).

## Word budgets

A page stays at or below its ceiling in `scripts/doc-budgets.json`; the gate counts whitespace-separated tokens over the whole file, so `wc -w` agrees with it, and budgeted pages are written in English. A ceiling is a trigger, not a verdict: being under one certifies nothing, and being over one starts a three-step decision rather than a deletion. Move a proposition that belongs to another home, delete the derivation around the propositions that remain, and only then raise the ceiling by at most a tenth of the measured count, rounded up to the next ten, with the record in `.github/PULL_REQUEST_TEMPLATE.md`; anything larger means the page splits. Draft with `npm run verify:doc-budgets -- --list`, which never fails.

## Change-story routing

The changed state of the repository belongs to git, decisions, and postmortems. A merged pull request or an issue is evidence only there; elsewhere an issue may own deferred work, but a narration of what changed may not appear.
