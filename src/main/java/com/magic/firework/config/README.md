# com.magic.firework.config

English | [中文](README.zh.md)

## Summary

Server policy: the file an operator writes and the limits the code reads. One immutable record parses `config/magic-firework.json` once at startup, clamps every value to the bound the code assumes, and copies the result into the static limit table the runtime reads.

## Configuration

`config/magic-firework.json` accepts `maxChildren`, `maxDepth`, `maxSpeed`, `allowLightBlocks`, `maxPointsPerShow` and `maxPointsPerTick`. A missing file, a missing key or an unparsable file keeps that value's default.

## Semantics

- The file is read once, at mod initialisation, before the first tick; a running server is never re-read.
- Every value is clamped to a hard bound, so a config can lower a limit but cannot raise one past what the code assumes.
- A config cannot switch off a structural content limit: those live in `core.ContentLimits` and are part of the format.
- `apply()` is the one writer of `FireworkLimits`; after startup the limit table is read-only.

## Extension Points

- A new tunable limit is a record component, an entry in the file schema, a clamp in the compact constructor, a field with a setter in `FireworkLimits`, and one line in `apply()`.

## Limitations

- A change needs a server restart; there is no reload command.
- A malformed file falls back to the defaults with one warning and does not keep the previous run's values.

## Model Experience

#### What an agent reads

Two classes: the record that parses the file and the table it writes into.

#### What an agent must be told

The limit table is global mutable state by design and `apply()` runs once; a second writer would make a per-world value impossible to reason about.

#### What the code already states

The clamp ranges and the file's key names are in the record's compact constructor and the Javadoc above it.
