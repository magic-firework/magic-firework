# architecture.md

English | [中文](architecture.zh.md)

This page owns the module layering, the direction dependencies run, the seams, and what one server runtime owns. Format semantics belong to [content-format.md](content-format.md); type and interface meaning belongs to the owning module README; the reason behind a choice belongs to `docs/decisions/`.

## Layers

| Layer | Packages | Responsibility |
|---|---|---|
| Model | `core`, `attribute` | geometry, budgets, seeded randomness, the show model and its evaluation, attribute bags; imports neither Minecraft nor another mod package |
| Content | `content` | JSON and NBT codecs, resource loading, the immutable `ContentSnapshot` and `ContentLibrary` |
| Execution | `program`, `physics`, `effect`, `sim` | the op language and interpreter, the flight step, lights, trails, sounds, headless simulation |
| Composition | `rocket`, `craft`, `item`, `recipe`, `registry` | the item tag tree, the blueprint and its cost, recipes, definition tables, registration glue |
| Server runtime | `platform`, `entity`, `network`, `command`, `config` | one runtime per server, the tick budget, the show service and plan cache, the rocket entity and its persistence, channels, commands, limits |
| Client | `client`, `screen`, `src/client/java` | the editor menu and steps, the replay cursor, cloud playback, renderers |

## Dependency direction

`core` and `attribute` are the bottom: they import no other mod package and no Minecraft class, so a plain JVM test can drive them.

`content`, `program`, `physics`, `effect`, `rocket`, and `craft` sit above the model and never import `platform`, `entity`, or `network`.

`platform` composes content, definitions, effects, and the wire protocol, and it is the only layer that holds a `MinecraftServer`.

`entity`, `item`, `recipe`, `network`, `registry`, and `screen` are the Minecraft-facing glue: they may ask `platform` for the running runtime, but budgets, caches, and persistence stay in the layer that owns them.

`src/client/java` is loaded only by the client; server code in `src/main/java` never imports it, and client code never executes a program.

## Seams

| Seam | What it isolates | Pinned by |
|---|---|---|
| `RuntimeRegistry` | the one global reference to the running server's runtime | the GameTest server start and stop |
| `InterpreterContext` and `ProgramLookup` | op execution without a world or a server | `InterpreterTest`, `FireworkSimulatorTest` |
| `ContentService` and its reload listener | a reload landing before the runtime exists | `ContentServiceTest`, `DataPackTest` |
| `CloudProtocol` | the wire format, including read-side count limits | `CloudProtocolReadLimitTest`, `CloudProtocolTest` |
| `CloudCursor` | client playback timing without a renderer | `CloudCursorTest` |

## Runtime lifecycle

A server creates one `FireworkRuntime`, which owns content, definitions, the tick ledger, scheduled effects, light sources, and the plan cache; `RuntimeRegistry` only locates it.

A reload may arrive before the server starts, so its result waits in a pending snapshot and the first runtime adopts it; after that, a reload swaps the immutable snapshot and clears the plan cache.

Each tick resets the ledger, advances scheduled effects, then ages light sources, in that order.

A dimension unload drops that dimension's queued effects and light records; a server stop closes the runtime, which releases the level references held by lights and pending sounds.

The light ledger persists per dimension, and startup removes only blocks that are still light blocks, so a crash cannot leave permanent light behind.

## Extension points

| Change | Read first |
|---|---|
| A new op | `program/Op`, `program/ProgramParser`, `program/Interpreter`, `content-format.md`, `ProgramParserTest`, `InterpreterTest` |
| A new content kind | `content/ContentLoader`, `content/ContentSnapshot`, `registry/Definitions`, `SchemaParityTest`, `scripts/validate_content.py`, `content-format.md` |
| A new packet | `network/FireworkNetworking`, `platform/CloudProtocol`, the protocol version byte, `CloudProtocolReadLimitTest`, `src/client/java` replay code |
