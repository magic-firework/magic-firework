# com.magic.firework.command

English | [中文](README.zh.md)

## Summary

The `/magicfirework` tree: launch a profile, hand out the items, drive the writable library, export a show and run a headless simulation. Also the two argument parsers the tree depends on.

## Configuration

No configuration fields. The profile argument is a resource-id argument, so the client completes installed ids; the count and tick arguments are plain integers.

## Semantics

- Every subcommand that needs a player or the running runtime fails with a translated message and returns 0 instead of throwing.
- The simulation subcommand runs the same interpreter as the entity, so an operator can compare a trace against what they see in the world.
- Library writes go through `content.ContentLibrary`, which counts entries per author; the command never writes a file itself.

## Extension Points

- A new subcommand is a `Commands.literal` branch here plus one of the static handlers; player-visible text goes into the `command.magic-firework.*` translation keys.

## Limitations

- The tree is registered on both sides but every handler needs the server; the client only gets the completions.
- Nothing here is permission-gated beyond the vanilla command level, so a server must grant the level it wants.

## Model Experience

One class of static handlers behind a Brigadier tree; the message keys are the only strings, so a new message is a lang entry in both locales, never a literal.
