# com.magic.firework.effect

[English](README.md) | 中文

## Summary

烘焙出的 show 面向世界的效果：临时光、shape 上色的调色板、事件指名的声音，以及客户端的上升轨迹。每一项都是关于位置与时间的决定，因此放置与过期逻辑和它写入的 level 分开了。

## Configuration

没有配置字段。放光遵循 `FireworkLimits.allowLightBlocks()` 与格式允许的 0..400 tick 界；调色板跟随 show。

## Semantics

- 光只触碰空气，因此该 op 不会破坏地形；每次放置都镜像进随存档保存的账本，因此崩溃也不会留下光。
- 账本按维度为键并保存过期 tick，启动时只移除仍是光方块的方块。
- 轨迹完全由同步来的属性派生，因此不花数据包，也不会与服务器对配方的理解不一致。
- 调色板把粒子选项的创建挡在形状代码之外，因此形状永远不需要知道粒子类型。

## Extension Points

- 新的世界效果是这里的一个类加上平台排期器里的一个分支；新的配色规则是 `Palette` 的改动。

## Limitations

- 光是方块放置而不是光源：未加载的区块无法被点亮。
- 轨迹是客户端侧的外观效果；它不保存也不发送。

## Model Experience

#### What an agent reads

六个小类，其中 `LightSources` 与 `LightSurface` 分开，使放置与过期能在没有服务器的情况下测试。

#### What an agent must be told

这里任何需要 level 的东西都放到 surface 接口背后；否则就是一个只有运行中的服务器才能测试的类。

#### What the code already states

光账本的磁盘形状与调色板的输入在那些类里；触发它们的 op 在 `program` 里。
