# general.zh.md

[English](general.md) | 中文

每条规则写明本仓库交付过的缺陷类别、评审时套用的判据，以及什么不算违规。

## 先校验数量再分配

**缺陷类别。** 来自数据包、文件或物品的数量在跟上限比较之前就被用来决定分配大小或循环次数，于是一个恶意整数变成一次分配失败或一次卡死的 tick。首次发生见 ENG-03。

**评审判据。** 每个从进程外读到的数量在任何分配或循环之前先与具名上限比较；上限与其他上限放在一起，拒绝路径报出它拒绝的字段名。

**不算违规。** 定长的协议字段；已被类型本身限住、且在读入处写明了边界的数量；`scripts/fixtures` 下的夹具语料。例外需要第二位评审人，并在 `docs/decisions/` 留一份记录。

**正例。** `CloudProtocol` 在任何分配之前用 `FireworkLimits.maxPointsPerShow` 拒绝超限的点数，`CloudProtocolReadLimitTest.aHostilePointCountIsRejectedBeforeAnyAllocation` 钉住这个次序。

**反例。** 同一个解码器直接用数据包 varint 里的数量执行 `new ArrayList<>(count)`，客户端在收到第一个点之前就内存耗尽。复现：向注册了该通道的客户端发送一个数量为 `Integer.MAX_VALUE` 的 cloud 包。

## 每份契约只声明一次

**缺陷类别。** 同一个边界或字段集在 schema、解析器与页面里各写一份，任一处改动都让其余两处失真，读者没有依据判断哪份可信。首次发生见 ENG-05。

**评审判据。** 每个边界或字段集都能说出唯一的声明文件；其余位置只能是链接、由声明派生，或由一致性测试钉住的对拍断言，任一侧移动都会变红。

**不算违规。** 对同一事实的解释性散文；测试里重复声明常量以证明两侧一致。允许再写一份边界副本需要第二位评审人，并在 `docs/decisions/` 留记录。

**正例。** `SchemaParityTest` 读取 `firework.schema.json`，断言 `maxItems` 等于 `FireworkLimits.maxNestingNodes`、`items.maximum` 等于 `maxNestingNodes - 1`，任一侧移动都会让 CI 红。

**反例。** schema 把 `children` 的上限定为 64 项，而 `ProgramParser` 接受 128 项，于是同一份数据包被一处拒绝、被另一处放行。复现：把 `spawn.children` 填到 128 项，分别用 `python3 scripts/validate_content.py` 与解析器测试各判一次。

## 为每一份被丢弃的输入记账

**缺陷类别。** 解析失败被吞掉，页面却仍承诺保留旧版本，于是读者以为坏文件无害，实际得到的是条目消失加一条无法定位的日志。首次发生见 ENG-01。

**评审判据。** 每条丢弃路径都命名被丢弃的值、带着能定位它的字段记录，并且页面与门禁描述同一行为；返回默认值而隐藏失败也算违规。

**不算违规。** 参数名为 `ignored`、注释写明为何无需处理的空 catch；调用方已显式处理的异常。例外需要第二位评审人，并在 `docs/decisions/` 留记录。

**正例。** `DefinitionLoader` 丢弃坏文件时用 `WARN` 记录 `ResourceLocation`，它的 Javadoc 与 `content-format.md` 说同一件事：丢弃该文件，不保留旧版本。

**反例。** catch 之后直接 `return DEFAULTS` 且不打日志，页面仍写着坏文件会保留旧版本。复现：加载一个非法 profile，读回该 id 得到默认值，日志里找不到这个 id 的任何痕迹。
