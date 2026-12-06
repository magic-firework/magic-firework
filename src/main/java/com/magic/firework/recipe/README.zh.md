# com.magic.firework.recipe

[English](README.md) | 中文

## Summary

两个蓝图配方及其序列化器：写入把账单冻结到空白蓝图上，合成再付掉这张账单，把写好的纸变成它所描述的烟花。

## Configuration

没有配置字段。两个配方都从蓝图自身的 NBT 读取材料，因此 datapack 无法事后改变价钱。

## Semantics

- 只有空白蓝图匹配写入配方，只有已写好的匹配合成配方，因此写好的蓝图永远不会被编辑。
- 合成在消耗任何东西之前核对整张冻结账单，因此部分匹配什么也不做。
- 两个都是数据驱动配方，在模组初始化时注册一次。

## Extension Points

- 新配方是这里的一个类加上 `ModRecipes` 里的一条序列化器；账单算术属于 `craft.FormulaCost`。

## Limitations

- 除了蓝图模型定义的这两个之外，没有其他有形状或无形状的变体。
- 材料已不再注册的配方无法匹配，并把它报告为不能合成而不是错误。

## Model Experience

建立在 `craft.BlueprintData` 之上的三个小类；账单只被读取、从不重算，因此改价钱的 agent 应该读 `craft.FormulaCost`。
