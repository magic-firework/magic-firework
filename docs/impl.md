# Magic Firework: Impl (implementation)

English | [中文](impl.zh.md)

> **Three-layer contract**: [`intent.md`](intent.md) · [`spec.md`](spec.md) · [`impl.md`](impl.md) (this page).
> This page records how the current implementation is layered, who owns state, where it can be tested, and what the
> gates stop; intent lives in `intent.md`, and the behavior contract in `spec.md`.
>
> **Baseline**: `HEAD = e9de047`, Minecraft 1.20.1 + Fabric Loader 0.20.1 + Fabric API 0.92.12; the build JVM is JDK 25
> and the artifact bytecode is Java 17. Size: main 91 Java files / 9,094 lines, client 9 / 1,139, test 46 / 4,735.
>
> **Gate status**: `build/test-results` holds 260 `@Test` cases and 3 GameTests (the most recent 3/3 record is in
> [`engineering-review.md`](engineering-review.md), not rerun this round); JaCoCo instruction coverage is 53.1% (gate
> 45%); schema and semantic page 32/32 (`python3 tools/validate_content.py`, `python3 tools/check_docs.py`); 7 bilingual
> pairs are ok (`npm run i18n:list`).

## 3. Implementation (Impl)

### 3.1 Layering and dependency direction

```text
command / screen / block / blockentity / item        ← 游戏对象适配
        │
entity ──► platform ──► network / effect / registry
   │           │
   └──► program ──► attribute ──► (NBT types)
              │
              └──► core  （0 个 net.minecraft import）

client （独立 source set，只读协议，不跑程序）
```

Rules:

- `core` imports no Minecraft (measured: 0): `Id`, `Vec3`, `Transform`, `Show`, and `Evaluate` run under plain JVM
  tests.
- `program` uses only NBT, `ResourceLocation`, and `Vec3`, and touches neither `Level` nor `Entity`, so
  `FireworkSimulator` and unit tests drive it directly.
- `entity` is a thin adapter: the program, call stack, and deferred child queue live in `RocketBrain`; world effects
  live in `ShowService`, `ScheduledEffects`, and `LightSources`.
- `client` knows nothing about `program` and handles only `Profile` and `CloudPacket`.
- Conversion happens only at boundaries: `Id` versus `ResourceLocation`, `core.Vec3` versus
  `net.minecraft.world.phys.Vec3`.

### 3.2 Package responsibilities

- `core`: pure geometry, evaluation, budgets, and seeds; key types `Show`, `Stamp`, `Evaluate`, `FrameStream`,
  `ContentLimits`, `Rng`.
- `program`: program representation and single-tick interpretation; key types `Op`, `Interpreter`, `Effect`,
  `ProgramState`, `ProgramParser`.
- `attribute`: the flat NBT attribute bag and its known keys; key types `AttributeBag`, `Attributes`, `Attr`.
- `content`: data-pack reading, the NBT codec, and the writable library; key types `JsonResourceLoader`, `TagCodec`,
  `ContentLibrary`.
- `registry`: the profile registry and game-object registration; key types `DefinitionLoader`, `Definitions`,
  `ModRegistries`.
- `platform`: the single-server runtime, content resolution, and service orchestration; key types `FireworkRuntime`,
  `RuntimeRegistry`, `ContentService`, `ShowService`, `TickLedger`, `CloudProtocol`.
- `entity`/`rocket`/`physics`: the rocket entity, its program brain, and flight stepping; key types
  `MagicFireworkEntity`, `RocketBrain`, `RocketSpec`, `FlightStep`.
- `effect`: sounds, temporary light, the durable ledger, and trails; key types `LightSources`, `LightLedger`,
  `ScheduledEffects`, `TrailEmitter`.
- `craft`/`recipe`/`item`/`screen`/`blockentity`: the creation loop and its UI seam; key types `FormulaCost`,
  `BlueprintCrafting`, `FireworkEditorMenu`.
- `sim`/`command`/`gametest`: headless acceptance and runtime smoke; key types `FireworkSimulator`, `FireworkCommand`,
  `MagicFireworkGameTest`.
- `client`: replay, particles, and editor drawing; key types `CloudPlayer`, `CloudCursor`, `FireworkSparkParticle`,
  `EditorLayout`.

### 3.3 Key flows

Launch: `MagicFireworkItem.useOn` first takes `RuntimeRegistry.of(server)`, then builds a spec through
`FireworkDataHelper.spec(stack)` and hands it to `MagicFireworkEntity.launch`. `resolveLaunch` is a pure seam (profile
plus depth plus bag), after which come `ledger.trySpawn()`, `RocketBrain.launch()`, and `addFreshEntity`.

