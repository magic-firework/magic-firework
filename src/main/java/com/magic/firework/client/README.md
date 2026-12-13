# com.magic.firework.client

English | [中文](README.zh.md)

## Summary

Server-safe client code: the playback cursor that decides which baked points and flashes are due at a tick, and the small helpers the editor screen and the server-shared layout agree on. Nothing here imports a Minecraft client class, so it compiles into the common source set.

## Configuration

No configuration fields. The cursor is driven by the tick the host supplies, and the point budget comes from `config.FireworkLimits`.

## Semantics

- The cursor is pure bookkeeping: it answers what is due, never draws anything, so it is testable without a renderer.
- Points that miss the per-tick budget are dropped and counted rather than queued, because a replayed particle would break the show's timing.
- This directory may run on a dedicated server, so it must never touch a client-only class.

## Extension Points

- A new piece of playback logic that a test can drive belongs here; anything that needs a renderer belongs in the client source set's half of this package.

## Limitations

- The package name is shared with `src/client/java`: the entrypoint and the screen live there, and this half must stay free of them.

## Model Experience

The server-safe half of a split package: an agent checks which directory it is editing before adding a class, because a client import here fails the split compile.
