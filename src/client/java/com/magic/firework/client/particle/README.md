# com.magic.firework.client.particle

English | [中文](README.zh.md)

## Summary

The one particle this mod owns: a configurable copy of vanilla's firework spark, because the vanilla class is package-private and a baked show has to set colour, fade, lifetime, trail and flicker after creation.

## Configuration

No configuration fields. Every option arrives in the particle's own options record, which the show's baked points fill.

## Semantics

- The particle is created once per point and then ticks itself; nothing here reads the show again.
- Its provider is registered on the client only, and the common side only names the type.

## Extension Points

- A new particle is a type in `registry.ModParticles` plus its provider and class here.

## Limitations

- Client only: nothing in `src/main` may reference this class.
- A particle that misses its tick is dropped, so the effect is not replayed after a lag spike.

## Model Experience

Two client classes and their options record; the type itself is declared on the common side, so an agent edits both halves or neither.
