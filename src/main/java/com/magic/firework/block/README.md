# com.magic.firework.block

English | [中文](README.zh.md)

## Summary

The one block this mod registers: the firework crafting table, which opens the editor for the block entity behind it and drops its contents when broken.

## Configuration

No configuration fields. The block's properties — hardness, material, the block entity it creates — are declared once beside the registration id.

## Semantics

- Right-clicking opens the editor on the server side, so the menu the client sees and the container the server changes are the same instance.
- Breaking the block drops the firework it holds after the block entity has released it, so no item is duplicated or lost.

## Extension Points

- A second block is its own class here, its id registered in `registry.ModRegistries`, and its block entity in `blockentity`.

## Limitations

- The block has no state of its own; everything editable lives in the block entity.
- The block entity is not ticked, so nothing here costs a per-tick update.

## Model Experience

A single Minecraft-facing block whose behaviour is three overrides; the contract an agent needs is the registration rule in `AGENTS.md` and the editor it opens in `screen`.
