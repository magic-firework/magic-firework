# com.magic.firework.core.shape

English | [中文](README.zh.md)

## Summary

Shapes to draw with: an ink is a point cloud, and a form places copies of one with groups, rings, arrays, mirrors, colour and scale. A form tree is authored data that flattens into points under the caller's meter, so a shape can never outgrow the server's budget.

## Configuration

No configuration fields. A form carries its own parameters — count, radius, spacing, scale, colour offset — and the content loader fills them from `inks/` files.

## Semantics

- A form is an authoring unit, not an execution unit: `emit` returns points, never a lazily walked tree.
- The tree is plain data with no cycles and no code, so a data pack cannot make the loader loop.
- Colour and scale compose down the tree, so a leaf ink stays a bare point cloud and needs no code to be inspected or edited.

## Extension Points

- A new composition is a new form record; a new leaf is data under `data/<namespace>/inks/`.
- A new attribute that a form reads belongs in `attribute`, not here.

## Limitations

- Flattening is eager under the meter, so a very repetitive tree costs one point per copy even when it is clipped by the budget.
- There is no transform stack the caller can reuse; compose the form tree instead.

## Model Experience

#### What an agent reads

`Form`, `Ink` and their records; `Form.emit` is the one entry point.

#### What an agent must be told

Every `emit` receives the meter that bounds it; a form that walks its own children without the meter lets a data pack exceed the server's point budget.

#### What the code already states

The composition operators and their parameter names are in the records themselves; `docs/content-format.md` owns the file format.
