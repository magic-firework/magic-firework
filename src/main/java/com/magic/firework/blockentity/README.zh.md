# com.magic.firework.blockentity

[English](README.md) | 中文

## Summary

烟花合成台的存储：一个槽位放正在编辑的烟花，以及在编辑器改动数值时消耗或退还材料的操作。

## Configuration

没有配置字段。行为就是 `screen.FireworkEditorMenu` 里的编辑器契约，本方块实体为它提供支撑。

## Semantics

- 菜单通过这个类改动堆叠，因此物品与菜单对当前配方的理解永远不会不一致。
- 消耗材料会从玩家背包移除、退还会放回，且都在一次调用里完成，因此被拒绝的改动不留下半截编辑。

## Extension Points

- 新的可编辑属性是编辑器菜单改动处理里的一个分支；这个类保持存储与材料账本的角色。

## Limitations

- 只有一个槽位：同一张台子上放两个烟花无法表达。
- 除方块自身存档之外没有持久化，因此漏斗或破坏方块是内容离开的唯一方式。

## Model Experience

一个单槽位方块实体；它执行的规则属于编辑器，因此 agent 应该读 `screen.FireworkEditorMenu` 而不是这里的覆写。
