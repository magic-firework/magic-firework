# Failure handling

English | [中文](failure-handling.zh.md)

A mod that silently stops working is worse than one that refuses to start, and a tick-handed failure is worse than a load-time one. These rules keep a failure visible at the point a player or a server admin can act on it.

- Fail loud at load when a required resource is wrong: throw in `onInitialize` with the mod id and the offending value in the message. A silently skipped feature costs more debugging time than a crash; an optional file that only tunes limits or adds content may instead fall back to its default with a warning, as `config` and `content` state.
- No silent `catch`. An empty one names its parameter `ignored` and says in a comment why nothing is required; a handler that does anything else logs or rethrows, and the `try` body stays the one statement that can throw. [linting.md](linting.md) states the shape a gate enforces.
- Never catch `Throwable`. Never `printStackTrace()`.
- Use `LOGGER`: `info` for lifecycle events, `warn` for a recovered condition, `error` only for something a player or a server admin must act on. Include the mod id once in the message, not in every line.
- An unknown outcome is reported as unknown. If a save, a datapack load, or a client packet can fail half-way, say so in the log and leave the state visibly untrusted instead of continuing as if it succeeded.

The mechanical half is enforced: `IllegalCatch` for `Throwable`, no `printStackTrace` or `System.out`, and `VerifyEmptyCatch` for the empty-catch shape. See [linting.md](linting.md) for where each rule lives.
