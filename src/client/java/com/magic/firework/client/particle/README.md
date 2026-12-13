# com.magic.firework.client.particle

English | [中文](README.zh.md)

## Summary

The one particle this mod owns: a configurable copy of vanilla's firework spark, because the vanilla class is package-private and a baked show has to set colour, fade, lifetime, trail and flicker after creation.

## Configuration

No configuration fields. The spark is created from a baked point's position and velocity, and `CloudPlayer` sets its colour, trail and flicker before the first tick.

## Semantics

- The particle is created once per point and then ticks itself; nothing here reads the show again.
- Its provider is registered on the client only, and the common side only names the type.

## Extension Points

- A new particle is a type in `registry.ModParticles` plus its provider and class here.

## Limitations

- Client only: nothing in `src/main` may reference this class.
- A particle that misses its tick is dropped, so the effect is not replayed after a lag spike.

## Model Experience

One particle class plus its nested provider; the type itself is declared on the common side, so an agent edits both halves or neither.
