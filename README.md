# Magic Firework

English | [中文](README.zh.md)

A Fabric mod for Minecraft 1.20.1 whose fireworks carry spell effects. It is pre-1.0: the scaffold builds, runs, registers one logger, and defines the single id helper every registry call goes through.

## Build

```sh
./gradlew build       # Checkstyle, project verification, tests, coverage gate, jar
./gradlew runClient   # dev client with a throwaway world under run/
```

## Where to read next

- [AGENTS.md](AGENTS.md) — the standing rules for any change here.
- [docs/AGENTS.md](docs/AGENTS.md) — where each kind of fact lives, and what a package README owes.
- [docs/doc-gates.md](docs/doc-gates.md) — the six checks that run inside `./gradlew test`.
- [docs/testing.md](docs/testing.md), [docs/linting.md](docs/linting.md), [docs/failure-handling.md](docs/failure-handling.md) — the coverage gate, the Checkstyle rules, and how a failure is reported.
- [docs/i18n/README.md](docs/i18n/README.md) — the bilingual pair, its consistency record, and how to repair one.

## Package contracts

Every Java package carries its contract beside its classes:

- [com.magic.firework](src/main/java/com/magic/firework/README.md) — the entrypoint, the id helper, registration.
- [com.magic.firework.mixin](src/main/java/com/magic/firework/mixin/README.md) — common mixins.
- [com.magic.firework.client](src/client/java/com/magic/firework/client/README.md) — the client entrypoint.
- [com.magic.firework.client.mixin](src/client/java/com/magic/firework/client/mixin/README.md) — client mixins.

## Languages

Everything except the agent instructions is maintained as an English and a Chinese file with a consistency record beside them; [docs/i18n/README.md](docs/i18n/README.md) states the contract.
