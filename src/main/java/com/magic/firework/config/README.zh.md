# com.magic.firework.config

[English](README.md) | 中文

## Summary

服务器策略：运维写下的文件与代码读取的上限。一个不可变记录在启动时解析一次 `config/magic-firework.json`，把每个值夹到代码假定的边界，并把结果拷进运行时读取的静态上限表。

## Configuration

`config/magic-firework.json` 接受 `maxChildren`、`maxDepth`、`maxSpeed`、`allowLightBlocks`、`maxPointsPerShow` 与 `maxPointsPerTick`。文件缺失、缺键或无法解析时，该值保持默认。

## Semantics

- 文件只在模组初始化时读一次，早于第一个 tick；运行中的服务器不会再读。
- 每个值都被夹到硬边界，因此配置能调低上限，却无法越过代码假定的上限。
- 配置关不掉结构性的内容上限：那些在 `core.ContentLimits` 里，属于格式的一部分。
- `apply()` 是 `FireworkLimits` 唯一的写入者；启动之后上限表只读。

## Extension Points

- 新的可调上限需要在记录里加一个分量、在文件结构里加一个键、在紧凑构造器里加一次夹取、在 `FireworkLimits` 里加带 setter 的字段，并在 `apply()` 里加一行。

## Limitations

- 改动需要重启服务器；没有重载命令。
- 文件格式错误时回退到默认值并记一条警告，不会保留上一次运行的值。

## Model Experience

#### What an agent reads

两个类：解析文件的记录，以及它写入的表。

#### What an agent must be told

上限表按设计是全局可变状态，且 `apply()` 只运行一次；第二个写入者会让按世界取值无法推理。

#### What the code already states

夹取范围与文件键名写在记录的紧凑构造器与它上方的 Javadoc 里。
