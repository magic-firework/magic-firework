# com.magic.firework.core.path

[English](README.md) | 中文

## Summary

stamp 的笔在 shape 自身空间里走过的曲线：直线、圆弧，或它们被采样的一段。纯几何，不含时间也不含世界，因此一条路径可以被写出、被测试，并被任何形态复用。

## Configuration

没有配置字段。路径由点构造，用 `at(u)` 采样；端点就是它唯一的契约。

## Semantics

- `at(0)` 是笔画的起点，`at(1)` 是终点，因此均匀走过 `u` 的调用方在短段与长段上花的时间相同。
- 单位是 shape 的局部空间；这里不知道方块、tick 或爆发原点。

## Extension Points

- 新曲线就是 sealed 接口的一个新实现，外加它自己的采样测试。

## Limitations

- 只有直线与圆弧；需要不同采样密度的曲线要用多条路径近似。

## Model Experience

#### What an agent reads

一个 sealed 接口与三个小实现。

#### What an agent must be told

采样必须保持纯且全域：`at` 接受 `[0, 1]` 内任意 `u`，且从不触碰世界，因为烘焙每点调用它一次。

#### What the code already states

圆弧的参数化在它自己的记录里；面向调用方的契约是两个端点。
