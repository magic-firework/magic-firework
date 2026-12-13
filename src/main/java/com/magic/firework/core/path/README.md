# com.magic.firework.core.path

English | [中文](README.zh.md)

## Summary

The curve a stamp's pen travels, in the shape's own space: a line, an arc or one sampled segment of them. Pure geometry with no time and no world, so a path can be authored, tested and reused by any form.

## Configuration

No configuration fields. A path is built from points and sampled with `at(u)`; the endpoints are its only contract.

## Semantics

- `at(0)` is where the stroke starts and `at(1)` where it ends, so a caller that walks `u` uniformly spends the same time on a short segment as on a long one.
- Units are the shape's local space; nothing here knows about blocks, ticks or the burst origin.

## Extension Points

- A new curve is a new implementation of the sealed interface plus its own sampling test.

## Limitations

- Only straight lines and circular arcs exist; a curve that needs different sampling density has to be approximated by several paths.

## Model Experience

#### What an agent reads

One sealed interface and three small implementations.

#### What an agent must be told

Sampling must stay pure and total: `at` accepts any `u` in `[0, 1]` and never touches the world, because the bake calls it once per point.

#### What the code already states

The arc's parameterisation is in its own record; the caller-facing contract is the two endpoints.
