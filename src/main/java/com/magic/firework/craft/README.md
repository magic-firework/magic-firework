# com.magic.firework.craft

English | [中文](README.zh.md)

## Summary

The blueprint: a recipe frozen into item data. Writing a blueprint prices the whole rocket tree once and stores the bill beside the profile, so a written blueprint keeps its price when a data pack changes, and crafting it back checks every ingredient against that frozen bill.

## Configuration

No configuration fields. A blueprint's tag holds a format version, the source rocket tag and the frozen cost list; the cost is derived from attributes and `FireworkLimits` values, never from a table.

## Semantics

- A blueprint is written exactly when it carries a `source`; the writing recipe accepts only a blank one, so a written blueprint can never be edited.
- A cost entry stores an item id and a count, so the bill stays readable without the game running; the item is resolved and validated only at craft time.
- A nested rocket costs what its children cost on top of itself, and every number in the bill is a clamped attribute or a limit constant.
- The bill is a snapshot: changing a data pack never reprices a blueprint that is already written.

## Extension Points

- A new ingredient rule is a branch in `FormulaCost`; a new way to read the bill is a method on `BlueprintData`.

## Limitations

- A bill whose item no longer exists cannot be crafted, and it fails at craft time rather than at load time.
- The format version is checked, not migrated: a future version is refused rather than upgraded.

## Model Experience

#### What an agent reads

Four classes: the cost record, the formula that produces it, the blueprint tag reader and the bill check.

#### What an agent must be told

The bill is frozen on purpose; a change that recomputes it at craft time silently reprices every existing blueprint in a world.

#### What the code already states

The tag layout is in `BlueprintData`'s Javadoc, and the item and recipe glue that uses it is in `item` and `recipe`.
