# com.magic.firework

[English](README.md) | 中文

## Summary

模组入口，也是其他每个包所依赖的定义所在。它持有 mod id、logger，以及把路径变成 registry id 的那一个辅助方法；`onInitialize` 装配配置、注册表、重载监听器与每服务器一个的 runtime。服务端可见的一切都从这里开始。

## Configuration

没有自己的字段。`onInitialize` 通过 `config.FireworkConfig` 读取 `config/magic-firework.json`，并把它应用一次到 `config.FireworkLimits`；字段与默认值属于 config 包。

## Semantics

- `onInitialize` 只运行一次，时机是游戏到达可加载模组的状态，物理客户端与专用服务端都会跑。它只做装配：注册、两个重载监听器、服务器启动、tick、停止与维度卸载事件、创造模式页签和命令树。
- 一个服务器拥有一个 `FireworkRuntime`；入口启动并停止它，但从不持有它的状态，因此停掉的世界会释放 runtime 持有的全部内容。
- `id(path)` 加上模组命名空间，并且是唯一构造 `ResourceLocation` 的地方；那一行上的 Checkstyle 豁免说明了这一点。
- registry id 一旦发布就是永久的：改名会让既有世界丢失或重复对象，所以改名属于带数据修复的迁移，不是重构。
- `src/main` 在没有客户端类的情况下也能编译，因此这里的 `net.minecraft.client.*` 导入是编译错误，而不是风格问题。

## Extension Points

- 新的注册对象是 `registry.ModRegistries` 里的一个字段加上 `onInitialize` 里的一次调用；新的重载监听器或服务器事件是这里的又一条注册。
- 只有客户端才能使用的内容（渲染器、界面、粒子工厂、按键）属于客户端源集 `com.magic.firework.client` 的入口。

## Limitations

- 入口无法在 JUnit JVM 里运行：事件与创造模式页签注册表只存在于启动后的游戏里，因此它的证据是 `runServer`。
- 玩家可见的字符串需要在 `assets/magic-firework/lang/en_us.json` 里有一个键，并与使用它的代码同一次提交。

## Model Experience

#### What an agent reads

一个类：配置应用、注册表调用、两个重载监听器、runtime 生命周期、创造模式页签、命令与 `id()`。

#### What an agent must be told

`onInitialize` 只装配、不持有状态；状态在 runtime 里。它在客户端与专用服务端上都会加载，因此任何碰到客户端类的逻辑都属于客户端源集，而 registry id 不经迁移不得改名。

#### What the code already states

装配顺序、库路径与 `id()` 签名都在类里；README 不复述它们，而比本包活得更久的注册规则由 `AGENTS.md` 承载。
