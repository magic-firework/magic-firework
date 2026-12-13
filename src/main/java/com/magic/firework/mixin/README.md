# com.magic.firework.mixin

English | [中文](README.zh.md)

## Summary

Common mixins that run on both a client and a dedicated server. Each production class here rewrites one narrow behaviour of a Minecraft class, and each is registered by name in `magic-firework.mixins.json`. There is no other extension mechanism for behaviour the mod cannot reach through Fabric API.

## Configuration

Mixins declare no configuration fields. `magic-firework.mixins.json` holds the package, the class list, and `defaultRequire: 1`; that file is configuration enough.

## Semantics

- One mixin class per target class. A second concern on the same target gets its own class and its own config entry.
- `@Inject` with an explicit `@At` is the default. `@Overwrite` is used only when no injection point exists, and the commit message says why.
- A member that merges into the target is annotated `@Unique` and named after the mod; an injector handler is already unique and still carries the mod prefix, so neither can collide with another mod's mixin on the same target.
- Injection failure is a hard crash by design: `defaultRequire: 1` refuses to start rather than silently stop working after a Minecraft update.

## Extension Points

Add the class here and its simple name to `magic-firework.mixins.json` in the same change, or `./gradlew verifyProject` fails to match the config against the directory.

## Limitations

- A mixin in `src/main` runs on the dedicated server, so `runServer` is part of proving one; a compiling client proves nothing about that path.
- No production mixin is registered yet: the directory holds the scaffold's no-op example only, which keeps the config and the injection path exercised.

## Model Experience

The rules an agent needs are already in this README's Semantics section and in the Mixins section of `AGENTS.md`, and the injection is proven by `runServer` rather than by reading, so this package adds no agent context of its own.
