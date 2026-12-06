# com.magic.firework.attribute

[English](README.md) | 中文

## Summary

每枚火箭的键值包：以 `flight.speed` 这样的点号键存普通 NBT，通过带默认值与取值范围的强类型常量读取。因为包本身就是 NBT，新版本写入的属性无需注册就能穿过存档、载入、overlay 合并与网络传输。

## Configuration

属性表就是配置：`Attributes` 用类型、默认值与取值范围登记每个键；服务器通过 `config` 调整取值，而不是改表。

## Semantics

- 包不可变，分层是扁平合并、上层胜出，因此物品 overlay 不可能半途替换某个配方。
- `raw()` 按约定只读；改写它就破坏了 tooltip、网络数据包与库共享的那份同一性。
- 未知的键会被保留而不是丢弃，因此新版本写下的世界载入时不会丢数据。
- 缺键时读到常量的默认值，因此从读者角度看每个属性始终存在。

## Extension Points

- 新属性就是在 `Attributes` 里加一个常量，并在真正用它的地方读取；不需要升 schema，不需要注册，旧数据因为默认值属于常量而继续可用。

## Limitations

- 除了声明的取值范围，没有任何 schema 校验；类型写错的标签会读成默认值。
- 包没有版本字段，因此改键名等于静默重置为默认值——不经迁移不得改键名。

## Model Experience

#### What an agent reads

`Attr`、`Attributes` 与 `AttributeBag`，连同属性表约四百行。

#### What an agent must be told

属性键一旦发布就是永久的：物品标签与库条目都存它，改名后读回默认值而不是报错。

#### What the code already states

取值范围与默认值就是常量声明；包的合并规则在 `AttributeBag` 的 Javadoc 里。
