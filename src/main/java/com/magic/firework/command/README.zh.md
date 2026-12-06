# com.magic.firework.command

[English](README.md) | 中文

## Summary

`/magicfirework` 命令树：发射一份配方、发放物品、驱动可写库、导出 show，以及跑一次无头模拟。还包括命令树依赖的两个参数解析器。

## Configuration

没有配置字段。配方参数是资源 id 参数，因此客户端补全已安装的 id；数量与 tick 参数是普通整数。

## Semantics

- 每个需要玩家或运行中 runtime 的子命令，都以翻译后的消息失败并返回 0，而不是抛异常。
- 模拟子命令运行与实体相同的解释器，因此运维可以把轨迹和世界里看到的东西作比较。
- 库写入经过 `content.ContentLibrary`，它按作者计数条目；命令自身从不写文件。

## Extension Points

- 新的子命令是这里的一个 `Commands.literal` 分支，加上一个静态处理器；玩家可见文本写进 `command.magic-firework.*` 翻译键。

## Limitations

- 命令树在两侧都会注册，但每个处理器都需要服务端；客户端只拿到补全。
- 除了原版命令等级之外没有别的权限限制，因此服务器要自行授予它想要的等级。

## Model Experience

一个 Brigadier 树背后的静态处理器类；消息键是唯一的字符串，因此新消息是两种语言的 lang 条目，绝不写字面量。
