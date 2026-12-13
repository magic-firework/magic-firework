# com.magic.firework

English | [中文](README.zh.md)

## Summary

The mod entrypoint and the definitions every other package builds on. It owns the mod id, the logger, and the one helper that turns a path into a registry id, and `onInitialize` wires the config, the registries, the reload listeners and the one runtime per server. Everything server-visible starts here.

## Configuration

No fields of its own. `onInitialize` reads `config/magic-firework.json` through `config.FireworkConfig` and applies it to `config.FireworkLimits` once; the fields and their defaults belong to the config package.

## Semantics

- `onInitialize` runs once, when the game reaches mod-load-ready, on both a physical client and a dedicated server. It only wires: registration, two reload listeners, the server start, tick, stop and world-unload events, the creative tab and the command tree.
- A server owns one `FireworkRuntime`; the entrypoint starts and stops it but never keeps its state, so a stopped world releases everything the runtime held.
- `id(path)` prefixes the mod namespace and is the only place a `ResourceLocation` is constructed; the Checkstyle exemption on that line says so.
- A registry id is permanent once it ships: renaming one makes an existing world lose or duplicate the object, so a rename is a migration with a data fixer, not a refactor.
- `src/main` compiles without any client class on its classpath, so a `net.minecraft.client.*` import here is a compile error rather than a style issue.

## Extension Points

- A new registered object is a field in `registry.ModRegistries` and a call from `onInitialize`; a new reload listener or server event is one more registration here.
- Client-only content (renderers, screens, particle factories, keys) belongs in the client source set's `com.magic.firework.client` entrypoint instead.

## Limitations

- The entrypoint cannot run in a JUnit JVM: the events and the creative-tab registry exist only in a launched game, so `runServer` is its evidence.
- A player-visible string needs a key in `assets/magic-firework/lang/en_us.json` in the same change that uses it.

## Model Experience

#### What an agent reads

One class: the config apply, the registry calls, the two reload listeners, the runtime lifecycle, the creative tab, the command and `id()`.

#### What an agent must be told

`onInitialize` wires and owns no state; the runtime does. It runs on the client and the dedicated server alike, so anything that touches a client class belongs in the client source set, and a registry id may never be renamed without a migration.

#### What the code already states

The wiring order, the library path and the `id()` signature are in the class; the README does not repeat them, and `AGENTS.md` carries the registration rules that outlive this package.
