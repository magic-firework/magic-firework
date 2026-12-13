# com.magic.firework.client

[English](README.md) | 中文

## Summary

客户端入口：实体渲染器、火花粒子工厂、编辑器界面、两个服务端到客户端的数据包接收器与两个客户端 tick 钩子都注册在 `onInitializeClient` 里，因为它们各自都需要物理客户端。专用服务端从不加载这个包。

## Configuration

没有配置字段。客户端不读自己的文件；它播放什么由服务端同步的配方定义与烘焙点云决定。

## Semantics

- `onInitializeClient` 每次客户端启动只运行一次，时机在通用的 `onInitialize` 之后，且只在物理客户端上运行。
- 两个接收器在网络线程上解码配方定义与点云，然后交给客户端线程；来自其他协议版本的数据包在分配内存之前就被丢弃。
- `ClientProfiles` 与 `CloudPlayer` 各由一个 `END_CLIENT_TICK` 钩子推进，因此播放由客户端时钟驱动，而不是由数据包的到达时间驱动。
- `src/main` 不得从本包导入任何东西：`splitEnvironmentSourceSets()` 让通用源集的类路径上没有客户端类，因此这种导入根本无法编译。
- 必须在两侧都发生的工作留在通用源集的 `com.magic.firework` 里；本包调用它，而不是复制它。

## Extension Points

在 `onInitializeClient` 里加入渲染器、粒子工厂、数据包接收器或 tick 钩子。触发游戏逻辑的按键或 HUD 叠加层调用通用代码，而不是在这里实现行为。

## Limitations

- 目前还没有按键或 HUD 叠加层：编辑器从它的方块打开，一切可见内容都来自火箭或点云。
- 这里任何可见的东西都由 `runClient` 加截图证明，而不是由一次绿色的构建证明。

## Model Experience

客户端入口只把工作转发到各个注册点，agent 需要的约束由它注册的渲染器、界面与粒子代码陈述，因此本包没有自己的 agent 上下文。
