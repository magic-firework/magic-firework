# com.magic.firework.core.show

[English](README.md) | 中文

## Summary

作者写出的画面：show 是一个调色板加一串扁平的 stamp，每个 stamp 在某个 tick 放置一个 form，并可以把每个点变成原版烟花粒子。这里不知道世界、数据包或配置，因此 show 能手写、能从 datapack 载入、也能被测试烘焙。

## Configuration

没有配置字段。stamp 自带时序、摆放、颜色、大小与可选的 spark；show 拥有颜色索引所指向的调色板。

## Semantics

- show 没有树：每个 stamp 相互独立，因此烘焙是一个循环，客户端也不需要嵌套状态。
- stamp 的时长以爆发后的 tick 计；`Spark` 决定点按原版物理飞出去，还是原地不动。
- 颜色索引指向 show 自己的调色板，因此重新配色不需要改写每个 stamp。
- `EventSpec` 相对 stamp 的起始 tick 排期，这就是一次烘焙也能驱动声音与光的原因。

## Extension Points

- 新的摆放方式是新的 `Form`；点的新飞行方式是 `Spark` 的字段。
- 新的世界效果是新的 `EventSpec` 种类，由 `platform` 决定怎么播放。

## Limitations

- stamp 不能依赖前一个 stamp 的结果：模型在 stamp 之间没有数据流，这是设计决定。
- 只有调色板可以共享；必须一起运动的两个 stamp 要写成一个 form。

## Model Experience

#### What an agent reads

四个记录——`Show`、`Stamp`、`Spark`、`EventSpec`——以及它们之间的调色板约定。

#### What an agent must be told

这些记录就是 datapack、物品 tag 与库共同解码出的格式，因此在这里加字段等于改格式，需要在同一次改动里更新 `docs/content-format.md` 与 schema。

#### What the code already states

字段名与单位写在记录上；面向读者的含义在 `docs/content-format.md` 里。
