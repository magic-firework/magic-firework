# com.magic.firework.platform

English | [中文](README.zh.md)

## Summary

One runtime per running server, and the seams around it: content resolution, the tick ledger, the plan cache, scheduled world effects, the wire format and the one global reference that locates the runtime. Everything that used to be a static field hangs off the runtime instead, so a stopped world cannot leave its level behind.

## Configuration

No configuration fields of its own. The tick caps come from `config.FireworkLimits`, and the plan cache is cleared whenever content or the library changes.

## Semantics

- A reload may arrive before the server starts: its snapshot waits and the first runtime adopts it, then a reload swaps the snapshot and clears the cache in one write.
- The ledger is per runtime, not static, so two servers or two tests can never steal each other's spawn or point allowance.
- Scheduled effects keep a dimension id, not a level, and a dimension unload drops its entries; a stopped server closes the runtime, which is what finally releases the level references.
- A show with no jitter or thickness is seed-independent, so the cache keys it at seed 0 and one bake serves every burst.

## Extension Points

- A new per-tick limit is a counter in `TickLedger` reset by the runtime's tick; a new wire field is a `CloudProtocol` change plus the client reader.
- A new world effect is scheduled through `ScheduledEffects` rather than ticked by its own listener.

## Limitations

- `RuntimeRegistry` is deliberately a global map keyed by the running server, because a resource reload has no other way to find it; nothing else may hold a server reference statically.
- The plan cache is memory-only and per runtime; a restart re-bakes.

## Model Experience

#### What an agent reads

Eleven classes around one runtime: content, definitions, ledger, cache, scheduler, protocol and the reload adapters.

#### What an agent must be told

The ownership rule is the whole design: a `ServerLevel` may only be reached through something the runtime owns, so a stopped world releases everything at once.

#### What the code already states

The protocol's quantisation and the ledger's accounting are stated where they are implemented; the runtime lifecycle is in `docs/architecture.md`.
