# AGENTS.md

This page owns two facts: which file holds which kind of fact, and what a sentence in a document must satisfy. A page that states a fact owned here is wrong twice, because the copy drifts and the link would not have.

## Ownership

| Fact | Home | Never stated in |
|---|---|---|
| A defect class that must not return | `docs/defensive-patterns/general.md` | session rules, postmortems |
| A rule every session follows | `AGENTS.md`, one to three lines each, linking its home | tutorials, examples, step-by-step procedures |
| Architecture and dependency direction | `docs/architecture.md` | module READMEs, format pages |
| Content format semantics | `docs/content-format.md` | module READMEs, gate sources |
| Current type and interface semantics | the module's `README.md`, created with the first contract change, as a pair | architecture pages, gate sources |
| Why this choice, what was rejected | `docs/decisions/YYYY-MM-DD-<topic>.md` | README, code comments |
| What happened | `docs/postmortem/YYYY-MM-DD-<topic>.md` | anywhere else |
| A repeatable procedure | `docs/cookbook/<topic>.md` | `AGENTS.md` |
| Process and criteria | `.agents/skills/<name>/SKILL.md` | copies of `docs/` facts, which stay links |
| A term and its translation | `docs/terminology.md` | per-page spelling choices |
| The pairing contract | `docs/i18n/README.md` | per-page restatements of the three files |
| Build and run requirements | `README.md` | `docs/` pages |
| Review-time evidence | `docs/engineering-review.md`, frozen and never edited | current-state pages |

A new fact picks its row before it picks its file. A fact that fits no row means a layer is missing, and the row is added here in the same change.

## Document structure

A document's subject and tree position fix its scope: describe its own subject at the detail that level allows, and its direct children only by purpose, responsibility, and high-level behavior. Lower-level detail belongs to the owning descendant and appears here as a link. The document type never widens that scope; a reference may be exhaustive only about its own subject.

Testing mechanisms, fixtures, and harnesses belong at the lowest owning level; a higher page links there instead of listing them.

Every in-scope page is one of the classes below. A substantial mix of two classes is split into two pages, and a small section belonging to the other class is labeled as such.

Before writing a tutorial, classify the reader's starting knowledge and each concept as beginner, intermediate, or advanced. Establish prerequisites before the concepts that depend on them, increase difficulty gradually, and move unnecessary advanced material to a later tutorial or a reference.

Author in this order: locate the page in the tree; set the detail its level permits; choose the class; for a tutorial, order concepts by prerequisite and difficulty; move descendant-owned detail to its owner; replace what remains with links.

## Writing rules

Each rule states the criterion a reviewer applies and the check that decides it, or says that only review can.

| # | Rule | Review criterion | Check |
|---|---|---|---|
| 1 | State the current state only | no used to, previously, no longer, or this change narration; history belongs to git, decisions, and postmortems | review only |
| 2 | One paragraph per line | the rendered paragraph count equals the source line count | `scripts/verify-md-wrap.ts` |
| 3 | One fact, one home | a second occurrence is a link, never a restatement | `scripts/check_doc_style.py` pinned facts, plus review |
| 4 | Classify before writing | one sentence names the class: tutorial, reference, decision, or postmortem | review only |
| 5 | Every adjective carries a criterion | delete the criterion and the sentence still stands, so the adjective was decoration | `scripts/check_doc_style.py` banned words and numbers needing evidence |
| 6 | Tables hold list-shaped facts only | causality and tradeoffs are sentences, not cells | `scripts/check_doc_style.py` table ratio and arrows |
| 7 | Cite a symbol or a heading, never a line number | the target resolves at HEAD | `scripts/verify-doc-refs.ts`, plus review |
| 8 | Do not restate code or narrate writing | a paragraph the code or a test already states is deleted; comments and file headers state the contract, never the derivation | review only |
| 9 | Update the documentation with the code | a contract change updates its home in the same commit | review only, via `.agents/skills/code-review/SKILL.md` |
| 10 | Describe only the page's own subject | every lower-level fact is a link, and the class does not widen the scope | review only |
| 11 | Cite history by tag, release, or issue | current files use relative links; no bare commit hash and no absolute path in a maintained page | `scripts/verify-doc-refs.ts` for links, review for the rest |
| 12 | Title the page with its file name | the first heading equals the file name, including any locale suffix | `scripts/verify-doc-titles.ts` |

