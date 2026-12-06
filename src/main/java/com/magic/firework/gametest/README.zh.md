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

- 新的冒烟检查是这个类里新的 `@GameTest` 方法；它不属于 `./gradlew build`，因此必须值回运行时间。

## Limitations

- 它需要下载 Minecraft，因此 CI 不跑它；没有它构建依然绿，这个测试是证据而不是门禁。
- GameTest 看不到客户端，因此这里没有任何东西证明渲染器或 HUD。

## Model Experience

一个测试类；运行命令写在 `AGENTS.md` 里，不进 CI 的理由是它会下载游戏。
