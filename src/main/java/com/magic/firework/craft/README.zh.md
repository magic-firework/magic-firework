# com.magic.firework.craft

[English](README.md) | 中文

## Summary

蓝图：冻结进物品数据的配方。写蓝图时一次性给整棵火箭树定价，并把账单存在配方旁边，因此 datapack 改动不会改已有蓝图的价钱，合成时再按那张冻结的账单核对每种材料。

## Configuration

没有配置字段。蓝图的标签保存格式版本、来源火箭标签与冻结的账单列表；账单由属性与 `FireworkLimits` 的取值算出，从不来自表。

## Semantics

- 带 `source` 的蓝图就是已写好的；写入配方只接受空白蓝图，因此写好的蓝图永远不能再改。
- 账单条目存物品 id 与数量，因此不开游戏也能读懂账单；物品只在合成时解析与校验。
- 嵌套火箭在自己的成本之上再加子节点的成本，且账单里每个数字都是夹过的属性或上限常量。
- 账单是快照：datapack 改动不会给已写好的蓝图重新定价。

## Extension Points

- 新的材料规则是 `FormulaCost` 里的一个分支；新的读取方式是 `BlueprintData` 上的一个方法。

## Limitations

- 材料物品已不存在的账单无法合成，且是在合成时失败而不是载入时。
- 格式版本是校验而不是迁移：未来版本会被拒绝，而不是升级。

## Model Experience

#### What an agent reads

四个类：账单记录、产出它的算式、蓝图标签读取器与账单核对。

#### What an agent must be told

账单是有意冻结的；改成合成时重算，会静默地给世界里每张已有蓝图重新定价。

#### What the code already states

标签布局在 `BlueprintData` 的 Javadoc 里，使用它的物品与配方胶水在 `item` 与 `recipe` 里。
