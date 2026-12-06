# com.magic.firework.blockentity

English | [中文](README.zh.md)

## Summary

The firework crafting table's storage: one slot for the firework being edited, and the operations that spend or refund a material when the editor changes a value.

## Configuration

No configuration fields. The behaviour is the editor contract in `screen.FireworkEditorMenu`, which this block entity backs.

## Semantics

- The menu changes the stack through this class, so the item and the menu can never disagree about the current formula.
- Spending a material removes it from the player's inventory and refunding puts it back, in one call, so a refused change leaves no partial edit.

## Extension Points

- A new editable attribute is a branch in the editor menu's change handler; this class stays the storage and the material ledger.

## Limitations

- One slot only: two fireworks in one table is not expressible.
- No persistence beyond the block's own save, so a hopper or a broken block is the only way content leaves.

## Model Experience

A block entity with one slot; the rules it enforces are the editor's, so an agent reads `screen.FireworkEditorMenu` rather than this file's overrides.
