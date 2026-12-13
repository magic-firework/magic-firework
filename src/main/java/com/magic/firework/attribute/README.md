# com.magic.firework.attribute

English | [中文](README.zh.md)

## Summary

The per-rocket key/value bag: dotted keys such as `flight.speed` over plain NBT, read through typed constants that each carry their default and range. Because the bag is NBT, an attribute a newer version writes survives save, load, overlay merge and the wire without any registration.

## Configuration

The attribute table is the configuration: `Attributes` names every key with its type, default and range; a server tunes a value through `config`, never by editing the table.

## Semantics

- The bag is immutable and layering is a flat merge with the upper layer winning, so an item overlay can never half-replace a profile.
- `raw()` is read-only by convention; mutating it breaks the identity that the tooltip, the network packet and the library share.
- An unknown key is kept, not dropped, so a world written by a newer mod version loads without losing data.
- A missing key reads as the constant's default, so every attribute is always present from the reader's point of view.

## Extension Points

- A new attribute is a constant in `Attributes` plus the read where it matters; there is no schema bump and no registration, and old data keeps working because the default belongs to the constant.

## Limitations

- Nothing validates an attribute against a schema beyond its declared range; a hand-written tag with a wrong type reads as the default.
- The bag has no version field, so a renamed key is a silent reset to the default — a key may not be renamed without a migration.

## Model Experience

#### What an agent reads

`Attr`, `Attributes` and `AttributeBag`, about three hundred lines with the table.

#### What an agent must be told

An attribute key is permanent once shipped: an item's tag and a library entry both store it, and a rename reads back as the default instead of failing.

#### What the code already states

The ranges and the defaults are the constant declarations; the bag's merge rule is in `AttributeBag`'s Javadoc.
