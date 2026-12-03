# README.md

English | [中文](README.zh.md)

a firework mod for minecraft

## Requirements

- **JDK 25+** for Gradle itself (Fabric Loom 1.19 requires it). The wrapper picks it up automatically via [`gradle/gradle-daemon-jvm.properties`](gradle/gradle-daemon-jvm.properties), so `JAVA_HOME` may point elsewhere — just make sure a JDK 25 is installed.
- The mod is compiled for **Java 17** (Minecraft 1.20.1), and `fabric.mod.json` declares `java >= 17`.

## Build

```bash
./gradlew build
```

## Pre-commit hook

`npm run hooks:install` points Git at `.githooks` for this clone. Every commit then runs `npm run gates` and `npm run i18n:check` over the whole repository — a few seconds — and stops on the first failure, so `git commit --no-verify` skips it for one commit. CI runs both commands and the build regardless.

## Documentation

The content contract is [`docs/content-format.md`](docs/content-format.md); [`docs/AGENTS.md`](docs/AGENTS.md) states which file owns which kind of fact and how a page must be written; read [`docs/architecture.md`](docs/architecture.md) before changing code under `src/`. Every page under `docs/` is maintained as an English and Simplified Chinese pair, and `npm run i18n:check` verifies that each pair is complete and consistent.

## License

This project is licensed under the **Mozilla Public License 2.0 (MPL-2.0)**. See [LICENSE](LICENSE) for the full text.

In short: you may use, modify and redistribute this mod — including in closed-source modpacks — but if you distribute modified versions of the MPL-covered source files, those modified files must be made available in source form under the MPL-2.0.
