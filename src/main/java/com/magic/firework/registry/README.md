# com.magic.firework.registry

English | [中文](README.zh.md)

## Summary

Registration and the definition table: the block, block entity, entity type, items, menu type and particle types this mod owns, plus the loader that turns `fireworks/*.json` into an immutable map of installed profiles.

## Configuration

No configuration fields. Every id is built through `MagicFirework.id()` and registered once at mod init; the content directory is `data/<namespace>/fireworks/`.

## Semantics

- Registration happens once, at mod init; a second registration of the same id throws at load rather than replacing the first.
- The definition table is immutable: a reload builds a new map and swaps it whole, so a flying rocket keeps the profile it launched with.
- A file that cannot be read or parsed is dropped with its id in the log; the rest of the table still installs.

## Extension Points

- A new registered object is a field here plus its class; a new definition field is a change in `DefinitionLoader` and `docs/content-format.md`.

## Limitations

- A registry id is permanent once it ships: player save data refers to it, so a rename needs a data fixer.
- The particle types are declared here but only the client can create their providers; the common side names them and the client registers the factory.

## Model Experience

Two kinds of file: the static registration fields and the pure loader. The ids are the part that outlives every refactor, so an agent reads `AGENTS.md` before touching one.
