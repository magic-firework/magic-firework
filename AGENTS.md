# AGENTS.md

Magic Firework is a Minecraft 1.20.1 firework mod built on Fabric, with a JSON program language for shows. Before changing a surface, read the page that owns it:

| If you change | Read first |
|---|---|
| a page under `docs/`, or a comment or a file header | [docs/AGENTS.md](docs/AGENTS.md) |
| code under `src/` | [docs/architecture.md](docs/architecture.md) |
| a parse, network, persistence, or limit boundary | [docs/defensive-patterns/general.md](docs/defensive-patterns/general.md) |

## Evidence

A claim that work is done is accepted only when it attaches the commands and their output. A restatement, a summary, or a plan of what would pass is not evidence; a reviewer treats it as a missing submission rather than a weaker one.

## Commands

| Command | What it proves |
|---|---|
| `npm run gates` | documentation links, paragraph wrapping, code blocks, titles, word budgets, the command table, the empty-catch rule, and the content-format tokens |
| `npm run gates:content` | shipped and fixture content against the schemas |
| `npm run i18n:check` | every documentation pair is complete, consistent, and recorded |
| `npm test` | the gates' own counter-example tests |
| `npm run typecheck` | the TypeScript gates compile |
| `npm run hooks:install` | the committed hook is active in this clone: `git config core.hooksPath` names `.githooks` |
| `./gradlew test` | the Java suite still passes |

## Repository layout

| Path | Contents |
|---|---|
| `src/main/java/com/magic/firework/` | server-side packages: model, content, program, platform, entity, network, craft, command, config |
| `src/client/java/` | client-only entry points |
| `src/main/resources/` | JSON Schemas under `schemas/`, shipped inks, shows, and firework profiles under `data/` |
| `src/test/java/` | unit tests, including the schema parity test; GameTest cases live under `src/main/java/com/magic/firework/gametest/` |
| `docs/` | documentation pages, paired unless excluded |
| `scripts/`, `.github/workflows/` | gates, their fixtures, the pairing tool, and CI |
| `.agents/skills/` | process files loaded on demand |

## Conventions

- Content has two declarations, never more: shape in `src/main/resources/schemas/`, meaning in `docs/content-format.md`, and `SchemaParityTest` pins them together.
- The mod compiles to Java 17 bytecode and is built by a JDK 25 Gradle run; Spotless and ErrorProne run under `./gradlew build`.
- Every page under `docs/` lands as a paired trio; `docs/i18n/README.md` owns that contract and the exclusions.
- Checks live only in `scripts/`, and a rule change changes its gate in the same commit; `docs/AGENTS.md` owns what a green gate does and does not prove.
- Content fixtures under `scripts/fixtures/` are shared by the Java parity test and `scripts/validate_content.py`, so a fixture moves in both consumers at once.

## Editing these instructions

This file carries standing orders only: rules every session needs in context, one to three lines each. The standard, the ownership table, and the writing rules live in `docs/AGENTS.md`; when a rule moves to its home, the line here becomes a link, and when a home states a rule better than the line here, the line is deleted.
