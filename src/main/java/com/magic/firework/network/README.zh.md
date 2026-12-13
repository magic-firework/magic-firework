# com.magic.firework.network

[English](README.md) | 中文

## Summary

命名通道上的配方定义与烘焙点云同步，以及编辑器发往服务端的两个调整数据包。只有种子、年龄与解析后的属性包传输，因此程序本身从不离开服务端，内容不一致最多改变粒子。

## Configuration

没有配置字段。每个数据包都以版本字节开头，读取侧在分配之前就按 `ContentLimits` 与 `FireworkLimits` 拒绝越界内容。

## Semantics

- 火箭的程序从不发送：客户端回放烘焙流并从同步来的属性读取轨迹，因此 datapack 不一致改不了行为，只能改粒子。
- 读取侧把缓冲区当作敌意输入：数量在分配列表之前就对照上限检查，因此伪造的数据包无法申请一个 G。
- 每条通道在每侧各注册一次：两个服务端接收器在 `FireworkNetworking.init` 里，配方与点云接收器在客户端入口里。

## Extension Points

- 新数据包是这里的读写方法各一个，加上客户端入口里的处理器；布局变化时同时升版本。
- 给现有数据包加字段会改变线布局，因此要在同一次改动里升版本字节。

## Limitations

- 1.20.1 没有自定义 payload 类型，因此这是携带 `FriendlyByteBuf` 的命名通道；版本不匹配会丢弃数据包而不是协商。
- 没有任何持久化：重连的客户端收到的是下一次爆发，而不是错过的那些。

## Model Experience

#### What an agent reads

一个类：通道注册、编解码方法，以及它们指名的客户端处理器。

#### What an agent must be told

两端必须一起改，而版本字节是唯一防止旧客户端误读新缓冲区的东西——字段一变就升它。

#### What the code already states

字段顺序与量化写在读写方法里；点云本身的布局由 `CloudProtocol` 拥有。
