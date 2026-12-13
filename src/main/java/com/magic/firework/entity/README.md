# com.magic.firework.entity

English | [中文](README.zh.md)

## Summary

The rocket entity, split in two: `MagicFireworkEntity` is the Minecraft adapter that moves and persists, and `RocketBrain` is the program side with no world, so the program's behaviour is testable without a server.

## Configuration

No configuration fields. A rocket's attributes come from `rocket.RocketSpec` and the profile defaults, resolved once at launch.

## Semantics

- The brain owns the call stack, the delayed children and the flight direction; the entity only applies effects, moves the brain's state into the world and saves it.
- A reload never changes a flying rocket: its resolved attributes and its spec are fixed for life.
- Launch resolves the profile and refuses instead of substituting a default, so a rocket is never a silently different firework.

## Extension Points

- A new op effect is applied in the entity; anything that decides when belongs to `program`. A new persisted field belongs in the entity's save and in the brain's state together.

## Limitations

- The entity is not the only host: the simulator runs the same brain, so a behaviour added here only exists in the game.
- Saving mid-wait is exact only because the wait stores an absolute age; a countdown field would lose ticks across a reload.

## Model Experience

Two files with a deliberate split: the brain is where an agent can write a test, and the entity is where every Minecraft type lives.
