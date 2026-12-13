# com.magic.firework.core.show

English | [中文](README.zh.md)

## Summary

The authored drawing: a show is a palette and a flat list of stamps, each stamp places a form at a tick and may turn every point into a vanilla spark. Nothing here knows about a world, a packet or a config, which is what lets a show be written by hand, loaded from a data pack and baked by a test.

## Configuration

No configuration fields. A stamp carries its own timing, placement, colour, size and optional spark; the show owns the palette its colour indices point into.

## Semantics

- A show has no tree: every stamp is independent, so the bake is one loop and the client needs no nested state.
- A stamp's duration is measured in ticks from the burst; `Spark` decides whether points fly on vanilla physics or sit still.
- Colour indices are into the show's own palette, so a show can be recoloured without rewriting each stamp.
- An `EventSpec` is scheduled relative to the stamp's start, which is how one bake drives sound and light as well as points.

## Extension Points

- A new way to place a stamp is a new `Form`; a new way for points to fly is a `Spark` field.
- A new world effect is a new `EventSpec` kind, and `platform` decides how to play it.

## Limitations

- A stamp cannot depend on an earlier stamp's result: the model has no data flow between stamps, by design.
- Only the palette can be shared; two stamps that must move together are authored as one form.

## Model Experience

#### What an agent reads

Four records — `Show`, `Stamp`, `Spark`, `EventSpec` — and the palette convention between them.

#### What an agent must be told

These records are the format the data pack, the item tag and the library all decode into, so a field added here is a format change and needs `docs/content-format.md` and the schema in the same change.

#### What the code already states

Field names and units are on the records; the reader-facing meaning is in `docs/content-format.md`.
