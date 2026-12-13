# com.magic.firework.item

[English](README.md) | 中文

## Summary

两个物品与它们背后的标签读取器：可发射的烟花携带嵌套火箭树，蓝图携带写好的配方，而一个辅助类是这两类标签唯一的读写点。

## Configuration

没有配置字段。两个物品都通过 `FireworkDataHelper` 与 `BlueprintDataHelper` 读写标签；其他包不碰原始键名。

## Semantics

- 放置烟花会消耗一个并发射标签描述的火箭；tooltip 列出子节点树，因此 `spawn` op 里的槽位下标是可读的。
- 蓝图在写入配方把它与烟花配对前是空白的，写好之后不再被编辑。
- 所有显示的字符串都是翻译键；数值或 id 作为参数传入。

## Extension Points

- 新物品是这里的一个类加上 `registry.ModRegistries` 里的一条；新的标签字段属于辅助类，而不是两处调用点。

## Limitations

- tooltip 会截断很深的子节点树，因为物品 tooltip 没有滚动。
- 新版本写的标签会被防御性读取，但不会迁移。

## Model Experience

两个物品类与两个标签辅助类；标签布局就是契约，它产出的树的限量读取由 `rocket.RocketSpec` 拥有。
