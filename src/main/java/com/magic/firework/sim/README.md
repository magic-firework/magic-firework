# com.magic.firework.sim

English | [中文](README.zh.md)

## Summary

Runs a program with no world: the same interpreter and the same flight step as the entity, no packets and no particles. It is the acceptance test of the data layer and the command an operator uses to see what a profile does before anyone lights it.

## Configuration

No configuration fields. The caller passes the profile, the tick budget to run and the launch origin and direction.

## Semantics

- The result carries the live ticks, the burst and child counts, the highest point and a sample list, so a command can print a trace without a renderer.
- Because it shares the interpreter and `physics.FlightStep` with the entity, a difference between the two is a bug in the host, not in the simulation.
- Nothing here allocates per tick beyond the samples it records, and the sample stride is the caller's.

## Extension Points

- A new observable for a trace is a field on the result record plus one line in the loop.

## Limitations

- There is no collision, no other entity and no chunk loading: a simulated rocket passes through terrain.
- Effects are counted, not played; the world-side result is whatever the host does with them.

## Model Experience

#### What an agent reads

One class with a result record and a sample record.

#### What an agent must be told

The value of this package is that it must never import `Entity` or `Level`; an import of either removes the only test that can run a real profile without a server.

#### What the code already states

The result fields name what a trace prints, so the command and the acceptance test need no second description.
