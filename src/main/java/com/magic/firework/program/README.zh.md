# com.magic.firework.program

[English](README.md) | 中文

## Summary

op 语言及其解释器：一枚烟花是一串扁平的 op，只有 wait 会消耗时间，每个 op 要么改状态、要么产出一条由宿主执行的效果。正是这个形状让同一份程序能跑在服务端实体上、无头模拟器里和单元测试里。

## Configuration

程序本身就是配置：文档形状由 `docs/content-format.md` 拥有，`ProgramParser` 只接受该 op 声明的键。

## Semantics

- 没有 op 触碰世界：解释器产出 `Effect` 值，由宿主执行，因此测试能在没有 level 的情况下跑完整个 show。
- 只有 `Op.Wait` 消耗时间；帧的等待是绝对年龄，因此在等待中途存档再载入，会在原定的 tick 上继续。
- 嵌套就是调用栈：`call` 压入一帧，`end` 弹出一帧，跑过末尾的帧会隐式弹出。
- 每 tick 最多执行 `FireworkLimits.MAX_OPS_PER_TICK` 个 op，因此病态程序无法卡住服务器。
- 属性包在火箭整个生命期内固定：发射时由配方默认值叠加而来，没有 op 会写它。

## Extension Points

- 新 op 需要：`Op` 里的记录、`ProgramParser` 里的解析分支、`Interpreter` 里的分支、`docs/content-format.md` 里的一行，以及限定它数值的 schema 条目。
- 新的宿主能力是一条新的 `Effect` 记录，外加每个执行效果的宿主里的一个分支。

## Limitations

- 没有跳转也没有分支：程序是一条直线，因为每枚烟花都是一次性序列。
- 解释器不能读取位置、level 或实体；任何必须看世界的东西属于宿主。

## Model Experience

#### What an agent reads

`Program`、`Op`、`Interpreter`、`ProgramState`、`Frame`、`ProgramParser` 与效果记录；新 op 主要动解析器和解释器两个文件。

#### What an agent must be told

新增 op 就是四处必须一致——记录、解析器、解释器、文档格式——而解析器是严格的，未知键会让该配方失败而不是被忽略。

#### What the code already states

op 表与它的取值范围在 `docs/content-format.md` 里；程序可以改的状态就是记录 `ProgramState`。
