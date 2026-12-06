# com.magic.firework.client.screen

English | [中文](README.zh.md)

## Summary

The text and geometry the editor screen renders: the fixed layout, the step list that turns a page into its slots, and the attribute lines shown above the table. Shared with the server so both sides agree on what a page holds.

## Configuration

No configuration fields. Every slot position and every label is a constant or a translation key in this package.

## Semantics

- The layout is data, not drawing: the screen reads it, and a test can assert a slot without a window.
- Every player-visible string is a translation key whose value carries the `%s` slot for the number or id it shows.

## Extension Points

- A new page or slot starts in `EditorLayout` and `EditorSteps`; the drawing code in the client source set consumes them.

## Limitations

- The package name is shared with `src/client/java`: the renderer and the screen class live there, and this half must stay free of them.

## Model Experience

The layout half of the editor; the drawing half is the client source set's directory of the same name, and an agent checks which one it opened.
