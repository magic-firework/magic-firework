# com.magic.firework.screen

English | [中文](README.zh.md)

## Summary

The editor's server-side container: one menu backs both pages of the firework crafting table, holds the edited stack and the player inventory, and applies each change as a spend or a refund of one material.

## Configuration

No configuration fields. The pages and their slots are the fixed geometry the menu implements and the client screen draws.

## Semantics

- The menu is the single writer of the edited stack; the client screen only sends the change it wants.
- A change is validated on the server before the inventory is touched, so a rejected edit leaves both the item and the inventory as they were.
- The menu is bound to the crafting table's block entity, so closing the screen does not move the item.

## Extension Points

- A new editable field is a new menu action plus its branch in the change handler, a slot in the layout, and a translation key.

## Limitations

- The editor is one menu with two pages; a third page would need the layout and the screen to grow together.
- Nothing is persisted outside the block entity.

## Model Experience

One container class that is the authority on an edit; the client half of the same screen is a different package, so an agent changing a rule starts here.
