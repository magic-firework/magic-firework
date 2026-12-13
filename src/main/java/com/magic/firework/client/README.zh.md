# com.magic.firework.client

[English](README.md) | 中文

## Summary

服务端安全的客户端代码：决定某个 tick 上哪些烘焙点与闪光到期的回放游标，以及编辑器界面与服务端共享布局所共用的几个小工具。这里不导入任何 Minecraft 客户端类，因此会编进 common 源集。

## Configuration

没有配置字段。游标由宿主给出的 tick 驱动，点数预算来自 `config.FireworkLimits`。

## Semantics

- 游标只是记账：它回答什么到期，从不绘制，因此不需要渲染器就能测试。
- 错过每 tick 预算的点被丢弃并计数而不是排队，因为补播的粒子会破坏 show 的时序。
- 这个目录可能跑在专用服务端上，因此绝不能触碰客户端专属类。

## Extension Points

- 测试能驱动的新回放逻辑属于这里；需要渲染器的属于本包在客户端源集里的那一半。

## Limitations

- 包名与 `src/client/java` 共享：入口与界面在那里，这一半必须与它们保持无关。

## Model Experience

拆分包的服务端安全一半：agent 新增类之前要先确认自己在改哪个目录，因为这里的客户端导入会无法通过拆分编译。
