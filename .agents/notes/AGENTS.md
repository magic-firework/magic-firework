# Decision records

These rules govern what lands under `.agents/notes/`. The root [`AGENTS.md`](../../AGENTS.md) links here and holds every other rule.

For now, the decision record is the pull request body: what changed, what else was considered, and why it lost. Keep it to a paragraph.

Create `.agents/notes/<class>/yyyy-mm-dd-topic.md` only for a decision that a future reader will otherwise re-litigate and that code and comments cannot carry: why an id is permanent, why a mixin exists, why a whole approach was rejected. Record `## Problem`, `## Decision`, `## Alternatives considered`. A note that says the same thing as the code is noise (see [Prose, comments, and names](../../AGENTS.md#prose-comments-and-names)).

There is no index file: the name is the index entry. `<class>` is the area the decision belongs to (`registration`, `mixins`, `rendering`), the date is the day the note is written, and `topic` is a lowercase hyphenated phrase a reader can act on.

A note is an ordinary document for every documentation gate: it pairs with a Chinese counterpart, carries a consistency record, fits a word budget, and keeps one paragraph per line. The note's whole triplet is written in the change that records the decision.
