# Magic Firework: Spec (behavior contract)

English | [中文](spec.zh.md)

> **Three-layer contract**: [`intent.md`](intent.md) · [`spec.md`](spec.md) (this page) · [`impl.md`](impl.md).
> Intent lives in `intent.md`; implementation and gates live in `impl.md`; this page states only observable behavior and
> executable acceptance.
>
> **Contract precedence**: structure follows `schemas/`, meaning follows [`content-format.md`](content-format.md), and
> behavior follows this page plus the tests; defects and historical review rulings live in
> [`engineering-review.md`](engineering-review.md).
>
> **Baseline**: HEAD, versions, size, test count, and coverage live in the baseline block of
> [`impl.md`](impl.md); section numbers keep the 2.x scheme so the three pages can cross-reference each other.

## 2. Behavior contract (Spec)

### 2.0 Vocabulary and layered limits

Code anchors for the terms: `Ink` (normalized point set), `Show` (palette plus a `Stamp` list), `Stamp` (one form
instance), `Plan` (point stream plus non-visual events), `RocketSpec` (profile plus overlay plus subtree), `AttributeBag`.

Limits come in three layers, and no layer may raise another:

| Layer | Examples | Who may change it | Consequence of violating |
|---|---|---|---|
| Structural `core/ContentLimits` | `MAX_STAMPS=4096`, `MAX_FORM_DEPTH=8`, `MAX_INLINE_BYTES=64KiB` | Only code and schemas | Rejected at load |
| Server policy `config/FireworkLimits` | `maxChildren=32`, `maxDepth=3`, `maxPointsPerTick=8192` | Code defaults plus operator configuration | Truncated at runtime |
| Operational `config/FireworkConfig` | `maxSpeed`, `allowLightBlocks`, `maxPointsPerShow` | `config/magic-firework.json`, read once at startup | Clamped to the hard bounds |

No attribute or data packet can raise a server policy past a hard limit; `FireworkConfig.apply()` writes its static
fields once at startup and is read-only afterwards.

### 2.1 C1 · Content and identity contract

Precondition: `data/<namespace>/{inks,shows,fireworks}/<name>.json`, listable through `ResourceManager`.

Normal postcondition: the id is `<namespace>:<name>`, and each `ink`, `show`, and `profile` enters an immutable table;
unknown keys are ignored but preserved in attribute bags, and ignored directly in `show` and `ink` documents. An unknown
`type`, a dangling reference, an illegal op, or an out-of-range parameter drops that whole file with a `WARN` carrying
its `ResourceLocation`.

Out-of-range attribute values are clamped by `Attr`; a reload replaces the whole table and invalidates dependent caches
once it swaps in.

Abnormal postcondition: a bad file affects neither its siblings in the same batch nor a retained older version, so a
bad pack cannot keep serving stale content indefinitely.

Invariants: `ContentLimits` agrees with the schema bounds (`SchemaParityTest` pins `spawn.children` at `maxItems=128`
with slots `0..127`), and `tools/fixtures` shares the bad samples. `content-format.md` covers every op and the key
rules; `check_docs.py` only guards against deleted tokens and is not a semantic proof.

Acceptance: `DefinitionLoaderTest.aBrokenProfileIsDroppedAndLoggedWithItsId`,
`SchemaParityTest.theSchemaChildrenBoundsMatchTheParserLimits` /
`theSharedBadFixturesAreRejectedByTheParser`, `python3 tools/validate_content.py` 32/32,
`python3 tools/check_docs.py` ok.

### 2.2 C2 · Program semantics contract

A program is a flat, ordered list of ops; it starts on the tick the rocket is created, and the end of the list ends the
outermost program.

| op | Key constraints |
|---|---|
| `launch` | Sets the velocity; direction comes only from attributes; `flight.speed` overrides the op's `speed` |
| `wait` | The only way to spend time; without `ticks` it reads `flight.ticks`, with it the range is 1..400 |
| `burst` | Bakes and plays the current `show` immediately; every parameter comes from attributes |
| `spawn` | Exactly one of `profile` and `children`; `count` expands at parse time, out-of-range slots are rejected, and a slot the item does not fill spawns nothing |
| `call` | Runs another profile in place (pushes a frame); self-calls are forbidden, depth ≤ 8 |
| `sound` | Plays one sound; attributes may override id, volume, and pitch |
| `light` | Temporary light source, documented bounds `0..400` ticks, air only; the parser clamps only the lower bound, see §2.11 |
| `end` | Ends the current program early (pops a frame); popping the outermost frame ends the rocket |

