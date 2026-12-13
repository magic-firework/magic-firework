# com.magic.firework.core.shape

[English](README.md) | 中文

## Summary

用来画画的形态：ink 是一团点，form 用组、环、阵列、镜像、颜色与缩放放置若干份拷贝。form 树是作者数据，在调用方的 meter 之下展平成点，因此形态永远不会超出服务器的预算。

## Configuration

没有配置字段。form 自带参数——数量、半径、间距、缩放、颜色偏移——由内容加载器从 `inks/` 文件填入。

## Semantics

- form 是作者单位而不是执行单位：`emit` 返回点，绝不返回惰性遍历的树。
- 树是普通数据，无环、无代码，因此 datapack 无法让加载器进入循环。
- 颜色与缩放沿树向下复合，因此叶子 ink 保持纯点团，不需要代码就能检视与编辑。

## Extension Points

- 新的组合方式是一个新的 form 记录；新的叶子是 `data/<namespace>/inks/` 下的数据。
- form 读取的新属性属于 `attribute`，不属于这里。

## Limitations

- 展平在 meter 之下是即时的，因此极其重复的树即使被预算裁掉，也为每份拷贝花一个点。
- 没有可供调用方复用的变换栈；请改为组合 form 树。

## Model Experience

#### What an agent reads

`Form`、`Ink` 与它们的记录；`Form.emit` 是唯一入口。

#### What an agent must be told

每次 `emit` 都收到限定它的 meter；绕过 meter 遍历子节点的 form 会让 datapack 超出服务器的点数预算。

#### What the code already states

组合算子及其参数名就在记录里；文件格式由 `docs/content-format.md` 拥有。
