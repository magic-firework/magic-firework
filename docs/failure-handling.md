# Failure handling

English | [中文](failure-handling.zh.md)

A mod that silently stops working is worse than one that refuses to start, and a tick-handed failure is worse than a load-time one. These rules keep a failure visible at the point a player or a server admin can act on it.

- Fail loud at load when a configuration or a required resource is wrong: throw in `onInitialize` with the mod id and the offending value in the message. A silently skipped feature costs more debugging time than a crash.
- No empty `catch`. If a failure is genuinely ignorable, name the exception type and why it is safe, and keep the `try` body to the one statement that can throw.
- Never catch `Throwable`. Never `printStackTrace()`.
- Use `LOGGER`: `info` for lifecycle events, `warn` for a recovered condition, `error` only for something a player or a server admin must act on. Include the mod id once in the message, not in every line.
- An unknown outcome is reported as unknown. If a save, a datapack load, or a client packet can fail half-way, say so in the log and leave the state visibly untrusted instead of continuing as if it succeeded.

`config/checkstyle/checkstyle.xml` enforces the mechanical half of this: `EmptyCatchBlock`, `IllegalCatch` for `Throwable`, and no `printStackTrace` or `System.out`. See [`linting.md`](linting.md) for how a rule is exempted.