Time contract: `waitUntil` stores an absolute age rather than a countdown, so a save and read back lands on the same
tick; the `wait` length is read when the wait starts (`Op.Wait.Flight` reads the `flight.ticks` of that moment); a
collision fires `satisfyWaits()`, which expires the current wait immediately, and later ops continue on the next tick.

Nesting and budget: at most `maxOpsPerTick=256` ops per rocket per tick; `spawn` consumes one `tryConsumeChild()` per
target, capped by `maxChildren`; generation depth is capped by `maxDepth`, and the `RocketSpec` tree by
`maxNestingNodes=128`. An op only mutates `ProgramState` or produces `Effect`; it never writes attributes or touches the
world.

Acceptance: `InterpreterTest` (20 cases, including `waitSpendsExactlyItsTicks`,
`callRunsNestedProgramThenReturns`, `launchUsesAttributeSpeedWhenPresent`, `savesAndResumesMidWait`),
`ProgramParserTest` (19 cases), `RocketBrainTest.aCollisionSpendsTheWaitingTime`.

### 2.3 C3 · Attribute layering and precedence

Precondition: a profile has `defaults`; an item may carry an `overlay` holding only the keys its player changed.

Postcondition: the effective bag is `profile.defaults.overlay(item.overlay)`, the upper layer wins, every other key is
kept, and the bag is immutable for the rocket's lifetime; precedence runs overlay, then profile defaults, then the
`Attributes` constants.

Attributes are input overrides, not op output: the speed of `launch` is never written back into the bag, a second
`launch` uses its own speed, and `sound` and `light` behave the same way. Invariants: unknown keys survive layering,
saving, and a network round trip, and boolean keys canonicalize to boolean NBT (`AttributeBag.of`).

Acceptance: `AttributeBagTest.overlayWinsButKeepsOtherKeys` / `unknownKeysSurviveRoundTrip` /
`booleanRepresentationsCanonicalize`, `MagicFireworkLaunchTest.aPerInstanceOverlayWinsOverTheProfileDefault`.

### 2.4 C4 · Flight and collision contract

- `launch` sets the velocity vector; the direction comes from `flight.direction.yaw` (horizontal, 0 is the launcher's
  forward, increasing rightwards) and `flight.direction.pitch` (polar angle, 0 is straight up); both at 0 is a vertical
  ascent.
- Each tick first brakes `0.08` blocks per tick along the flight line, then applies the `maxSpeed` hard cap, which
  changes the magnitude only and never the heading; at zero speed the rocket hovers (`physics/FlightStep`).
- Height is roughly `v² / 0.16` blocks; hitting a block ends only the current `wait`, the program continues, and the
  rocket neither bounces nor changes its line.

Acceptance: `FireworkSimulatorTest.theBrakeBleedsTheRiseToAHover` / `anAimedShotStopsWithoutChangingItsLine` /
`fliesUpAndBursts`.

### 2.5 C5 · Baking, budget, and cache contract

Precondition: `burst` resolves a `Show`.

Postcondition: `TickLedger.claimPoints(maxPointsPerShow)` claims this tick's budget, and a result of ≤0 skips this
burst; `Evaluate.evaluate(show, seed, budget)` produces a `Plan` stably sorted by time. Per-burst geometry and color
overrides apply at send time without touching the cache. Nearby players (256 blocks by default, `<=0` disables cropping)
are filtered by protocol capability first, then one encoding is broadcast to all of them.

`Plan.events` enter `ScheduledEffects` and play at their absolute game time.

Determinism: the same `(show, seed, budget)` produces the same `Plan` point for point, and the random stream derives
from an explicit seed. Cache: `ShowPlanCache` holds at most 32 entries keyed by
`(show.id, seedSensitive ? seed : 0, points)`; a truncated plan is never cached, because that would freeze a budget
shortfall into a permanent defect.

