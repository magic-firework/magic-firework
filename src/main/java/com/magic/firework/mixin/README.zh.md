# com.magic.firework.mixin

[English](README.md) | 中文

## Summary

在客户端与专用服务端都会运行的通用 mixin。这里每个生产类只改写 Minecraft 某个类的一处狭窄行为，并按名字登记在 `magic-firework.mixins.json` 里。对于 Fabric API 够不到的行为，这是唯一的扩展手段。

## Configuration

mixin 不声明配置字段。`magic-firework.mixins.json` 承载包名、类列表与 `defaultRequire: 1`，那个文件本身就是足够的配置。

## Semantics

- 一个目标类一个 mixin 类。同一目标上的第二个关注点另开一个类，并另开一条配置条目。
- 默认用 `@Inject` 加显式 `@At`。只有在不存在注入点时，并且提交信息说明了原因，才使用 `@Overwrite`。
- 合并进目标类的成员标注 `@Unique` 并以模组命名；注入处理器本身已经唯一，也仍带模组前缀，因此两种情况都不会与其他模组在同一目标上的 mixin 冲突。
- 注入失败即崩溃是有意的：`defaultRequire: 1` 宁可拒绝启动，也不在 Minecraft 升级后悄悄失效。

## Extension Points

把类加到这里，并在同一次改动里把它的简单类名加进 `magic-firework.mixins.json`，否则 `./gradlew verifyProject` 会发现配置与目录对不上。

## Limitations

- `src/main` 里的 mixin 会在专用服务端运行，所以 `runServer` 是证明的一部分；客户端能编译并不证明那条路径。
- 目前没有生产用的 mixin：目录里只有脚手架的示例，它不改变任何行为，只用来让配置与注入路径保持可运行。

## Model Experience

agent 需要的规则已经在本 README 的 Semantics 一节与 `AGENTS.md` 的 Mixins 一节里，而且注入由 `runServer` 证明而不是靠阅读，因此本包没有自己的 agent 上下文。
