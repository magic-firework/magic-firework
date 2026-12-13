# com.magic.firework.client.particle

[English](README.md) | 中文

## Summary

本模组拥有的唯一粒子：原版烟花粒子的可配置副本，因为原版类是包私有，而烘焙出的 show 必须在创建之后设置颜色、淡出、寿命、拖尾与闪烁。

## Configuration

没有配置字段。粒子由烘焙点的位置与速度创建，`CloudPlayer` 在第一次 tick 之前设置它的颜色、拖尾与闪烁。

## Semantics

- 每个点创建一个粒子，之后粒子自己 tick；这里不会再读 show。
- 它的 provider 只在客户端注册，common 侧只负责命名类型。

## Extension Points

- 新粒子是 `registry.ModParticles` 里的一个类型，加上这里的 provider 与类。

## Limitations

- 仅客户端：`src/main` 里任何东西都不得引用这个类。
- 错过 tick 的粒子被丢弃，因此卡顿之后效果不会被补播。

## Model Experience

一个粒子类加上它内嵌的 provider；类型本身在 common 侧声明，因此 agent 要么两半都改，要么都不改。
