---
name: postmortem
description: Use after an incident, a silent data loss, a user-visible failure, or a defect that reached the main branch past the gates, to write the record the next maintainer needs.
---

# Postmortem

Write one page at `docs/postmortem/YYYY-MM-DD-<topic>.md`, landed as a documentation pair. Putting the first page in a folder that holds none also lands that folder's index pair, lists the page there, and turns the ownership table's naming pattern into a link to that index. What happened belongs to the postmortem and nowhere else; a behavior change or a rule that comes out of it moves to its own home in the same or the next change.

Record, in this order: what a user or operator observed, the impact with its bounds, the timeline of the event and of the response, the root cause in terms of the symbol or data that was wrong, why the gates and the review missed it, and the follow-up with an owner. Cite commits and symbols, never line numbers, and state times with their timezone.

The follow-up is a change, not a resolution: a defect a gate could have caught becomes a gate with a counter-example test, a defect a rule could have caught becomes a rule in `docs/defensive-patterns/general.md`, and a defect neither could have caught is a review checklist item with its own wording. A postmortem that ends at "be more careful" is unfinished.

If the same defect class occurs twice, the rule or the gate is wrong; fix it there instead of writing a third narrative.
