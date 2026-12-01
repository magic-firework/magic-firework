---
name: commit-policy
description: Use before making a commit to decide how many commits this change becomes, which prefix each carries, and whether it needs a second approver.
---

# Commit policy

The documentation standard says what a page must satisfy; this file says how the change that edits it is shaped and approved. Both are enforced by review, not by a gate.

## One kind of change per commit

One commit does one kind of change and carries exactly one prefix: `docs`, `feat`, `fix`, `test`, `refactor`, `chore`, `ci`, `build`, or `style`.

A `docs` commit contains no source, build script, lockfile, or CI configuration, and adds at most 120 lines net. The first landing of a new paired page may exceed that, one page per commit.

Introducing a rule together with the gate that enforces it is one commit, because a rule change and its gate change are one change; that commit is not a `docs` commit.

## Files that need a second approver

These files need a second approver who is not the author:

- `docs/AGENTS.md`
- `scripts/check_doc_style.py`
- `scripts/doc-budgets.json`
- `.github/PULL_REQUEST_TEMPLATE.md`
- CI configuration
- lockfiles
- assertions in existing tests

When no second reviewer exists, the commit message states that and attaches the gate output. The approval is recorded as missing, never as given.

## Changing a threshold, a check, or a ceiling

Relaxing a threshold, deleting a check, changing an assertion, or turning a failure into a skip is a separate commit that names the behavior that moved and the fact that moved with it. A gate that fails is not fixed by weakening it in the same commit that would have to pass.

A change to `scripts/doc-budgets.json` is a threshold change under that rule; the order it must follow and the bound on one step live in `docs/AGENTS.md`'s Word budgets section, and the argument goes in the pull request's Budget change section.
