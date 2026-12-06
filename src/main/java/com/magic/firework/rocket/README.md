# com.magic.firework.rocket

English | [中文](README.zh.md)

## Summary

One rocket as data: the profile it runs, its per-instance overlay and the child rockets its spawn ops may name by slot. Item tags are forgeable, so saving and loading are both bounded by one nesting cap and the loader stops at the cap instead of trusting the tag.

## Configuration

No configuration fields. The tag the item carries is the whole input, and `FireworkLimits.MAX_NESTING_NODES` bounds how deep it may go.

## Semantics

- A slot names a position in the item's own child list, so the item decides what appears and the data pack decides when.
- Loading is bounded, not validating: a tree over the cap is truncated to the cap rather than refused, so a forged stack cannot make the loader walk deeper.
- The same spec is stored in an item, kept for an entity's life and recorded in a blueprint, so one type has to satisfy all three readers.

## Extension Points

- A new per-instance field belongs in the overlay, which is an `AttributeBag`; a change to the tree shape belongs here and in `docs/content-format.md`.

## Limitations

- A spec cannot name a profile that is not installed; the launch resolves the id and refuses, it does not substitute a default.
- The tag format has no version field, so a shape change needs the reader to accept both forms.

## Model Experience

#### What an agent reads

One class: the record, its save, its bounded load, and the slot accessor.

#### What an agent must be told

The cap is the security boundary — item NBT comes from anyone — so a load path that recurses without counting is a bug, not a shortcut.

#### What the code already states

The tag shape is in the class's Javadoc; the item helpers that write it are in `item`.
