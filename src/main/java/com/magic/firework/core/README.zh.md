# com.magic.firework.core

[English](README.md) | 中文

## Summary

mod 的最底层：向量、刚体变换、id、带种子的随机、预算与两张上限表。这里不导入模组内其他包，也不导入任何 Minecraft 类型，因此纯 JVM 测试就能驱动全部，上层各层共享同一份实现。

## Configuration

没有配置字段。真正的契约是两张上限表：`ContentLimits` 固定数据格式允许的东西，`FireworkLimits` 承载配置文件可调的服务器策略。

## Semantics

- `Seed` 是拥有的，不是全局的：节点由基础种子与自己在树中的路径派生各自的流，因此增删兄弟节点不会挪动任何人的噪声。
- `Meter` 传给真正消耗的那次调用，因为静态计数器会让一个 show 借用另一个 show 的额度。
- `PointBudget` 只由客户端 tick 写入；错过自己 tick 的申请被丢弃并计数，而不是排队。
- `Id` 解析 `namespace:path` 而不导入 `ResourceLocation`，因此模型不带游戏也能编译；平台层在边界处转换。
- `Vec3` 与 `Transform` 不可变，且变换以矩阵而非欧拉角复合，因此嵌套不会漂移。

## Extension Points

- 新的硬上限是 `ContentLimits` 里的常量；新的可调上限是 `FireworkLimits` 里带 setter 的字段，再加上真正执行它的那处读取。
- 一个新的值类型只有在既不依赖游戏、也不依赖模组内其他包时才属于这里。

## Limitations

- 不导入 Minecraft 靠的是自觉而不是检查：这里出现一个游戏类型，就会把整个模型拖到客户端 classpath 上。
- 这里不拥有 NBT 值的同一性；需要往返的数值必须经过 `content.NbtTree`。

## Model Experience

#### What an agent reads

九个小组件，每个都是值类型、计数器或表；它们的 Javadoc 说明了单位、取值范围与所处的一侧。

#### What an agent must be told

每次求值都以参数接收自己的 `Budget` 与 `Seed`，因此在这里新增的字段会被 JVM 内所有世界共享——本包要保持没有可变静态状态。

#### What the code already states

算式与取值范围在各自类的 Javadoc 里，本 README 不复述。