`ScheduledEffects` holds at most `maxPendingEffects=1024` globally, and a dimension unload drops that dimension's
entries immediately.

Acceptance: `EvaluateTest.sameSeedGivesTheSamePlan` / `aTightBudgetMarksThePlanTruncated`,
`ShowPlanCacheTest.truncatedPlansAreNotCached`, `TickLedgerTest`,
`ShowServiceBroadcastTest.oneEncodingIsSharedByEveryRecipient`.

### 2.6 C6 · Network protocol contract

- The 1.20.1 custom channel over `FriendlyByteBuf`; the first byte of a packet is `PROTOCOL_VERSION` (currently 4), and
  a mismatched version is dropped rather than parsed compatibly.
- Four channels: `profile`, `cloud` (server to client: attributes, seed, age, velocity, and the baked point stream),
  `adjust_flight`, and `adjust_direction` (client to server: crafting-table steps).
- A `cloud` packet carries `origin + FrameStream + flicker` and never a show id; positions quantize to 1/512 block and
  velocities to 1/4096 block per tick, saturating beyond a short.
- The read side checks limits before allocating: point count ≤ `maxPointsPerShow` and flicker count ≤ `MAX_STAMPS`, so a
  hostile count raises `DecoderException` instead of allocating.
- On the client, all clouds share `maxClientPointsPerTick=4096` per tick and at most 64 clouds play at once; excess
  points are dropped, never queued.
- The client only replays: it parses no profile, executes no op, and infers no burst.

Acceptance: negative cases such as `CloudProtocolReadLimitTest.aHostilePointCountIsRejectedBeforeAnyAllocation`,
`FireworkNetworkingTest`, `CloudCursorTest`.

### 2.7 C7 · Lifecycle and persistence contract

Runtime ownership: one running server has exactly one `FireworkRuntime` holding content, definitions, ledger, lights,
scheduled effects, the plan cache, and the library; no new static mutable state appears outside the
`RuntimeRegistry` seam.

Startup: a reload may land before `SERVER_STARTING`, and its result waits in `pendingDefinitions/pendingContent` until
the first runtime adopts it. After `SERVER_STARTED` the runtime binds the world library and the light ledger and clears
light blocks left by the previous crash. Each tick runs `ledger.reset()`, `scheduled.tick()`, `lights.tick()` in that
fixed order.

Stop and dimensions: `SERVER_STOPPED` triggers `runtime.close()`, which clears queued effects, light sources, and the
plan cache; a dimension unload drops that dimension's queued effects and placed lights.

Rocket persistence: `RocketBrain` saves the profile, base bag, age/seed/depth/child count, call stack (program id, pc,
absolute wait), child tree, pending child queue, and heading, and continues from the same tick after a chunk reload; the
collision flag and the afterglow counter stay out of the save (see `impl.md` §3.9).

Light persistence: `LightLedger` is a `SavedData` (`magic_firework_lights`) recording `pos` to `untilTick` per
dimension; startup removes only blocks that are still `minecraft:light`.

Library persistence: one NBT file per entry, written through a temporary file and `ATOMIC_MOVE`; `created` comes from
the injected `Clock`; `version` is an `AtomicLong` that invalidates reader caches; the default quota is 32 entries per
author, and names match `[a-z0-9_-]{1,32}`.

Acceptance: `RocketBrainTest.saveAndLoadKeepsAgeSeedAndStack` / `pendingChildrenAndTheChildTreeSurviveSaveAndLoad`,
`LightLedgerTest`, `LightSourcesTest.startupCleanupRemovesOnlyStillLightBlocksAndDropsTheLedger`,
`ContentLibraryAtomicTest.aFailedWriteLeavesTheOldEntryAndNoTempFile`, and the 3 GameTests.

### 2.8 C8 · Creation loop contract

Item NBT: `MagicFirework: { profile, overlay?, children? }` (children recurse with the same shape) and
`MagicFireworkBlueprint: { v: 1, source, cost }` (a `source` means written). A missing root or an illegal profile falls
back to `magic-firework:ring12`; subtree read and write stay within `maxNestingNodes=128`; only the overlay is stored,
so a data-pack update reaches items already in the world.

