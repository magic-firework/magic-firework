# com.magic.firework.registry

[English](README.md) | 中文

## Summary

注册与定义表：本模组拥有的方块、方块实体、实体类型、物品、菜单类型与粒子类型，以及把 `fireworks/*.json` 变成不可变配方表的加载器。

## Configuration

没有配置字段。每个 id 都通过 `MagicFirework.id()` 构造，并在模组初始化时注册一次；内容目录是 `data/<namespace>/fireworks/`。

## Semantics

- 注册只在模组初始化时发生一次；同一 id 的第二次注册在载入时抛错，而不是替换第一个。
- 定义表不可变：一次重载构建新映射并整体交换，因此飞行中的火箭保持它发射时的配方。
- 读不出或解析不了的文件带着 id 记入日志后被丢弃；表的其余部分照常安装。

## Extension Points

- 新的注册对象是这里的一个字段加上它的类；新的定义字段要改 `DefinitionLoader` 与 `docs/content-format.md`。

## Limitations

- registry id 一旦发布就是永久的：玩家存档引用它，因此改名需要 data fixer。
- 粒子类型在这里声明，但只有客户端能创建它们的 provider；common 侧命名，客户端注册工厂。

## Model Experience

两类文件：静态注册字段与纯加载器。id 是比任何重构都活得久的部分，因此 agent 动它之前要读 `AGENTS.md`。
