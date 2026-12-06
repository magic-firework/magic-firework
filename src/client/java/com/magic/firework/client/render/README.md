# com.magic.firework.client.render

English | [中文](README.zh.md)

## Summary

The entity renderer: draws a rocket as the item it came from, which keeps the entity model-free until there is a reason to give it one.

## Configuration

No configuration fields. The texture is a vanilla item texture chosen once.

## Semantics

- The renderer reads the item stack the entity carries; it does not simulate or predict movement.

## Extension Points

- A new visual is a new renderer registered in the client entrypoint, not a branch inside this one.

## Limitations

- There is no entity model, so an animated rocket would need a second renderer.
- Client only, and registered by the client entrypoint.

## Model Experience

One renderer class; the registration it needs lives in the client entrypoint, so an agent adds a renderer there rather than here.
