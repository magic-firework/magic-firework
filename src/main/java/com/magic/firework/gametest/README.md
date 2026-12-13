# com.magic.firework.gametest

English | [中文](README.zh.md)

## Summary

The GameTest that proves the runtime against a real server world: a light block is actually placed and removed, and a dimension unload drops both the live block and the queued effects.

## Configuration

No configuration fields. `./gradlew runGameTest` starts a dedicated server, loads the structure the test uses and runs it once.

## Semantics

- The test asserts on world state, not on a mock: it is the only check that the runtime's level references are released when a dimension goes away.
- It runs on the dedicated server, so a client-only assumption in the common code fails here.

## Extension Points

- A new smoke check is a new `@GameTest` method in this class; `./gradlew build` runs it inside `check`, so it has to stay fast enough to be worth every build.

## Limitations

- It boots a dedicated server and needs the game files, so it costs build time and a cold cache needs a download; `./gradlew runGameTest` runs it alone.
- A GameTest cannot observe a client, so nothing here proves a renderer or a HUD.

## Model Experience

One test class; `./gradlew build` runs it inside `check`, `./gradlew runGameTest` runs it alone, and the client blind spot is the whole limit.
