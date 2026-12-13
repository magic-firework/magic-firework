# com.magic.firework.physics

[English](README.md) | 中文

## Summary

实体与无头模拟器共享的唯一一段运动，因此模拟出的测试描述的正是游戏。每个 tick 先沿飞行线减速，再套用速度上限。

## Configuration

没有配置字段。刹车是 `FireworkLimits.DECELERATION`，上限是 `FireworkLimits.maxSpeed()`，两者都通过 `config` 调整。

## Semantics

- 刹车是沿飞行线的一个力，因此垂直发射与斜射以相同方式减速。
- 速度降到零后在剩余飞行时间里保持为零；没有任何东西让火箭掉头。
- 上限在刹车之后套用，因此发射速度或伪造的速度连一个 tick 都越不过去。

## Extension Points

- 运动的改动只属于这个类，因为两个宿主都读它，第二份拷贝必然漂移。

## Limitations

- 这里没有重力、阻力或碰撞：撞到方块结束等待由宿主处理，不在这里。

## Model Experience

#### What an agent reads

一个类，两个静态方法。

#### What an agent must be told

两个宿主必须调用同一个方法；测试里另写一份刹车，会在游戏行为不同时照样通过。

#### What the code already states

单位——每 tick 方块数、每 tick 的增量——写在这两个方法上。
