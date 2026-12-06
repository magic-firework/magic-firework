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

- A new smoke check is a new `@GameTest` method in this class; it is not part of `./gradlew build`, so it must be worth the run time.

## Limitations

- It needs a Minecraft download, so CI does not run it; the build stays green without it and this test is evidence, not a gate.
- A GameTest cannot observe a client, so nothing here proves a renderer or a HUD.

## Model Experience

One test class; the run command is documented in `AGENTS.md`, and the reason it stays out of CI is that it downloads the game.
