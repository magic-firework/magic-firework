# com.magic.firework.client

[English](README.md) | 中文

## Summary

客户端入口。渲染器、HUD 叠加层、按键与界面都注册在 `onInitializeClient` 里，因为这四样东西只存在于物理客户端。专用服务端从不加载这个包。

## Configuration

目前没有配置字段。将来的客户端选项会在这里读取，并由同一次调用里注册的界面渲染出来。

## Semantics

- `onInitializeClient` 每次客户端启动只运行一次，时机在通用的 `onInitialize` 之后，且只在物理客户端上运行。
- `src/main` 不得从本包导入任何东西：`splitEnvironmentSourceSets()` 让通用源集的类路径上没有客户端类，因此这种导入根本无法编译。
- 必须在两侧都发生的工作留在通用源集的 `com.magic.firework` 里；本包调用它，而不是复制它。

## Extension Points

在 `onInitializeClient` 里加入渲染器、HUD 叠加层、按键或界面。触发游戏逻辑的按键调用通用代码，而不是在这里实现行为。

## Limitations

- 目前没有注册任何东西：客户端启动时没有本模组的渲染器、按键或界面。
- 这里任何可见的东西都由 `runClient` 加截图证明，而不是由一次绿色的构建证明。

## Model Experience

客户端入口只把工作转发到各个注册点，agent 需要的约束由它注册的渲染器与按键代码陈述，因此本包没有自己的 agent 上下文。
