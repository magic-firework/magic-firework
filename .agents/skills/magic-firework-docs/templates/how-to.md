# Template: how-to

Use this for a procedure under `docs/`. A how-to answers one question a reader arrives with, and it ends with the evidence that the procedure worked.

## Skeleton

```markdown
# <Verb> the <thing>

English | [中文](<name>.zh.md)

One orienting paragraph: what the reader finishes with, and the one prerequisite they must already have.

## Before you start

- The state the reader must be in, one bullet each.
- The command or file whose absence would waste their time.

## Steps

1. One action per step, in the order it must happen.
2. The exact command, path, or menu entry, in code.
3. What the reader should see after the step, so a divergence stops them early.

## Check that it worked

The command that proves the outcome, and the line in its output that is the proof.

## When it goes wrong

- The likely failure, and the fix.
- The failure that means the prerequisite was not met.
```

## Rules

- Procedures only. Design rationale belongs in a decision record; reference material belongs in the document that owns the subject.
- Every command must have been run against the current checkout before the step is written, and the output pasted is the output observed.
- Pair the document and record it in the same change; see [the pair template](bilingual-pair.md).
