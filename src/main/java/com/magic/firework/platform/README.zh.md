# com.magic.firework.platform

[English](README.md) | 中文

## Summary

每个运行中的服务器一个 runtime，以及它周围的接缝：内容解析、tick 账本、计划缓存、排期的世界效果、线格式，以及定位 runtime 的唯一全局引用。过去是静态字段的一切现在都挂在 runtime 上，因此停掉的世界不会留下它的 level。

## Configuration

没有自己的配置字段。tick 上限来自 `config.FireworkLimits`，内容或库变化时计划缓存会被清空。

## Semantics

- 重载可能在服务器启动前到达：它的快照先等待，由第一个 runtime 采纳；此后一次重载用一次写入交换快照并清空缓存。
- 账本按 runtime 而不是静态，因此两台服务器或两个测试永远不会偷走彼此的生成或点数额度。
- 排期效果存维度 id 而不是 level，维度卸载会丢掉它的条目；服务器停止会关闭 runtime，这才最终释放 level 引用。
- 不带抖动或粗细的 show 与种子无关，因此缓存以种子 0 为键，一次烘焙服务每次爆发。

## Extension Points

- 新的每 tick 上限是 `TickLedger` 里由 runtime 的 tick 重置的计数器；新的线字段是 `CloudProtocol` 的改动加上客户端读取端。
- 新的世界效果通过 `ScheduledEffects` 排期，而不是由自己的监听器逐 tick 推进。

## Limitations

- `RuntimeRegistry` 有意是以运行中服务器为键的全局映射，因为资源重载没有别的办法找到它；除此之外任何东西都不得静态持有服务器引用。
- 计划缓存只在内存里、按 runtime 存在；重启后重新烘焙。

## Model Experience

#### What an agent reads

围绕一个 runtime 的十一个类：内容、定义、账本、缓存、排期器、协议与重载适配器。

#### What an agent must be told

归属规则就是整个设计：只能通过 runtime 拥有的东西触及 `ServerLevel`，因此停掉世界时会一次释放全部。

#### What the code already states

协议的量化与账本的记账写在实现处；runtime 的生命周期在 `docs/architecture.md` 里。
