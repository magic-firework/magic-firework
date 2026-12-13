# com.magic.firework.core

English | [中文](README.zh.md)

## Summary

The bottom of the mod: vectors, rigid transforms, ids, seeded randomness, budgets and the two limit tables. Nothing here imports another mod package or a Minecraft type, so a plain JVM test drives all of it and every layer above shares one implementation.

## Configuration

No configuration fields. The two limit tables are the contract instead: `ContentLimits` fixes what the data format may contain, and `FireworkLimits` holds the server policy the config file tunes.

## Semantics

- A `Seed` is owned, never global: a node derives its stream from the base seed and its path, so adding a sibling cannot shift anyone else's noise.
- A `Meter` is passed to the call that spends, because a static counter would let one show borrow another show's allowance.
- `PointBudget` is written only on the client tick; a claim that misses its tick is dropped and counted rather than queued.
- `Id` parses `namespace:path` without importing `ResourceLocation`, so the model compiles without the game; the platform layer converts at its boundary.
- `Vec3` and `Transform` are immutable, and a transform composes as a matrix rather than as Euler angles so nesting cannot drift.

## Extension Points

- A new hard limit is a constant in `ContentLimits`; a new tunable one is a field with a setter in `FireworkLimits` plus the read where it is enforced.
- A new value type belongs here only if it needs nothing from the game and nothing from another mod package.

## Limitations

- The no-Minecraft rule is held by intent, not by a check: one game import here would drag the whole model onto the client classpath.
- Nothing here owns identity of an NBT value; anything that must round-trip goes through `content.NbtTree`.

## Model Experience

#### What an agent reads

Nine small classes, each a value type, a counter or a table; their Javadoc states the units, the ranges and the side.

#### What an agent must be told

Every evaluation receives its `Budget` and its `Seed` as arguments, so a field added here is shared by every world in the JVM — keep this package free of mutable static state.

#### What the code already states

The arithmetic and the ranges are in the Javadoc of the class that owns them, so this README does not repeat them.
