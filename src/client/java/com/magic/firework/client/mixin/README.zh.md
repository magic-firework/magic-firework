# com.magic.firework.client.mixin

[English](README.md) | 中文

## Summary

仅客户端的 mixin：与通用 mixin 包同一套纪律，作用于只存在于物理客户端的类。这里每个生产类按名字登记在 `magic-firework.client.mixins.json` 里，`src/main` 中的任何代码都不得提到它。

## Configuration

mixin 不声明配置字段。`magic-firework.client.mixins.json` 承载包名、类列表与 `defaultRequire: 1`，通用配置从不列出客户端类。

## Semantics

- 一个目标类一个 mixin 类，一条配置条目对应一个；第二个关注点另开一个类。
- 优先 `@Inject` 加显式 `@At`；只有在不存在注入点时才用 `@Overwrite`，并在提交信息里说明原因。
- 合并进目标类的成员标注 `@Unique` 并以模组命名；注入处理器本身已经唯一，也仍带模组前缀，注入点指向专用服务端永远不会加载的客户端方法。
- 注入失败即崩溃是有意的，因此 Minecraft 升级时问题会在这里暴露，而不是悄悄丢掉功能。

## Extension Points

把类加到这里，并在同一次改动里把它的简单类名加进 `magic-firework.client.mixins.json`，否则 `./gradlew verifyProject` 会发现配置与目录对不上。

## Limitations

- 只有 `runClient` 能证明本包里的注入；绿色构建只证明它能编译，仅此而已。
- 目前没有生产用的客户端 mixin：目录里只有脚手架的示例，它不改变任何行为，只用来让客户端配置与注入路径保持可运行。

## Model Experience

客户端 mixin 遵循与通用 mixin 包相同的契约——一个目标一个类、`@Unique` 成员、显式 `@At`——因此除该契约与它要求的 `runClient` 证明之外，没有别的 agent 上下文。
