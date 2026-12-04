# AGENTS.md

Magic Firework is a Fabric mod for Minecraft 1.20.1. One developer works in this repository, often with an agent. This file holds every rule that governs a change here, apart from the decision records.

Read [Commands](#commands) and [Conventions](#conventions) before every change. Read the remaining section only for the artifact you are touching — [Mixins](#mixins) when you mixin, [Testing and evidence](#testing-and-evidence) when you claim something works, [Prose, comments, and names](#prose-comments-and-names) when you write text a player or a future reader sees.

Every rule here is short on purpose. The reasoning lives in the rule's last sentence, not in a story.

## Project status

Pre-1.0 scaffold: no released version, no players, no world data to preserve. Breaking changes are free, with one exception.

**Registry ids are permanent.** Every id registered through `MagicFirework.id()` lands in player save data. Renaming one makes an existing world lose or duplicate the object, so an id rename is a migration with a data fixer, not a refactor.

## Repository layout

```
src/main/java/com/magic/firework/       Common code; runs on server *and* client
  MagicFirework.java                    ModInitializer; MOD_ID, LOGGER, id()
  mixin/                                Common mixins (see magic-firework.mixins.json)
src/main/resources/                     fabric.mod.json, mixin config, assets, lang
src/main/generated/                     Datagen output; never hand-edited
src/client/java/com/magic/firework/     Client-only code; must not leak into main
  client/MagicFireworkClient.java       ClientModInitializer; rendering, keys, HUD
  client/MagicFireworkDataGenerator.java Datagen entrypoint
  client/mixin/                         Client mixins (see the client mixin config)
src/client/resources/                   Client mixin config
config/checkstyle/                      Checkstyle rules; see docs/linting.md
docs/                                   Contributor-facing how-tos
run/                                    Dev world and logs; never committed
```

`build.gradle` splits the source sets (`splitEnvironmentSourceSets()`), so `src/main` compiles without any client class on its classpath. A `net.minecraft.client.*` import in `src/main` is a compile error, not a style issue.

`.agents/notes/` is outside the build; its [`AGENTS.md`](.agents/notes/AGENTS.md) holds the decision-record rules.

## Commands

```sh
./gradlew build              # compile both source sets, jar into build/libs/ — what CI runs
./gradlew runClient          # dev client with a throwaway world under run/
./gradlew runServer          # dev server; the only proof common code is side-clean
./gradlew runDatagen         # regenerate src/main/generated
./gradlew --stop             # when the daemon holds a stale file lock
```

CI (`.github/workflows/build.yml`) runs `./gradlew build` on JDK 25, ubuntu-24.04. Source level stays 17 (`options.release = 17`), so a language or API feature newer than Java 17 fails there while working on a newer local JDK.

### Host tooling failures

If `./gradlew` fails because the sandbox blocks network access, the Gradle daemon's loopback port, or file watching, retry the same command with the narrowest host escalation and say which capability was blocked. Loom resolves Minecraft, mappings, and Fabric API from Maven on the first run, so a cold cache needs network once. Never report a build as passing without a build log line for it, and never work around a real compile or test failure.

### Run relevant checks locally

- Before pushing: `./gradlew build`.
- Anything touching rendering, particles, HUD, keys, or tooltips: also `./gradlew runClient` and look at it. A compiling client is not a working client.
- Anything touching registration or common code: also `./gradlew runServer` once. Client-only leakage shows up as a crash on world load, not at build time.
- Anything touching datagen: run `./gradlew runDatagen` and review the diff. Generated files are part of the change.

## Conventions

### Versions and identifiers

- Every version lives in `gradle.properties`. Never inline a version string in `build.gradle`.
- Mappings are Mojang official (`loom.officialMojangMappings()`). Fabric wiki pages and most tutorials are written in Yarn names — translate them, never paste them. Yarn `World` is `Level`, `ItemPlacementContext` is `UseOnContext`, `Text` is `Component`, `BlockEntity` names differ per block. Compile before believing a snippet.
- The mod id `magic-firework` must agree in `fabric.mod.json` `id`, the `build.gradle` `mods {}` key and `modId`, and `MagicFirework.MOD_ID`. Separately, the two mixin config filenames must match the `mixins` entries in `fabric.mod.json`. A partial rename loads the mod under one name and registers it under another.
- Build a `ResourceLocation` only through `MagicFirework.id(path)`. Never call the `ResourceLocation` constructor directly.

### Registration

- Register blocks, items, block entities, sounds, and events in `MagicFirework.onInitialize`; register client-only content (renderers, keybinds, screens) in `MagicFireworkClient.onInitializeClient`.
- Register once, at mod init. Registration inside a tick handler, an event callback, or a constructor of something created per-world double-registers or throws.
- A registry id is permanent (see [Project status](#project-status)).

### Mixins

Mixin is the sharpest tool here. Every use must satisfy all of these:

- The class lives in the package its config declares (`com.magic.firework.mixin`, `com.magic.firework.client.mixin`) and its simple name appears in that config's array. A mixin class that is not listed is silently not applied — always add the entry in the same change.
- One mixin class per target class. A second concern gets its own class and its own config entry.
- Prefer `@Inject` with an explicit `@At`. Use `@Overwrite` only when no injection point exists, and say in the commit message why.
- Members you add are `@Unique` and named after the mod, so they cannot collide with another mod's mixin on the same target.
- A mixin in `src/main` runs on the dedicated server. Test that path with `runServer`, not only in the client.
- Injection failure is a hard crash by design (`defaultRequire: 1`). That is correct: a mod that silently stops working after a Minecraft update is worse than one that refuses to start.

### Client and server sides

- `src/main` never imports `net.minecraft.client.*` or any class from `src/client`.
- Guard side-specific work with `level.isClientSide()` only where the code genuinely runs on both sides; otherwise put it in the client entrypoint.
- Do not send a packet or a `Component` built from client-only classes through common code. Build the payload in common code, render it on the client.
- A client crash must not take down the server tick, and a server failure must not desync the client. When one side fails, report once with the mod id and keep the other side running.

### Ticking, concurrency, and world state

Minecraft's server tick is single-threaded. Assume everything you write runs on it unless the API says otherwise.

- Never block the tick: no file IO, no network, no `Thread.sleep`, no unbounded loops over loaded chunks. A frame of work that exceeds a tick shows up as stutter for every player.
- Anything slower than a tick gets scheduled (a tick counter, `ServerLevel`'s block/fluid tick scheduler, or Fabric's server-tick event), and the schedule owns the state across ticks.
- State shared between ticks has exactly one owner and one write path. Do not mirror the same counter in two fields.
- Per-tick and per-entity handlers must not allocate in the hot path. Firework particles and entity spawn loops are the first place this costs frames: reuse the `Vec3`/`RandomSource` you already have instead of constructing one per iteration.
- Never store a `Level`, `Entity`, or `BlockEntity` reference in a static field. Hold the `ResourceLocation` or the position and resolve it when you use it.

### Data generation

- Never hand-edit `src/main/generated`. Change the generator, run `./gradlew runDatagen`, commit the output.
- The first time generated assets are needed, wire the output folder into the main source set (`sourceSets.main.resources.srcDir "src/main/generated"`) in the same change; until then the folder is inert.
- Generated JSON is reviewed like handwritten JSON: a removed entry is a behavior change.

## Testing and evidence

There are no automated tests yet, and `./gradlew build` runs none. That is a known gap, not a permission to claim unverified behavior.

A change is done when you can show evidence:

1. `./gradlew build` output for the commit that ships it.
2. Exact steps that reproduce the behavior in game — which command, which item, which world type — not "tested locally".
3. For anything visible (rendering, particles, HUD, tooltip, screen), a screenshot or a short GIF.
4. For registration, world data, or a mixin, one run against a world created before the change.

Verify the world, not the self-report. `LOGGER.info("registered")` proves a line ran, not that the item exists in the creative menu. Open the menu.

Prefer the real environment over a stand-in: `runClient` and `runServer` are the real thing, and a mock proves nothing that a Minecraft API call would break. When logic is genuinely hard to exercise — a formula, a scheduler, an id resolver — extract it into a plain Java class that takes primitives and returns primitives. That class is testable and is the seam that keeps Minecraft types out of the part worth testing.

When the first JUnit test lands, it goes under `src/test/java`, declares its dependency in the same commit, and names the behavior it pins. Tests describe behavior; when behavior changes on purpose, the test changes with it and the reason goes in the pull request.

## Failure handling

- Fail loud at load when a configuration or a required resource is wrong: throw in `onInitialize` with the mod id and the offending value in the message. A silently skipped feature costs more debugging time than a crash.
- No empty `catch`. If a failure is genuinely ignorable, name the exception type and why it is safe, and keep the `try` body to the one statement that can throw.
- Never catch `Throwable`. Never `printStackTrace()`.
- Use `LOGGER`: `info` for lifecycle events, `warn` for a recovered condition, `error` only for something a player or a server admin must act on. Include the mod id once in the message, not in every line.
- An unknown outcome is reported as unknown. If a save, a datapack load, or a client packet can fail half-way, say so in the log and leave the state visibly untrusted instead of continuing as if it succeeded.

## Prose, comments, and names

- A comment states a fact the code cannot: the unit, the valid range, which side it runs on, which thread, how long a value lives. It never narrates the change that produced it, and never mentions a pull request, an issue number, or "previously".
- Do not restate the code in prose. If a comment can be deleted without losing a fact, delete it.
- Delete the scaffold's sample comments (`// This logger is used to...`, `// This code runs as soon as...`) as the code they describe becomes real.
- Indentation is tabs, matching the Java, Gradle, and JSON files here. End every file with exactly one newline. Write prose one paragraph per physical line.
- English, sentence case, for anything a player sees. Java `camelCase` methods, `PascalCase` types, registry paths and ids in lowercase `snake_case`. No abbreviations except `id`, `pos`, `nbt`, `s2c`/`c2s`.
- Every player-visible string is a translation key in `assets/magic-firework/lang/en_us.json`, added in the same commit as the code that uses it. A missing key shows the raw key in game — that is a bug, not a cosmetic issue.

## Version and migration

- A Minecraft or Loom bump is its own change, never mixed with a feature. Mappings move; the diff touches everything.
- A 1.20.1 → 1.21 move changes `ResourceLocation` construction and much more. Do the migration through `MagicFirework.id()`, so at least the id path has one place to change.
- Registry ids, world data, and saved datapacks are the only things here that get a migration note. Anything else is free to break before 1.0.

## Secrets and local files

- `gradle.properties` is committed: never put a token, a password, or a personal path in it. Machine-local values go in `~/.gradle/gradle.properties` or an environment variable.
- `run/`, `build/`, `.gradle/`, IDE metadata, and crash logs stay out of git. If a `.gitignore` entry is missing for something you generated, add it in the same change.
- Vendor or copy code only under a license compatible with MPL-2.0, and record the source and version when you do.

## Commit and pull request

- Subject: imperative mood, one logical change, no ticket prefix.
- Body: what changed, how you verified it, and what you did not verify. Evidence per [Testing and evidence](#testing-and-evidence).
- One logical change per commit. A formatting-only change does not ride along with a behavior change.
- Do not force-push a branch someone else is reviewing. Rebase your own branch freely before review.

## Editing these instructions

This file is the whole rulebook apart from the decision records, and it is the file most likely to rot. Four rules keep it honest:

- Edit this file. If a `CLAUDE.md` appears, make it a symlink to this file, never a copy.
- Every rule stays self-contained: a reader who has never seen the discussion must be able to apply it.
- Budget: 2,500 words. Measure it with `wc -w AGENTS.md` rather than trusting this line. When an addition would exceed the budget, move a section out first (relocation-first, see [Eviction plan](#eviction-plan)) rather than deleting a rule. Raise the ceiling only with a reason in the pull request.
- When a rule changes because the code changed, both change in the same commit. A rule that describes old behavior is worse than no rule.

## Eviction plan

The decision-record rules live in [`.agents/notes/AGENTS.md`](.agents/notes/AGENTS.md), so the table lists only moves still pending. Each section below names its future home and the condition that triggers the move. When a trigger fires, that rule keeps one to three lines here plus a link, and its reasoning moves whole.

| Section | Future home | Trigger |
|---|---|---|
| Testing and evidence, Failure handling | `docs/testing.md`, `docs/failure-handling.md` | First automated test, or a third contributor |
| Prose, comments, and names | `docs/AGENTS.md` | A second kind of document (README, contributor guide) exists |
| Version and migration | `docs/upgrade-guide/` | First released version players keep a world on |
| Conventions, Mixins | `docs/recipes/` | A recipe is copied a third time |
| This file exceeds 2,500 words | split per the table above | immediately |

Find the moves when the time comes:

```sh
wc -w AGENTS.md            # budget check
sed -n '/^## Eviction plan/,$p' AGENTS.md   # the table of pending moves
```
