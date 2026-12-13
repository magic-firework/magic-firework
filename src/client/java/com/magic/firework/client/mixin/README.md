# com.magic.firework.client.mixin

English | [中文](README.zh.md)

## Summary

Client-only mixins: the same discipline as the common mixin package, applied to classes that exist only on a physical client. Each production class here is registered by name in `magic-firework.client.mixins.json`, and nothing in `src/main` may name it.

## Configuration

Mixins declare no configuration fields. `magic-firework.client.mixins.json` holds the package, the class list, and `defaultRequire: 1`, and the common config never lists a client class.

## Semantics

- One mixin class per target class, one config entry each; a second concern gets its own class.
- `@Inject` with an explicit `@At` first; `@Overwrite` only when no injection point exists, with the reason in the commit message.
- A member that merges into the target is annotated `@Unique` and named after the mod; an injector handler is already unique and still carries the mod prefix, and the injection points at a client-only method that a dedicated server never loads.
- Injection failure is a hard crash by design, so a Minecraft update surfaces here instead of silently dropping the feature.

## Extension Points

Add the class here and its simple name to `magic-firework.client.mixins.json` in the same change, or `./gradlew verifyProject` fails to match the config against the directory.

## Limitations

- Only `runClient` proves an injection in this package; a green build proves it compiles and nothing more.
- No production client mixin is registered yet: the directory holds the scaffold's no-op example only, which keeps the client config and the injection path exercised.

## Model Experience

Client mixins follow the same contract as the common mixin package — one class per target, `@Unique` members, an explicit `@At` — so there is no agent context beyond that contract and the `runClient` proof it demands.
