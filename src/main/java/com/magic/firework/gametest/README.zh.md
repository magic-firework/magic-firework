# com.magic.firework.gametest

[English](README.md) | 中文

## Summary

在真实服务器世界里证明 runtime 的 GameTest：光方块确实被放置并移除，维度卸载会同时丢掉活着的方块与排队的效果。

## Configuration

没有配置字段。`./gradlew runGameTest` 启动专用服务端、载入测试用的结构并运行一次。

## Semantics

- 测试断言的是世界状态而不是 mock：它是唯一检查维度消失时 runtime 是否释放 level 引用的地方。
- 它跑在专用服务端上，因此 common 代码里任何只在客户端成立的假设都会在这里失败。

## Extension Points

- 新的冒烟检查是这个类里新的 `@GameTest` 方法；`./gradlew build` 会在 `check` 里运行它，因此它必须快到值得每次构建都跑。

## Limitations

- 它启动专用服务端并需要游戏文件，因此要花构建时间，冷缓存还需要一次下载；`./gradlew runGameTest` 可以单独运行它。
- GameTest 看不到客户端，因此这里没有任何东西证明渲染器或 HUD。

## Model Experience

一个测试类；`./gradlew build` 在 `check` 里运行它，`./gradlew runGameTest` 单独运行它，而看不到客户端就是全部局限。
