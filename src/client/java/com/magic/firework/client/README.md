# com.magic.firework.client

English | [中文](README.zh.md)

## Summary

The client entrypoint. Renderers, HUD overlays, keybinds and screens register here, in `onInitializeClient`, because those four things exist only on a physical client. A dedicated server never loads this package.

## Configuration

No configuration fields exist yet. A future client option would be read here and rendered by a screen registered in the same call.

## Semantics

- `onInitializeClient` runs once per client launch, after the common `onInitialize`, and only on a physical client.
- `src/main` must not import anything from this package: `splitEnvironmentSourceSets()` gives the common source set no client class on its classpath, so such an import fails to compile.
- Work that must happen on both sides stays in `com.magic.firework`, the common source set; this package calls into it rather than duplicating it.

## Extension Points

Add a renderer, a HUD overlay, a keybind or a screen in `onInitializeClient`. A keybind that triggers game logic calls into common code instead of implementing the behaviour here.

## Limitations

- Nothing is registered yet: the client starts with no renderer, keybind or screen from this mod.
- Anything visible here is proven by `runClient` and a screenshot, not by a green build.

## Model Experience

The client entrypoint only forwards to registration points, and the constraints an agent needs are stated by the renderer and keybind code it registers, so this package adds no agent context of its own.
