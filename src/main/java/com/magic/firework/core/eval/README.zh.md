# com.magic.firework.core.eval

[English](README.md) | 中文

## Summary

把作者写出的 show 烘焙成点流：一个循环走过每个 stamp，stamp 或爆发一次或沿路径行进，形态树在 meter 之下惰性展开。结果对 show、种子与预算确定，因此服务端与无头测试烘焙出相同的点。

## Configuration

没有配置字段。调用方提供 `Budget` 与 `Seed`；结果的大小由这两者和 show 决定。

## Semantics

- 带 `Spark` 的 stamp 变成由原版客户端 tick 推进的点；不带 `Spark` 的 stamp 变成在烘焙位置上的静态点团。
- 每个点都带 tick 偏移，因此客户端用一个游标就能回放整个 show，运行时不需要任何子树。
- 循环是惰性展开的：重复次数由 meter 限制，而不是由作者写了多少决定。
- plan 同时携带非视觉事件，所以一次烘焙既喂粒子，也喂世界效果。

## Extension Points

- 新的摆位或笔触规则属于 `Stamp` 或 `Spark`；新的曲线属于 `core.path`。
- 新的非视觉效果是新的 `EventSpec` 种类，由平台层决定怎么播放。

## Limitations

- 这里没有活子树：需要根据世界现况做决定的 show 无法表达，这是有意为之。
- 烘焙流是按次爆发的；两次爆发之间图形需要变化的 show 会重新烘焙，除非计划缓存命中。

## Model Experience

#### What an agent reads

`Evaluate`、`Plan` 与 `FrameStream`，约三百行，加上它们产出的点记录。

#### What an agent must be told

烘焙是纯函数：不得读取 level、服务器或配置，而 `(show, seed, budget)` 上的确定性正是 `FireworkSimulator` 与实体共享同一结果的原因。

#### What the code already states

量化与帧布局在 `FrameStream` 的记录里；预算算术在 `core.Meter` 里。
