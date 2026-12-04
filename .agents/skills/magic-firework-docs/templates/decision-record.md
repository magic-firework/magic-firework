# Template: decision record

Use this for `.agents/notes/<class>/yyyy-mm-dd-topic.md`, where `<class>` is the area (`registration`, `mixins`, `rendering`) and `topic` is a lowercase hyphenated phrase a reader can act on. Write one only for a decision a future reader would otherwise re-litigate and that code and comments cannot carry.

## Skeleton

```markdown
# <The decision, as a sentence>

English | [中文](<name>.zh.md)

One paragraph: the decision, its date, and the area it belongs to.

## Problem

What forced a choice, and what breaks without one. No chronology and no play-by-play.

## Decision

What was chosen, stated as the rule a reader applies now.

## Alternatives considered

- The alternative, and the property that made it lose.
- The alternative that is still plausible, and the condition that would revive it.
```

## Rules

- Three sections, in this order, and no others. A note that restates the code is noise.
- Present tense, current state. Once the decision ships, a migration plan or an acceptance checklist is history and is deleted.
- The pull request body carries the paragraph-length version; a note is for the decision that will be re-argued.
- A note is an ordinary document for every gate: pair it, record it, keep it under budget.