Each tick: `MagicFireworkEntity.tick` calls `brain.tick`, and `Interpreter.tick` produces a list of `Effect`s; the entity
sets velocity, bursts, spawns child rockets, and plays sounds and light from it, drains the due deferred child queue,
then settles program end and afterglow before removing itself.

Burst: `ShowService.burst` calls `ContentService.show(ref)` (data pack plus library cache) and then `ledger.claimPoints`;
the plan comes from `ShowPlanCache.get` or `Evaluate`, per-burst `Transform`, color overrides, and distance cropping
apply, `encodeCloud` encodes the payload once, and the result is broadcast while `ScheduledEffects.schedule` takes the
non-visual events.

Client replay: `readCloud` checks version and limits, `CloudPlayer.accept` enqueues (cap 64), and each tick emits
`FireworkSparkParticle` or dust within the shared point budget by time cursor; `CloudCursor` is unit-testable.

Reload: `DefinitionReloadListener`/`ContentReloadListener` trigger `RuntimeRegistry.reload*`, the pure loaders build a
new snapshot, and `runtime.setDefinitions/setContent` swap the reference atomically and call `plans.clear()`; before a
runtime exists the result waits in `pending*` for `start` to adopt it.

Creation: the crafting table's `adjustFlight/adjustDirection` validate and charge materials on the server, writing a
blueprint freezes the bill through `FormulaCost`, redemption goes through `BlueprintCrafting.matchesBill/pay`, and
`/magicfirework save|load|export` moves items in and out of the world library.

### 3.4 Testability seams

- `DefinitionLoader.load(Map<ResourceLocation,Tag>)`: production reloads through the resource manager, tests pass a map
  and assert drops and log lines.
- `ContentLibrary(root, maxPerAuthor, Clock, TagWriter)`: an injected fixed clock and failing writer replace disk and
  system time.
- `FireworkRuntime` injection: one per server, and a test builds its own instance without reading globals.
- `Interpreter` + `Effect`: pure state and effect assertions replace entity application.
- `FlightStep`: shared by the entity and the simulator, so the velocity sequence is asserted directly.
- `FireworkSimulator`: `/magicfirework sim` and a world-free full-program run share one path.
- `LightSurface` / `LightLedger.recover`: a fake surface plus a deserialized ledger replace `ServerLevelSurface`.
- `MagicFireworkEntity.resolveLaunch`: checks only profile, depth, and defaults, and never starts a real launch.
- `FireworkCommand.register(dispatcher)`: a pure Brigadier parse test replaces the Fabric callback.
- `EditorLayout`/`EditorSteps`/`EditorText`: pure geometry and state tests replace the GUI.
- GameTest: a dedicated server checks real blocks, dimensions, and the ledger lifecycle.

Principle: clock, randomness, filesystem, network, and world are all externalized; a test can advance time, replay
randomness, and simulate a failed write.

### 3.5 State, concurrency, lifecycle

- Server logic assumes a single-threaded tick; cross-thread visibility rides on `volatile` snapshot references, not
  locks.
- The `ContentService` inline cache is an LRU (≤256), and the library cache invalidates on `ContentLibrary.version()`.
- `RuntimeRegistry.RUNNING` uses a `ConcurrentHashMap`, while `current` and `pending*` use `volatile`.
- The client's `CloudPlayer.PLAYING`/`BUDGET` are client static state, cleared when the level is empty, and never part
  of server logic.
- Exit, dimension switches, and crash recovery are in `spec.md` C7; no cleanup path relies on the JVM exiting.

### 3.6 Complexity and budgets

- Parsing one profile: O(ops), bounded by file size and op count.
- One tick of interpretation: O(executed ops), bounded by `maxOpsPerTick=256`.
- Baking one show: O(points · steps), bounded by `Meter`/`Budget` and `MAX_STEPS_PER_SHOW`.
- One packet: O(points) encoded once plus O(recipients) broadcast, bounded by `maxPointsPerShow`.
- Client replay: O(points due this tick), bounded by `maxClientPointsPerTick=4096`.
- Item subtree read and write: O(nodes), bounded by `maxNestingNodes=128`.
- Library read and write: O(entries), bounded by 32 per author and 64 KiB per file.

Growth: as content grows, parsing and baking grow linearly but are truncated by budgets; as players grow, broadcast
recipients grow linearly while encoding stays constant; as the tick grows, only due points grow.

### 3.7 Gates (write a check, not a reminder)

- Compilation adds `-Werror` and Error Prone (`build.gradle`): stops warning-level bugs, unused code, and misuse.
- Spotless (ratchet from `9493d51`, `build.gradle`): stops format drift in new changes without reflowing historical
  files.
- JaCoCo coverage `>= 45%` instruction (`build.gradle`): stops coverage regression; the current value is in the
  baseline block.
