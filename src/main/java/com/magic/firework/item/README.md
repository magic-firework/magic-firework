# com.magic.firework.item

English | [中文](README.zh.md)

## Summary

The two items and the tag readers behind them: the launchable firework carries a nested rocket tree, the blueprint carries a written formula, and one helper class is the only place either tag is read or written.

## Configuration

No configuration fields. Both items read and write tags through `FireworkDataHelper` and `BlueprintDataHelper`; no other package touches the raw key names.

## Semantics

- Placing a firework consumes one and launches the rocket the tag describes; the tooltip lists the child tree so a slot index in a `spawn` op is readable.
- The blueprint item is blank until the writing recipe pairs it with a firework, and a written one is never edited again.
- Every displayed string is a translation key; a value or an id is passed as an argument.

## Extension Points

- A new item is a class here plus an entry in `registry.ModRegistries`; a new tag field belongs in the helper, not in two call sites.

## Limitations

- The tooltip truncates a deep child tree, because an item tooltip has no scroll.
- A tag written by a newer version is read defensively but not migrated.

## Model Experience

Two item classes and two tag helpers; the tag layout is the contract, and `rocket.RocketSpec` owns the bounded read of the tree it produces.
