# Documentation standard

English | [中文](AGENTS.zh.md)

This page owns two facts: which file holds which kind of fact, and what a sentence in a document must satisfy. A page that states a fact owned here is wrong twice, because the copy drifts and the link would not have.

## Ownership

| Fact | Home | Never stated in |
|---|---|---|
| A defect class that must not return | `docs/defensive-patterns/general.md` | session rules, postmortems |
| A rule every session follows | `AGENTS.md`, one to three lines each, linking its home | tutorials, examples, step-by-step procedures |
| Content format semantics | `docs/content-format.md` | module READMEs, gate sources |
| Current type and interface semantics | the module's `README.md`, created with the first contract change, as a pair | architecture pages, gate sources |
| Why this choice, what was rejected | `docs/decisions/YYYY-MM-DD-<topic>.md` | README, code comments |
| What happened | `docs/postmortem/YYYY-MM-DD-<topic>.md` | anywhere else |
| A repeatable procedure | `docs/cookbook/<topic>.md` | `AGENTS.md` |
| Process and criteria | `.agents/skills/<name>/SKILL.md` | copies of `docs/` facts, which stay links |

A new fact picks its row before it picks its file. A fact that fits no row means a layer is missing, and the row is added here in the same change.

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
| 8 | Do not restate code or narrate writing | a paragraph the code or a test already states is deleted | review only |
| 9 | Update the documentation with the code | a contract change updates its home in the same commit | review only, via `.agents/skills/code-review/SKILL.md` |

A rule whose criterion cannot be applied to a diff does not enter this table. Rules 1, 4, 7, 8, and 9 cannot be decided mechanically, so they live in the review checklist and nowhere else.

## Documentation classes

A tutorial is one ordered path to a result and introduces only what that step needs; a reference defines a lookup range and the current behavior and has no teaching order; a decision records a choice, its rejected alternatives, and the conditions that would reopen it; a postmortem records what happened, in time order, for readers who were not there. Mixing a tutorial into a reference is the most common way a page starts lying, because the steps age while the definitions do not. If you cannot say in one sentence which class a page belongs to, two classes are mixed and the page is split before it is written.

## Change budget and approvals

- One commit does one kind of change, carrying one prefix: `docs`, `feat`, `fix`, `test`, `refactor`, `chore`, `ci`, `build`, or `style`.
- A `docs` commit contains no source, build script, lockfile, or CI configuration and adds at most 120 lines net; the first landing of a new paired page may exceed that, one page per commit.
- These files need a second approver who is not the author: this page, `scripts/check_doc_style.py`, `scripts/check_comments.py`, CI configuration, lockfiles, and assertions in existing tests.
- Relaxing a threshold, deleting a check, changing an assertion, or turning a failure into a skip is a separate commit that names the behavior that moved and the fact that moved with it.
- When no second reviewer exists, the commit message states that and attaches the gate output; the approval is recorded as missing, never as given.

## Gate limits

A green gate proves only the recorded check on this exact content; it does not prove the fact true, the translation faithful, or the page reviewed. Every gate states in its header the rule text it enforces and its boundary, so a rule change and its gate change are one change.

## Change-story routing

The changed state of the repository belongs to git, decisions, and postmortems. A merged pull request or an issue may be cited as evidence only in a decision or a postmortem; on any other page an issue reference is allowed as the owner of deferred work, and a narration of what changed is not.

## Review checklist

- [ ] Rule 1: no sentence describes a previous state or this change.
- [ ] Rule 4: the page names its class, and the sections serve that class.
- [ ] Rule 7: every citation resolves to a symbol, heading, or path at HEAD; no line numbers, no absolute paths.
- [ ] Rule 8: no paragraph restates what the code or a test already says.
- [ ] Rule 9: every contract or type change updates its home in the same commit, and a paired page moved with its counterpart and record.