A rule whose criterion cannot be applied to a diff does not enter this table. Rules 1, 4, 8, 9, and 10 are review-only; rules 2, 3, 5, 6, 7, 11, and 12 are decided by the named check, with review covering what the check cannot see.

## Documentation classes

A tutorial is one ordered path to a result and introduces only what that step needs; a reference defines a lookup range and the current behavior and has no teaching order; a decision records a choice, its rejected alternatives, and the conditions that would reopen it; a postmortem records what happened, in time order, for readers who were not there. Mixing a tutorial into a reference is the most common way a page starts lying, because the steps age while the definitions do not. If you cannot say in one sentence which class a page belongs to, two classes are mixed and the page is split before it is written.

## Slop checklist

Hunt these before requesting review; each names what to replace, not what to feel.

- A duplicated rule: search a distinctive phrase, keep one home, and turn the rest into links.
- History outside its tier: state the current fact and link the owner.
- Status annotations such as implemented, future, or not yet: the tree, manifests, and tests carry status instead.
- Hand-restated catalogs such as schema bounds, test inventories, or fixture lists: point at the schema, the test, or the fixture directory.
- Reasoning transcripts and test walkthroughs: keep the contract or the durable reason and delete the derivation.
- The same rationale beside every sibling method: state it once at the owning capability.
- A paragraph wall carrying several rules and asides: split it or demote the detail to its home.
- Emphasis inflation: when everything is bold, capitalized, or critical, nothing stands out.

## Change budget and approvals

- One commit does one kind of change, carrying one prefix: `docs`, `feat`, `fix`, `test`, `refactor`, `chore`, `ci`, `build`, or `style`.
- A `docs` commit contains no source, build script, lockfile, or CI configuration and adds at most 120 lines net; the first landing of a new paired page may exceed that, one page per commit.
- These files need a second approver who is not the author: this page, `scripts/check_doc_style.py`, CI configuration, lockfiles, and assertions in existing tests.
- Relaxing a threshold, deleting a check, changing an assertion, or turning a failure into a skip is a separate commit that names the behavior that moved and the fact that moved with it.
- When no second reviewer exists, the commit message states that and attaches the gate output; the approval is recorded as missing, never as given.

## Gate limits

A green gate proves only the recorded check on this exact content; it does not prove the fact true, the translation faithful, or the page reviewed. Every gate states in its header the rule text it enforces and its boundary, so a rule change and its gate change are one change.

## Repository references

Current files are cited with relative Markdown links, and the link text names the target rather than saying "here".

Historical evidence uses a tag, a release, or an issue number. A maintained page does not cite a bare commit hash, because a hash names a byte object rather than something a reader can follow.

A maintained page does not cite an absolute filesystem path. `scripts/verify-doc-refs.ts` decides links and anchors; the hash, the absolute path, and the link text are review items.

The frozen `docs/engineering-review.md` keeps its review-time references and is never edited to match a file that moved.

## Change-story routing

The changed state of the repository belongs to git, decisions, and postmortems. A merged pull request or an issue may be cited as evidence only in a decision or a postmortem; on any other page an issue reference is allowed as the owner of deferred work, and a narration of what changed is not.

## Review checklist

- [ ] Rule 1: no sentence describes a previous state or this change.
- [ ] Rule 4: the page names its class, and the sections serve that class.
- [ ] Rule 7: every citation resolves to a symbol, heading, or path at HEAD; no line numbers, no absolute paths.
- [ ] Rule 8: no paragraph restates what the code or a test already says, and no comment explains its own derivation.
- [ ] Rule 9: every contract or type change updates its home in the same commit, and a paired page moved with its counterpart and record.
- [ ] Rule 10: every lower-level fact is a link to its owner, and the page stays inside its subject.
- [ ] Rule 11: history is cited by tag, release, or issue; no bare commit hash and no absolute path.
- [ ] Rule 12: the first heading is the file name, locale suffix included.
- [ ] Slop checklist: the diff carries no duplicated rule, status annotation, hand-restated catalog, reasoning transcript, or paragraph wall.
