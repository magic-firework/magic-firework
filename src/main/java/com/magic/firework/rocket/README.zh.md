# com.magic.firework.rocket

[English](README.md) | 中文

## Summary

一枚火箭的数据形态：它运行的配方、它的单实例 overlay，以及 spawn op 可以按槽位指名的子火箭。物品标签可以被伪造，因此保存与载入都受同一个嵌套上限约束，加载器到上限就停下，而不是信任标签。

## Configuration

没有配置字段。物品携带的标签就是全部输入，`FireworkLimits.MAX_NESTING_NODES` 限定它能有多深。

## Semantics

- 槽位指物品自己子列表中的一个位置，因此物品决定出现什么，datapack 决定何时出现。
- 载入是限量而不是校验：超过上限的树被截到上限而不是被拒绝，因此伪造的堆叠无法让加载器走得更深。
- 同一份 spec 既存在物品里、也随实体整个生命期保留、还写进蓝图，因此一个类型要满足三种读者。

## Extension Points

- 新的单实例字段属于 overlay，也就是一个 `AttributeBag`；树形状的改动属于这里与 `docs/content-format.md`。

## Limitations

- spec 无法指名未安装的配方；发射时解析到 id 后直接拒绝，不会替换成默认值。
- 标签格式没有版本字段，因此形状改动需要读取器同时接受两种形式。

## Model Experience

#### What an agent reads

一个类：记录、它的保存、它的限量载入，以及槽位访问器。

#### What an agent must be told

上限就是安全边界——物品 NBT 来自任何人——因此不计数就递归的载入路径是缺陷，不是捷径。

#### What the code already states

标签形状在类的 Javadoc 里；写它的物品辅助方法在 `item` 里。
