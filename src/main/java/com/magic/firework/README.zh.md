# com.magic.firework

[English](README.md) | 中文

## Summary

模组入口，也是其他每个包所依赖的定义所在。它持有 mod id、logger，以及把路径变成 registry id 的那一个辅助方法，调用方因此从不需要自己构造 `ResourceLocation`。服务端可见的一切都从这里开始。

## Configuration

目前没有任何配置字段。将来的配置文件会在 `onInitialize` 里加载，字段在本节以「字段、默认值、含义」的表格记录。

## Semantics

- `onInitialize` 只运行一次，时机是游戏到达可加载模组的状态，物理客户端与专用服务端都会跑。从 tick 处理器或按世界构造的对象里注册会重复注册或抛异常。
- `id(path)` 加上模组命名空间，并且是唯一构造 `ResourceLocation` 的地方；那一行上的 Checkstyle 豁免说明了这一点。
- registry id 一旦发布就是永久的：改名会让既有世界丢失或重复对象，所以改名属于带数据修复的迁移，不是重构。
- `src/main` 在没有客户端类的情况下也能编译，因此这里的 `net.minecraft.client.*` 导入是编译错误，而不是风格问题。

## Extension Points

新的方块、物品、方块实体、声音与事件都在 `onInitialize` 里注册。只有客户端才能使用的内容属于客户端源集的 `com.magic.firework.client`。

## Limitations

- 目前没有注册任何内容：创造模式菜单里看不到本模组的物品。
- 玩家可见的字符串需要在 `assets/magic-firework/lang/en_us.json` 里有一个键，并与使用它的代码同一次提交。

## Model Experience

#### What an agent reads

`ModInitializer` 契约、`MOD_ID`、`LOGGER` 与 `id()` 辅助方法——一个类，连注释大约三十行。

#### What an agent must be told

注册只发生一次，位置是模组初始化；这个类在客户端与专用服务端上都会加载，因此任何碰到客户端类的逻辑都属于客户端源集，而 registry id 不经迁移不得改名。

#### What the code already states

logger 名称、命名空间字符串与 `id()` 签名是三行代码；README 不复述它们，而比本包活得更久的注册规则由 `AGENTS.md` 承载。
