# com.magic.firework.content

English | [中文](README.zh.md)

## Summary

Reading, checking and storing content: JSON in, canonical NBT out, one immutable snapshot per reload, plus the server-side library that keeps an authored show alive after the item that carried it is gone. One schema parser serves a data pack file, an item tag and a library entry, because all three are the same NBT tree.

## Configuration

No configuration fields. The loader reads `data/<namespace>/inks/`, `shows/` and `fireworks/`; a file that cannot be read is dropped with a warning instead of failing the reload.

## Semantics

- NBT is canonical and JSON is only an import format: a float stays a float, and a compound ordered two different ways still fingerprints the same.
- A reload builds a whole new snapshot and swaps one reference, so no reader sees a half-cleared map.
- An unknown key is ignored for forward compatibility; an unknown `type` or a dangling id is a hard error, because skipping a node would draw a different figure.
- Library entries live under the world's `magic_firework/library`, use a safe alphabet, and are counted per author so one player cannot fill the disk.
- `ContentRef` is the one type that answers "where did this come from" for an installed id and for an inline document alike.

## Extension Points

- A new content kind is a loader for its directory, a parser case in `TagCodec`, an id in `DefinitionIds` when code must name it, and the schema file that describes it.
- A change to what the format means is a change to `docs/content-format.md` and the schema first, then to the parser.

## Limitations

- Only data packs are covered by a snapshot; inline documents and the writable library resolve through `platform.ContentService`.
- Nothing validates content JSON at load time any more: `SchemaParityTest` keeps the schema and the parser agreeing on bounds, and a schema-driven Java gate is still owed.

## Model Experience

#### What an agent reads

Twelve classes: the loader, the canonical NBT tree, the JSON bridge, the schema parser, the snapshot, the library and the reference types.

#### What an agent must be told

Identity, exports and diffing must go through `NbtTree`, never through a raw tag: an unordered compound compares unequal for no reason the author can see.

#### What the code already states

The format's meaning is in `docs/content-format.md` and the file shape is in the schemas, so the README states neither.
