# com.magic.firework.physics

English | [中文](README.zh.md)

## Summary

The one piece of motion the entity and the headless simulator share, so a simulated test describes the game. Each tick brakes the flight line and then applies the speed ceiling.

## Configuration

No configuration fields. The brake is `FireworkLimits.DECELERATION` and the ceiling is `FireworkLimits.maxSpeed()`, both tuned through `config`.

## Semantics

- Braking is one force along the flight line, so a straight shot and an aimed one slow down the same way.
- Speed runs down to zero and stays there for the rest of the flight time; nothing turns the rocket around.
- The ceiling applies after the brake, so neither the launch speed nor a forged one can cross it for even one tick.

## Extension Points

- A change to the motion belongs in this class and nowhere else, because two hosts read it and a second copy would drift.

## Limitations

- There is no gravity, drag or collision here: hitting a block ends a wait in the host, not in this step.

## Model Experience

#### What an agent reads

One class with two static methods.

#### What an agent must be told

Both hosts must call the same method; a test that reimplements the brake would pass while the game behaves differently.

#### What the code already states

The units — blocks per tick, per-tick delta — are on the methods themselves.
