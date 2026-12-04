# com.magic.firework

English | [中文](README.zh.md)

## Summary

The mod entrypoint and the definitions every other package builds on. It owns the mod id, the logger, and the one helper that turns a path into a registry id, so a caller never constructs a `ResourceLocation` itself. Everything server-visible starts here.

## Configuration

No configuration fields exist yet. A future config file would be loaded in `onInitialize` and its fields documented in this section as a table of field, default, and meaning.

## Semantics

- `onInitialize` runs once, when the game reaches mod-load-ready, on both a physical client and a dedicated server. Registering from a tick handler or from a per-world constructor double-registers or throws.
- `id(path)` prefixes the mod namespace and is the only place a `ResourceLocation` is constructed; the Checkstyle exemption on that line says so.
- A registry id is permanent once it ships: renaming one makes an existing world lose or duplicate the object, so a rename is a migration with a data fixer, not a refactor.
- `src/main` compiles without any client class on its classpath, so a `net.minecraft.client.*` import here is a compile error rather than a style issue.

## Extension Points

Register new blocks, items, block entities, sounds and events in `onInitialize`. Content that only a client can use belongs in `com.magic.firework.client`, the client source set, instead.

## Limitations

- No content is registered yet: the creative menu shows nothing from this mod.
- A player-visible string needs a key in `assets/magic-firework/lang/en_us.json` in the same change that uses it.

## Model Experience

#### What an agent reads

The `ModInitializer` contract, `MOD_ID`, `LOGGER`, and the `id()` helper — one class, about thirty lines with comments.

#### What an agent must be told

Registration happens once, at mod init, and this class loads on the client and the dedicated server alike; anything that touches a client class belongs in the client source set, and a registry id may never be renamed without a migration.

#### What the code already states

The logger name, the namespace string, and the `id()` signature are three lines of code; the README does not repeat them, and `AGENTS.md` carries the registration rules that outlive this package.
