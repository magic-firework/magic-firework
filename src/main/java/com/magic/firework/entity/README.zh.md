# com.magic.firework.entity

[English](README.md) | 中文

## Summary

火箭实体，拆成两半：`MagicFireworkEntity` 是负责移动与存档的 Minecraft 适配层，`RocketBrain` 是没有世界的程序侧，因此程序行为不需要服务器就能测试。

## Configuration

没有配置字段。火箭的属性来自 `rocket.RocketSpec` 与配方默认值，在发射时解析一次。

## Semantics

- 脑拥有调用栈、延迟子节点与飞行方向；实体只执行效果、把脑的状态搬进世界并保存。
- 重载不会改变飞行中的火箭：它解析后的属性与 spec 终生固定。
- 发射时解析配方，解析不到就拒绝，而不是替换成默认值，因此火箭从不是一枚悄悄变了的烟花。

## Extension Points

- 新的 op 效果在实体里执行；任何决定「何时」的东西属于 `program`。新的持久化字段要同时加进实体的存档与脑的状态。

## Limitations

- 实体不是唯一宿主：模拟器运行同一个脑，因此加在这里的行为只存在于游戏里。
- 等待中途存档之所以精确，是因为等待存的是绝对年龄；换成倒计数字段会在重载时丢 tick。

## Model Experience

两个文件是有意的拆分：脑是 agent 能写测试的地方，实体是所有 Minecraft 类型所在的地方。
