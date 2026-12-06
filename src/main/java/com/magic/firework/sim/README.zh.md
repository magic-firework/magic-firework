# com.magic.firework.sim

[English](README.md) | 中文

## Summary

在没有世界的情况下运行程序：与实体相同的解释器、相同的飞行步进，没有数据包也没有粒子。它是数据层的验收测试，也是运维在任何点火之前查看一份配方表现如何的命令。

## Configuration

没有配置字段。调用方给出配方、要运行的 tick 预算、发射原点与方向。

## Semantics

- 结果携带存活的 tick 数、爆发与子节点计数、最高点与采样列表，因此命令不需要渲染器就能打印轨迹。
- 因为它与实体共享解释器和 `physics.FlightStep`，两者出现差异说明宿主有缺陷，而不是模拟有问题。
- 除了记录的采样之外，这里每 tick 不额外分配；采样间隔由调用方决定。

## Extension Points

- 轨迹里新的可观测量就是结果记录上新加一个字段，再加循环里的一行。

## Limitations

- 没有碰撞、没有其他实体、也不加载区块：模拟的火箭会穿过地形。
- 效果只被计数，不被播放；世界侧的结果取决于宿主怎么处理它们。

## Model Experience

#### What an agent reads

一个类，外加结果记录与采样记录。

#### What an agent must be told

本包的价值在于它绝不能导入 `Entity` 或 `Level`；导入任何一个都会毁掉唯一能在无服务器的情况下跑真实配方的测试。

#### What the code already states

结果字段本身就说明了轨迹打印什么，因此命令与验收测试不需要第二份描述。
