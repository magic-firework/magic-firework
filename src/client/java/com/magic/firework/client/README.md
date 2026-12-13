# com.magic.firework.client

English | [中文](README.zh.md)

## Summary

The client entrypoint: the entity renderer, the spark particle factory, the editor screen, the two server-to-client packet receivers and the two client tick hooks register here, in `onInitializeClient`, because each needs a physical client. A dedicated server never loads this package.

## Configuration

No configuration fields. The client reads no file of its own; what it plays arrives through the server's synced profiles and baked clouds.

## Semantics

- `onInitializeClient` runs once per client launch, after the common `onInitialize`, and only on a physical client.
- The two receivers decode a profile and a cloud on the network thread, then hand them to the client thread; a packet from another protocol version is dropped before it allocates.
- `ClientProfiles` and `CloudPlayer` each advance from one `END_CLIENT_TICK` hook, so playback is driven by the client clock rather than by a packet's arrival time.
- `src/main` must not import anything from this package: `splitEnvironmentSourceSets()` gives the common source set no client class on its classpath, so such an import fails to compile.
- Work that must happen on both sides stays in `com.magic.firework`, the common source set; this package calls into it rather than duplicating it.

## Extension Points

Add a renderer, a particle factory, a packet receiver or a tick hook in `onInitializeClient`. A keybind or HUD overlay that triggers game logic calls into common code instead of implementing the behaviour here.

## Limitations

- There is no keybind or HUD overlay yet: the editor opens from its block, and everything visible comes from a rocket or a cloud.
- Anything visible here is proven by `runClient` and a screenshot, not by a green build.

## Model Experience

The client entrypoint only forwards to registration points, and the constraints an agent needs are stated by the renderer, screen and particle code it registers, so this package adds no agent context of its own.
