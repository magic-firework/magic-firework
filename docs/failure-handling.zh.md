# 失败处理

[English](failure-handling.md) | 中文

悄悄停止工作的模组，比拒绝启动的模组更糟；在 tick 里才暴露的失败，也比加载期的失败更糟。这些规则让失败在玩家或服主能够采取行动的地方暴露出来。

- 加载期发现配置或必需资源不对时立刻大声失败：在 `onInitialize` 里抛出异常，消息里带上模组 id 与出错的值。悄悄跳过的功能比一次崩溃更费调试时间。
- 不要空 `catch`。如果某个失败确实可以忽略，写明异常类型以及为什么安全，并把 `try` 体收缩到唯一可能抛出的那一条语句。
- 永不 catch `Throwable`。永不 `printStackTrace()`。
- 用 `LOGGER`：生命周期事件用 `info`，已经恢复的情况用 `warn`，只有玩家或服主必须处理的事情才用 `error`。模组 id 在消息里出现一次，而不是每一行都出现。
- 结果未知就报未知。存档、datapack 加载或客户端数据包可能只完成一半时，在日志里说清楚，并让状态明显处于不可信状态，而不是当作已成功继续跑。

`config/checkstyle/checkstyle.xml` 强制了其中的机械部分：`EmptyCatchBlock`、针对 `Throwable` 的 `IllegalCatch`，以及禁止 `printStackTrace` 与 `System.out`。豁免某条规则的方法见 [`linting.md`](linting.zh.md)。
