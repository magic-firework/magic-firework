---
name: code-review
description: Use before requesting review on a change, or before approving one, to apply the documentation rules a gate cannot decide and to check that every contract change moved its home.
---

# Code review

Review is the only gate for the writing rules a check cannot decide, and a green gate proves only what the documentation standard's gate-limits section says it proves. Work the list below against the diff; each item is answered with a reason or a reference, never with a bare checkmark.

- Rule 1, current state only: a sentence that describes a previous state or this change is rewritten to state the behavior at HEAD, and the history moves to a commit message, a decision, or a postmortem.
- Rule 4, classification: the page or section still reads as one class — tutorial, reference, decision, or postmortem — and a step list inside a reference is split out rather than left to age.
- Rule 7, citations: every symbol, heading, and path resolves at HEAD, and no citation carries a line number or an absolute path.
- Rule 8, no restatement or narration: a paragraph the code, a test name, or a diff already states is deleted; a comment or file header states the contract it guards, never how it was derived.
- Rule 9, documents move with code: a changed schema bound, item tag layout, or observable behavior updates `docs/content-format.md` or the owning module `README.md` in the same commit, and a documentation pair lands as its three files together.
- Rule 10, scope: every lower-level fact is a link to its owner, and the page stays inside the subject its tree position gives it.
- Rule 11, references: current files are relative links, and history is cited by tag, release, or issue rather than a bare commit hash or an absolute path.
- Rule 12, titles: the first heading is the file name; a descriptive title belongs in the first sentence, not in the heading.

Run the slop checklist below as a second pass; each item names a symptom and the rule it violates, and any hit sends the paragraph back.

## Slop checklist

- A duplicated rule (rule 3): keep one home and turn the rest into links; a page added to a folder home without a row in that folder's index is unreachable from its home.
- A status annotation such as implemented, future, or not yet: the tree, manifests, and tests carry status instead.
- A hand-restated catalog such as schema bounds, test inventories, or fixture lists: point at the schema, the test, or the fixture directory.
- A reasoning transcript or a test walkthrough (rule 8): keep the contract or the durable reason and delete the derivation.
- The same rationale beside every sibling method: state it once at the owning capability.
- A paragraph wall carrying several rules and asides (rule 2): split it or demote the detail to its home.
- Emphasis inflation (rule 5): when everything is bold, capitalized, or critical, nothing stands out.

Three checks sit outside the rules and still fail review. A rule exception claimed in the diff must name its second approver and its record under `docs/decisions/`. A gate threshold, assertion, or test deleted or loosened in the same change needs its own commit, with the moved behavior named. A page over its ceiling in `scripts/doc-budgets.json` goes back unless the same change moves or compresses, and a raised ceiling without a `Budget change` section is treated as a missing submission.

The commit's own shape and the approvals it needs are [commit-policy](../commit-policy/SKILL.md)'s subject, not this page's.

The authoritative rule text is `docs/AGENTS.md`; this page only says what to inspect, so a disagreement about wording is resolved there.
