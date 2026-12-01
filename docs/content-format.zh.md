# content-format.zh.md

[English](content-format.md) | 中文

本页是程序语言的语义契约。`src/main/resources/schemas` 里的 JSON Schema 仍是结构契约：它们说明有哪些键、哪些范围合法，而本页说明这些键*做什么*。两者冲突时，形状以 schema 为准，含义以本页为准并必须修好本页。

## Profile

一个烟花 profile 是 `data/<namespace>/fireworks/<name>.json`：

```json
{
  "attributes": { "flight.speed": 1.2, "flight.ticks": 45, "show": "magic-firework:ring12" },
  "program": [
    { "op": "launch" },
    { "op": "wait" },
    { "op": "burst" }
  ]
}
```

`attributes` 保存 profile 的默认值；物品的 overlay 可以按物品栏逐格覆盖它们。程序是一个扁平、有序的 op 列表，从火箭被创建的那一 tick 开始，列表结束即火箭结束。

解释器执行的每个 op 都在下表里。表外的 op 名在解析期被拒绝，而不是被忽略，因此拼写错误不会变成静默的空操作。

## Ops

| op | 含义 |
|---|---|
| `launch` | 设置速度。`speed` 是每 tick 的格数；`flight.direction.*` 决定飞行线。 |
| `wait` | 消耗时间。没有 `ticks` 时消耗火箭的飞行时间 `flight.ticks`；有 `ticks: n` 时恰好消耗 `n` tick（1..400）。 |
| `burst` | 烘焙并播放当前 profile 的 `show`。 |
| `spawn` | 生成子火箭：`profile`（带 `count` 与 `delay`），或 `children`（物品槽位下标），二者只取其一。 |
| `call` | 原地运行另一个 profile 的程序。 |
| `sound` | 播放一次声音：`id`，可选 `volume` 与 `pitch`。 |
| `light` | 在 `ticks`（0..400）内放置一个临时光源。 |
| `end` | 提前结束程序。 |

按 `children` 生成时，下标指向发射物品的嵌套树：第 `n` 个槽位就是该物品子列表的第 `n` 项，物品没有填的槽位不生成任何东西。`count` 只用于 `profile` 形式，并在解析期展开，因此解释器看到的是一张扁平的具体子火箭列表。

## 飞行与时间

飞行是一条直线。`launch` 设置速度，运行时沿同一条线每 tick 减速 `0.08` 格，于是火箭爬升、停住并悬停在 `wait` 结束为止。因此发射速度就是高度，约为 `v² / 0.16` 格。

方向只来自属性，从不来自 op：`flight.direction.yaw` 与 `flight.direction.pitch` 以发射者为基准度量。两者都为 0 是垂直上升。撞到方块会结束当前 `wait`，所以撞击会就地爆发。

## Show 与闪烁

`show` 指向一个已安装的 show id，或携带一份内联 show 文档。一次爆发把点烘焙一次，并在发送时应用逐发属性（`show.color`、`show.size`、`show.yaw`、`show.pitch`）。

`flicker: true` 是属性，不是 op：该火箭的每次爆发都像设置了 Flicker 的原版烟花之星那样闪烁。物品可以把它作为 overlay 携带，而不改内容。

## 上限

结构边界在 schema 与 `ContentLimits` 里；服务器策略（生成预算、等待长度、每 tick 点数）在 `FireworkLimits` 里。任何属性都不能抬高这两者。超出上限的数据包在加载时被拒绝，并带着它的 id 记一条日志；重载丢掉该文件，而不是保留上一个版本。结构边界与 schema 由 `SchemaParityTest` 对齐。
