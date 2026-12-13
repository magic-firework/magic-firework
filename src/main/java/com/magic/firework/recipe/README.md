# com.magic.firework.recipe

English | [中文](README.zh.md)

## Summary

The two blueprint recipes and their serializers: writing freezes a bill onto a blank blueprint, and crafting pays that bill back to turn the written sheet into the firework it describes.

## Configuration

No configuration fields. Both recipes read their ingredients from the blueprint's own NBT, so a data pack cannot change a price after the fact.

## Semantics

- Only a blank blueprint matches the writing recipe and only a written one matches the craft, so a written blueprint is never edited.
- The craft checks the whole frozen bill before it consumes anything, so a partial match does nothing.
- Both are data-driven recipes registered once at mod init.

## Extension Points

- A new recipe is a class here plus a serializer entry in `ModRecipes`; the bill arithmetic belongs to `craft.FormulaCost`.

## Limitations

- There is no shaped or shapeless variant beyond the two the blueprint model defines.
- A recipe whose ingredient is no longer registered cannot match, and reports that as no craft rather than an error.

## Model Experience

Three small classes over `craft.BlueprintData`; the bill is read, never recomputed, so an agent changing a price reads `craft.FormulaCost` instead.
