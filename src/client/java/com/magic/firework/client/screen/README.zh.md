# com.magic.firework.client.screen

[English](README.md) | 中文

## Summary

烟花编辑器的绘制一半：界面、它的装饰、方向预览，以及读取另一半所定义布局的渲染器。

## Configuration

没有配置字段。控件位置来自主源集里 `com.magic.firework.client.screen` 的布局常量。

## Semantics

- 界面向服务端菜单发送改动并渲染返回的结果；它从不自己编辑堆叠。
- 这里没有任何持久化，界面关闭后也不持有 level 引用。

## Extension Points

- 新界面在客户端入口里用 `MenuScreens.register` 注册，并从布局包读取几何。

## Limitations

- 仅客户端：它对话的容器在 `com.magic.firework.screen` 里，运行在服务端。
- 布局不在运行时重算，因此调整窗口大小不会重排编辑器。

## Model Experience

拆分包的绘制一半；加控件的 agent 在本地目录改绘制，在主源集同名目录改几何。
