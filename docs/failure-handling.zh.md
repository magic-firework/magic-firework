# 失败处理

[English](failure-handling.md) | 中文

悄悄停止工作的模组，比拒绝启动的模组更糟；在 tick 里才暴露的失败，也比加载期的失败更糟。这些规则让失败在玩家或服主能够采取行动的地方暴露出来。

- 加载期发现必需资源不对时立刻大声失败：在 `onInitialize` 里抛出异常，消息里带上模组 id 与出错的值。悄悄跳过的功能比一次崩溃更费调试时间；只调上限或加内容的选配文件可以改为记一条警告并回落到默认值，具体由 `config` 与 `content` 说明。
- 不要沉默的 `catch`。空的 `catch` 把参数命名为 `ignored`，并用注释说明为什么什么都不需要做；做别的事情的处理器要打日志或重新抛出，`try` 体仍然只留唯一可能抛出的那一条语句。门禁强制的形状写在 [linting.md](linting.zh.md) 里。
- 永不 catch `Throwable`。永不 `printStackTrace()`。
- 用 `LOGGER`：生命周期事件用 `info`，已经恢复的情况用 `warn`，只有玩家或服主必须处理的事情才用 `error`。模组 id 在消息里出现一次，而不是每一行都出现。
- 结果未知就报未知。存档、datapack 加载或客户端数据包可能只完成一半时，在日志里说清楚，并让状态明显处于不可信状态，而不是当作已成功继续跑。

机械的那一半是有门禁的：针对 `Throwable` 的 `IllegalCatch`、禁止 `printStackTrace` 与 `System.out`，以及管空 `catch` 形状的 `VerifyEmptyCatch`。每条规则住在哪里见 [linting.md](linting.zh.md)。