- Dependency locking (`dependencyLocking` plus `gradle.lockfile`): stops dependency drift.
- Unit tests and GameTests (`test` plus Loom `configureTests`): pure logic plus a real-world smoke run.
- Schemas, bad fixtures, and document tokens (CI plus `tools/`): stop structural-contract drift, regressions of the
  known-bad samples, and deletion of the semantic page.
- Version injection (`processResources` plus CI `-Pmod_version`): stops a local dev version from being confused with a
  release.
- Bilingual documentation pairing (`tools/i18n/` plus `npm run i18n:check`): stops a missing counterpart, a record that
  no longer matches its contents, a diverging structural signature, a wrong link locale or language switcher, and
  generated-region drift. Passing means these exact contents were confirmed, not that the pair was reviewed.

### 3.8 Extension guide (where to change, where not)

- New attribute: add a constant in `Attributes`, read it at the use site, and add the schema key; never write an
  attribute from an op, and never add a registry for attributes.
- New op: add a record in `Op`, extend the `ProgramParser` key set and branch, the schema enum, the `Interpreter`
  branch (producing an `Effect`), and the `content-format.md` row; never let an op touch `Level` or the bag directly.
- New effect: add a record to `Effect` and one case in the host (entity or simulator); never change the program format to
  carry a world object.
- New content kind: add a schema for the new directory, a `JsonResourceLoader` call, and a `ContentSnapshot` field;
  never copy file-reading logic into a loader.
- New client behavior: let `CloudPlayer`, a particle, or a renderer read an existing `FrameStream` field; never let the
  client parse `program`.
- New persisted state: a `SavedData` or an explicit `RocketBrain` field, a versioned tag, and a migration or drop
  policy; never keep a static map alive across servers.

Frozen (a change needs a migration or a review): the `FriendlyByteBuf` protocol version and field order, the
`MagicFirework`/`MagicFireworkBlueprint` tag shape, the `pc/wait` semantics of `Frame`, the `SavedData` name and key
shape, and the `DefinitionLoader` decision to replace the whole table and drop bad files.

Open (welcome): form types, paths, show content, attribute keys, colors and palettes, editor layouts, and budget
defaults.

### 3.9 Known gaps and unverified items

- The real crash path is not automated: GameTest only round-trips serialize, deserialize, and recover, so a restart after
  a real `kill -9` remains a manual pre-release step.
- Client interaction coverage is thin: particle replay, GUI hold-repeat, and the cursor leaving its area rely on pure
  seam tests and manual play.
- Performance is not benchmarked: budgets count paths, not milliseconds, and defaults such as `maxPointsPerTick` have no
  load calibration.
- Cross-version compatibility is not promised: behavior outside 1.20.1 is not guaranteed, and a mismatched protocol
  version always drops the packet.
- Schema and Java equality is not formalized, see `spec.md` §2.11.
- Configuration caching once produced a write race in test results: the review record has an `EOFException`, and
  `--no-configuration-cache --max-workers=1` is stable; CI still caches, a known observation.
- Documentation debt: two `ProgramParser` Javadoc blocks disagree with C1, and the statistics in
  `engineering-review.md` are a historical snapshot.
- The pairing gate does not judge meaning: a pair whose sides disagree still passes once the record and the structure
  line up; only review can stop that.
- The recovery and briefing tools are not implemented: `translation-brief`, `--apply`, `--cached`, and the prompt
  pipeline are absent from this repository; a pair out of sync is patched directly in the sections the gate names.
- The imported pages changed commands and paths only: the contract and rules pages in `docs/i18n/` use this
  repository's real commands, paths, and scope, and keep the imported narrative otherwise.
- The afterglow counter is not persisted: `RocketBrain.doneTicks` and `collided` never enter the save, so a chunk reload
  can count afterglow again (bound `AFTERGLOW=200` ticks); the collision flag is recomputed every tick, so the impact is
  small.

---

## 4. Verification commands (copy and run)

```bash
# 结构与语义内容
python3 tools/validate_content.py
python3 tools/check_docs.py

# 双语文档配对（首次先 npm ci）
npm ci
npm run i18n:check

# 快速逻辑反馈（不含 GameTest）
./gradlew test

# 全量门禁（编译 + 单测 + GameTest + Spotless + ErrorProne + JaCoCo）
./gradlew check

# 完整构建（含版本注入与产物）
./gradlew build -Pmod_version=0.0.0-dev

# 运行期冒烟
./gradlew runServer   # 进入后执行 /magicfirework sim magic-firework:ring12 200
```

Before changing behavior, change `spec.md` §2 and its acceptance; if that is impossible, the change is not yet
understood well enough to deliver.
