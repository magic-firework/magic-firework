# Template: package contract README

Use this for a `README.md` beside the classes of a package under `src/main/java` or `src/client/java`. The doc gate enforces the six level-two sections, their order, the 100-word Summary, and the Model Experience form, so copy the skeleton exactly and translate the Chinese side against it.

## Skeleton

```markdown
# com.example.pkg

English | [中文](README.zh.md)

## Summary

At most 100 words: what a reader can do with this package, what it costs, and the one boundary that matters. No role narration, no type names unless the reader configures them.

## Configuration

The fields it accepts as a table, or one sentence saying it accepts none and where a future field would be read.

## Semantics

- Behaviour a reader cannot infer from type names, one bullet each.
- The side and the thread, where they decide whether a call is safe.
- The invariant that outlives this package, such as a registry id being permanent.

## Extension Points

Where new content is added, named precisely enough to edit without reading the package twice.

## Limitations

- Current constraints, one bullet each.
- A package with none registers that fact in `PackageContracts`.

## Model Experience

#### What an agent reads

Which files and how much context this package costs an agent before it can edit safely.

#### What an agent must be told

The rules the code cannot state: side, thread, permanence, hot-path cost.

#### What the code already states

The facts the README deliberately does not repeat.
```

## Rules

- A terse package writes one sentence under `## Model Experience` with no level-four blocks, and its reason lives in `PackageContracts.TERSE`.
- Forbidden in every section: comment or JSDoc restatement, generated-catalog restatement such as an event or tool table, another package's business.
- State what is true now. A limitation that no longer holds is a defect, not history.
- Add the Chinese counterpart and the record in the same change; see [the pair template](bilingual-pair.md).
