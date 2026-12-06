# com.magic.firework.client.screen

English | [中文](README.zh.md)

## Summary

The drawing half of the firework editor: the screen, its chrome, the direction preview and the renderer that reads the layout the other half defines.

## Configuration

No configuration fields. Widget positions come from `com.magic.firework.client.screen`'s layout constants in the main source set.

## Semantics

- The screen sends a change to the server menu and renders whatever comes back; it never edits the stack itself.
- Nothing here is persisted, and the screen holds no reference to a level after it closes.

## Extension Points

- A new screen is registered with `MenuScreens.register` in the client entrypoint and reads its geometry from the layout package.

## Limitations

- Client only: the container it talks to lives in `com.magic.firework.screen` and runs on the server.
- The layout is not recomputed at runtime, so resizing the window does not reflow the editor.

## Model Experience

The drawing half of a split package; an agent adding a widget edits this directory for the drawing and the main-side directory for the geometry.
