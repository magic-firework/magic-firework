# com.magic.firework.core.eval

English | [中文](README.zh.md)

## Summary

Bakes an authored show into a point stream: one loop walks every stamp, a stamp bursts once or travels its path, and form trees are flattened under the meter. The result is deterministic in the show, the seed and the budget, so the server and a headless test bake the same points.

## Configuration

No configuration fields. The caller supplies the `Budget` and the `Seed`; the size of the result follows from those two and from the show.

## Semantics

- A stamp with a `Spark` becomes points the vanilla client ticks; a stamp without one becomes static puffs at the baked position.
- Every point carries a tick offset, so the client replays the whole show with one cursor and an empty subtree is never needed at runtime.
- The loop flattens lazily: repetition is bounded by the meter, not by what the author wrote.
- The plan also carries the non-visual events, so one bake feeds both the particles and the world effects.

## Extension Points

- A new placement or brushing rule belongs in `Stamp` or `Spark`; a new curve belongs in `core.path`.
- A new non-visual effect is a new `EventSpec` kind, and the platform layer decides how to play it.

## Limitations

- There is no live subtree: a show that would need to decide something from the world cannot be expressed here, by design.
- The baked stream is per burst; a show whose figure must change between bursts re-bakes unless the plan cache holds it.

## Model Experience

#### What an agent reads

`Evaluate`, `Plan` and `FrameStream`, about three hundred lines, plus the point records they produce.

#### What an agent must be told

The bake is pure: it may not read a level, a server or a config, and the determinism in `(show, seed, budget)` is what lets `FireworkSimulator` and the entity share a result.

#### What the code already states

The quantisation and the frame layout live in `FrameStream`'s records; the budget arithmetic lives in `core.Meter`.
