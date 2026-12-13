# com.magic.firework.effect

English | [中文](README.zh.md)

## Summary

The world-facing effects of a baked show: temporary light, the palette a shape is painted with, the sounds an event names, and the client ascent trail. Each is a decision about a position and a time, which is why the placement and expiry logic is separated from the level it writes to.

## Configuration

No configuration fields. Light placement follows `FireworkLimits.allowLightBlocks()` and the 0..400 tick bound the format allows; the palette follows the show.

## Semantics

- Light touches only air, so the op cannot destroy terrain, and every placement is mirrored into a save-backed ledger so a crash cannot leave a light behind.
- The ledger keys by dimension and stores the expiry tick, and startup removes only blocks that are still a light block.
- The trail is derived entirely from the synced attributes, so it costs no packets and cannot disagree with the server's idea of the profile.
- The palette keeps particle option creation out of the shape code, so a shape never needs to know a particle type.

## Extension Points

- A new world effect is a class here plus a case in the platform scheduler; a new colour rule is a `Palette` change.

## Limitations

- Light is a block placement, not a light source: a chunk that is not loaded cannot be lit.
- The trail is client-side and cosmetic; it is not saved and not sent.

## Model Experience

#### What an agent reads

Six small classes, with `LightSources` separated from `LightSurface` so placement and expiry are testable without a server.

#### What an agent must be told

Anything here that needs a level goes behind the surface interface; the alternative is a class that only a running server can test.

#### What the code already states

The light ledger's on-disk shape and the palette's inputs are in those classes; the op that triggers them is in `program`.
