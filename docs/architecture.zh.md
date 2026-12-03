# architecture.zh.md

[English](architecture.md) | 中文

本页拥有模块分层、依赖方向、接缝，以及一次服务器运行拥有什么。格式语义归 [content-format.md](content-format.zh.md)。

## 分层

| 层 | 包 | 职责 |
|---|---|---|
| 模型 | `core`、`attribute` | 几何、预算、带种子的随机、show 模型与其求值、属性包 |
| 内容 | `content` | JSON 与 NBT 编解码、资源加载、不可变的 `ContentSnapshot` 与 `ContentLibrary` |
| 执行 | `program`、`physics`、`effect`、`sim` | op 语言与解释器、飞行步进、光、轨迹、声音、无头模拟 |
| 组合 | `rocket`、`craft`、`item`、`recipe`、`registry` | 物品标签树、蓝图与其账单、配方、定义表、注册胶水 |
| 服务器运行时 | `platform`、`entity`、`network`、`command`、`config` | 一服务器一个 runtime、tick 预算、show 服务与计划缓存、火箭实体与其持久化、通道、命令、上限 |
| 客户端 | `client`、`screen`、`src/client/java` | 编辑器菜单与步骤、回放游标、点云播放、渲染器 |

## 依赖方向

`core` 与 `attribute` 是底层：它们不导入模组内其他包，也不导入任何 Minecraft 类，因此纯 JVM 测试就能驱动。

执行层与组合层叠在模型之上，且从不导入 `platform`、`entity` 或 `network`；`platform` 组合内容、定义、效果与线格式，并且是唯一持有 `MinecraftServer` 的层。

`entity`、`item`、`recipe`、`network`、`registry`、`screen` 是面向 Minecraft 的胶水：它们可以向 `platform` 要当前 runtime，但预算、缓存与持久化留在拥有它们的层。`src/client/java` 只由客户端加载；`src/main/java` 中的服务端代码从不导入它，客户端代码也从不执行程序。

## 接缝

| 接缝 | 隔离了什么 | 由谁钉住 |
|---|---|---|
| `RuntimeRegistry` | 对当前服务器 runtime 的唯一全局引用 | GameTest 的服务器启动与停止 |
| `InterpreterContext` 与 `ProgramLookup` | 不依赖世界或服务器的 op 执行 | `InterpreterTest`、`FireworkSimulatorTest` |
| `ContentService` 及其重载监听 | runtime 尚不存在时到达的重载 | `ContentServiceTest`、`DataPackTest` |
| `CloudProtocol` | 线格式，含读侧数量上限 | `CloudProtocolReadLimitTest`、`CloudProtocolTest` |
| `CloudCursor` | 不依赖渲染器的客户端回放计时 | `CloudCursorTest` |

## 运行时生命周期

一台服务器创建一个 `FireworkRuntime`，它拥有内容、定义、tick 账本、计划效果、光源与计划缓存；`RuntimeRegistry` 只负责找到它。

重载可能在服务器启动前到达：其结果先在 pending 快照里等待，由第一个 runtime 采纳，此后一次重载交换不可变快照并清空计划缓存。

每个 tick 依次重置账本、推进计划效果、老化光源，顺序固定。

维度卸载丢掉该维度排队的计划效果与光源记录；服务器停止关闭 runtime，释放光源与待播声音持有的 level 引用。

光源账本按维度持久化，启动时只清理仍是光源方块的方块。

## 扩展点

| 改动 | 先读 |
|---|---|
| 新增一个 op | [program/Op](../src/main/java/com/magic/firework/program/Op.java)、[program/ProgramParser](../src/main/java/com/magic/firework/program/ProgramParser.java)、[program/Interpreter](../src/main/java/com/magic/firework/program/Interpreter.java)、[content-format.zh.md](content-format.zh.md)、`ProgramParserTest`、`InterpreterTest` |
| 新增一种内容 | [content/ContentLoader](../src/main/java/com/magic/firework/content/ContentLoader.java)、[content/ContentSnapshot](../src/main/java/com/magic/firework/content/ContentSnapshot.java)、[registry/Definitions](../src/main/java/com/magic/firework/registry/Definitions.java)、`SchemaParityTest`、[scripts/validate_content.py](../scripts/validate_content.py)、[content-format.zh.md](content-format.zh.md) |
| 新增一个数据包 | [network/FireworkNetworking](../src/main/java/com/magic/firework/network/FireworkNetworking.java)、[platform/CloudProtocol](../src/main/java/com/magic/firework/platform/CloudProtocol.java)、协议版本字节、`CloudProtocolReadLimitTest`、`src/client/java` 的回放代码 |
