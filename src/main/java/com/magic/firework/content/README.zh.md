# com.magic.firework.content

[English](README.md) | 中文

## Summary

读取、校验并保存内容：JSON 进、规范 NBT 出，每次重载一份不可变快照，再加上服务端库，让作者写下的 show 在承载它的物品消失后依然存在。同一个 schema 解析器服务 datapack 文件、物品标签与库条目，因为三者是同一棵 NBT 树。

## Configuration

没有配置字段。加载器读取 `data/<namespace>/inks/`、`shows/` 与 `fireworks/`；读不出来的文件记一条警告后被丢弃，而不是让整次重载失败。

## Semantics

- NBT 是规范形式，JSON 只是导入格式：float 保持 float，同一 compound 的两种顺序得到同一个指纹。
- 一次重载会构建全新快照并只换一个引用，因此没有读者会看到清了一半的映射。
- 未知键为向前兼容而被忽略；未知 `type` 或悬空的 id 是硬错误，因为跳过节点会画出不同的图形。
- 库条目位于世界的 `magic_firework/library` 下，使用安全字母表，并按作者计数，因此单个玩家无法塞满磁盘。
- `ContentRef` 是唯一同时回答「已安装 id 与内嵌文档各自从哪来」的类型。

## Extension Points

- 新的内容种类需要：为它的目录写一个加载器、在 `TagCodec` 里加一个解析分支、代码必须具名时在 `DefinitionIds` 里加一个 id，以及描述它的 schema 文件。
- 改变格式含义要先改 `docs/content-format.md` 与 schema，再改解析器。

## Limitations

- 快照只覆盖 datapack；内嵌文档与可写库通过 `platform.ContentService` 解析。
- 载入时不再有任何东西校验内容 JSON：`SchemaParityTest` 只保证 schema 与解析器在上限上一致，由 schema 驱动的 Java 门禁仍然欠着。

## Model Experience

#### What an agent reads

十二个类：加载器、规范 NBT 树、JSON 桥、schema 解析器、快照、库与几个引用类型。

#### What an agent must be told

同一性、导出与比较必须经过 `NbtTree`，绝不能直接用原始标签：顺序不同的 compound 会莫名其妙地比较不相等。

#### What the code already states

格式的含义在 `docs/content-format.md` 里，文件形状在 schema 里，本 README 两者都不复述。