Crafting table: the center slot accepts fireworks only; gunpowder sets speed, string sets flight time, and direction
steps by 15°. An adjustment rereads the item on the server and charges or refunds materials, so a forged client packet
can only land inside the allowed range.

Blueprint: one blank blueprint plus one firework writes into the same blueprint, the firework returns as the sample, and
the bill is computed once from the parsed attributes and subtree, then frozen. Redemption needs exactly one written
blueprint, payment must match the bill both in total and item by item, and surplus items are rejected; a written
blueprint never recomputes its cost, so a later data-pack change cannot change an old price.

Acceptance: `FormulaCostTest`, `BlueprintCraftingTest`,
`BlueprintCraftingRecipeTest.oneWrittenBlueprintPaidInFullMatches` /
`theSameTotalWithTheWrongDistributionIsRejected`, `BlueprintDataTest`, `ContentLibraryTest.quotaIsCountedPerAuthor`.

### 2.9 C9 · Errors and trust boundaries

| Input | Checkpoint | Behavior when illegal | Forbidden behavior |
|---|---|---|---|
| Data-pack JSON | Schema (CI) plus `ProgramParser`/`TagCodec` (runtime) | Drop that file and `WARN` with its id | Retain the old version, fail the whole pack, or silently ignore an unknown op |
| Unknown attribute key | `AttributeBag` | Keep and ignore | Error out or delete it |
| Operator configuration | `FireworkConfig` | Missing keys or bad JSON fall back to defaults, out-of-range values clamp | Raising a hard limit |
| Item NBT | `RocketSpec.load` | Truncate to 128 nodes, fall back when the id is missing | Trusting depth or counts |
| Network packet | Version byte plus read-side count limits | Drop the packet or raise `DecoderException` | Allocating before validating |
| Library file | Name pattern, author, size, quota | Reject and raise `IOException` | Half-written files or cross-author overwrites |
| `light` op | Air only plus the config switch | Place nothing | Damage terrain |

### 2.10 Where the invariants live

The invariants are spread across the sections above; this is only an index. Snapshot atomicity and the single runtime
are in §2.1 and §2.7; bag immutability in §2.3; same seed, same plan, no caching of truncated plans, and the per-tick
point cap in §2.5; the call stack, op budget, and subtree node count in §2.2; client-only replay in §2.6; the frozen
cost of a written blueprint in §2.8.

### 2.11 Known contract drift

1. The `ProgramParser` Javadoc still promises to retain the old version, while `DefinitionLoader` now drops bad files
   with a `WARN`. That is leftover documentation debt from ENG-01; C1 wins, and the comment changes the next time that
   file is touched, without a behavior change.
2. The line numbers and statistics in `docs/engineering-review.md` belong to review time (158 `@Test`, 260 now); cite
   code by symbol name instead.
3. `tools/check_docs.py` is a token check, not a semantic one: it stops the op table or the height formula from being
   deleted, but it cannot prove `content-format.md` matches the schemas.
4. Schema equality is sampled, not proven: `SchemaParityTest` pins the `spawn.children` bounds and the shared fixtures,
   not every field's Python-versus-Java agreement.
5. Coverage sits above the gate (numbers and command in the `impl.md` baseline block), but client replay, GUI
   interaction, and network callbacks still have large uncovered paths; the gate forbids regression, it does not certify
   trust.
6. The `light` op bounds are not clamped: the documentation and the schema say `0..400`, the `ProgramParser` `light`
   branch only does `Math.max(0, …)`, and the `Attributes.LIGHT_TICKS` upper bound applies only through an attribute
   override. A data pack can write a long light, and `LightLedger` persists it until it expires: bounded, but not what
   the documentation says. The fix is to clamp at parse time to `Attributes.LIGHT_TICKS` with a boundary test; until
   then, treat `0..400` as documented intent rather than an enforced contract.

---

Next layer: [`impl.md`](impl.md) — the modules, seams, and gates behind these contracts.
