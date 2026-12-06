# com.magic.firework.block

[English](README.md) | 中文

## Summary

本模组注册的唯一方块：烟花合成台。它打开方块实体背后的编辑器，并在被破坏时掉出其中内容。

## Configuration

没有配置字段。方块的属性——硬度、材质、它创建的方块实体——在注册 id 旁边一次声明。

## Semantics

- 右键在服务端侧打开编辑器，因此客户端看到的菜单与服务端改动的容器是同一个实例。
- 破坏方块时，在方块实体释放之后掉出其中持有的烟花，因此不会有物品被复制或丢失。

## Extension Points

- 第二个方块就是这里的另一个类，它的 id 在 `registry.ModRegistries` 注册，它的方块实体在 `blockentity`。

## Limitations

- 方块本身没有状态；可编辑的一切都在方块实体里。
- 方块实体不参与 tick，因此这里没有任何每 tick 的开销。

## Model Experience

单个面向 Minecraft 的方块，行为是三个覆写；agent 需要的契约是 `AGENTS.md` 里的注册规则，以及它打开的 `screen` 里的编辑器。
