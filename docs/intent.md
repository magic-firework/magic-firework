# Magic Firework: Intent

English | [中文](intent.zh.md)

> **Three-layer contract**: [`intent.md`](intent.md) (this page) · [`spec.md`](spec.md) · [`impl.md`](impl.md).
> This page answers why the mod exists, who it serves, what it promises, and what it refuses to do; the behavior
> contract lives in `spec.md`, and the implementation with its gates in `impl.md`.
>
> **Baseline**: the only source for HEAD, Minecraft and Fabric versions, size, test count, and coverage is the
> baseline block in [`impl.md`](impl.md); this page does not copy those numbers.

## 0. Division of the three-layer contract

- `intent` (this page §1) answers who gets what in which situation, and what is explicitly not done; the failure it
  prevents is a feature set that all runs but never composes into one creation loop.
- `spec` (`spec.md` §2) answers inputs, outputs, timing, limits, error policy, and invariants; the failure it prevents
  is three truths drifting apart: this documentation, the schemas, and the Java parser.
- `impl` (`impl.md` §3) answers how the code is layered, who owns state, and where it can be tested; the failure it
  prevents is logic that is correct but untestable, unreplayable, or leaking across saves.

System overview: authors declare shape and program in JSON; a player tunes parameters at the crafting table and freezes
the recipe into a blueprint; after launch the server interprets the program deterministically, bakes the point cloud
within budget, and sends a single network packet; the client runs no program and replays by a time cursor.

---

## 1. Intent

### 1.1 Intent statement

Let players and data-pack authors compose a one-shot firework performance declaratively, and let the server turn it into
particles and light that every nearby player sees, under bounded, reproducible, untrusted-input conditions.

### 1.2 Users and situations

| Role | Situation | What the system must guarantee |
|---|---|---|
| Data-pack author | Writes `data/<ns>/{inks,shows,fireworks}` and checks it with the schemas and `content-format.md` | A bad file hurts only itself; unknown keys do not break older versions; structural limits are documented |
| Survival player | Tunes speed, flight time, and direction at the crafting table, then launches | Tuning is payable and reversible; the projectile does not damage terrain; budgets apply |
| Builder or director | Reuses one show as several nodes through `show.size/yaw/pitch/color/flicker` | One bake is reused many times; per-burst parameters never edit content |
| Server operator | Configures `config/magic-firework.json`; installs or removes data packs | Content cannot raise a limit; a reload replaces the whole table; a crash cleans up after itself |
| Client player | Watches a firework someone else launched | The client executes no program; a corrupt or mismatched packet is dropped, not a crash |

### 1.3 Product promises (each one must land in a `spec.md` contract)

- P1 Content is declared, not coded: adding a show or a profile changes data only, and `validate_content.py` decides
  validity offline.
- P2 Rocket behavior comes from data: one `(profile, overlay, launch direction)` produces the same collision-free
  trajectory and the same effects on the server and in the headless `FireworkSimulator`.
- P3 Performances are reproducible: the same `(show, seed, budget)` bakes the same `Plan` point for point, and a cache
  hit never changes the result.
- P4 The creation loop closes: the crafting table freezes a bill of materials into a blueprint, and that bill redeems
  the same firework; a blueprint is never edited a second time.
- P5 Inputs are untrusted: content packs, item NBT, network packets, and library files all pass limit and structure
  checks first, and invalid input has a defined outcome that leaves no half-written state.
- P6 World state has a lifecycle: after a stop, a dimension change, or a crash, temporary lights, scheduled effects, and
  particle queues do not leak across that lifecycle.
- P7 The client is a pure replayer: programs and attributes are evaluated on the server only; the client receives baked
  points, times, and colors and emits them by cursor.

### 1.4 Non-goals (explicitly not done)

- No Turing-complete scripting: no jumps, variables, or conditionals; a program is a straight list of ops plus
  `call`/`end` (see `spec.md` §2.2).
- No client-authoritative simulation: the client neither parses `program` nor decides burst points, damage, or drops.
- No server-side rendering or live world editing: `light` places a temporary light source, and only into air.
- No cross-version compatibility promise: the target is fixed at 1.20.1 and Java 17 bytecode.
- No performance promise: budgets guarantee bounds, not milliseconds (see `impl.md` §3.9).

### 1.5 Intent-level success criteria

```bash
./gradlew build          # 编译 + 单测 + GameTest + 格式/静态分析/覆盖率门禁
python3 tools/validate_content.py
python3 tools/check_docs.py
```

All three commands are green, and no acceptance item in `spec.md` §2.1 through §2.10 is red, before the version counts
as handed over; a mod that merely starts is not a success.

---

Next layer: [`spec.md`](spec.md) — the behavior contracts and executable acceptance behind these promises.
