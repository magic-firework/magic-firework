# Magic Firework：Spec（行为契约）

[English](spec.md) | 中文

> **三层契约**：[`intent.zh.md`](intent.zh.md) · [`spec.zh.md`](spec.zh.md)（本文）· [`impl.zh.md`](impl.zh.md)。
> 意图见 `intent.zh.md`，实现与门禁见 `impl.zh.md`；本文只写可观察行为与可执行验收。
>
> **契约优先级**：结构以 `schemas/` 为准，语义以 [`content-format.zh.md`](content-format.zh.md) 为准，行为以本文与测试为准；
> 缺陷与历史评审口径见 [`engineering-review.md`](engineering-review.md)。
>
> **基线**：HEAD、版本、规模、用例数与覆盖率见 [`impl.zh.md`](impl.zh.md) 基线块；章节号沿用 2.x，便于与另两份文档交叉引用。

## 2. 行为契约（Spec）

### 2.0 词汇与上限分层

术语的代码锚点：`Ink`（归一化点集）、`Show`（调色板 + `Stamp` 列表）、`Stamp`（一次 form 实例）、`Plan`（点流 + 非视觉
事件）、`RocketSpec`（profile + overlay + 子树）、`AttributeBag`。

上限分三层，不可互相抬高：

| 层 | 例子 | 谁能改 | 越界后果 |
|---|---|---|---|
| 结构 `core/ContentLimits` | `MAX_STAMPS=4096`、`MAX_FORM_DEPTH=8`、`MAX_INLINE_BYTES=64KiB` | 只有代码与 schema | 加载时拒绝 |
| 服务器策略 `config/FireworkLimits` | `maxChildren=32`、`maxDepth=3`、`maxPointsPerTick=8192` | 代码默认 + 运营配置 | 运行时截断 |
| 运营配置 `config/FireworkConfig` | `maxSpeed`、`allowLightBlocks`、`maxPointsPerShow` | `config/magic-firework.json`，启动读一次 | 夹到硬边界 |

任何属性或数据包都不能把服务器策略抬到硬上限之外；`FireworkConfig.apply()` 只在启动时写一次静态字段，之后只读。

### 2.1 C1 · 内容与身份契约

前置：`data/<namespace>/{inks,shows,fireworks}/<name>.json`，可被 `ResourceManager` 列出。

正常后置：id 为 `<namespace>:<name>`，`ink`/`show`/`profile` 各进一张不可变表；未知键在属性袋中忽略但保留，`show`/`ink`
文档的直接忽略；未知 `type`、悬空引用、非法 op、参数越界会让该文件整体丢弃并 `WARN`（消息带 `ResourceLocation`）；
属性值越界由 `Attr` 夹紧；reload 是整表替换，换入后依赖缓存失效。

异常后置：坏文件不影响同批其它文件，也不保留旧版本，避免坏包无限期提供陈旧内容。

不变量：`ContentLimits` 与 schema 边界一致（`SchemaParityTest` 钉住 `spawn.children` 的 `maxItems=128` 与 slot `0..127`），
`tools/fixtures` 共享坏样例；`content-format.zh.md` 覆盖全部 op 与关键规则，`check_docs.py` 只做 token 防删，不是语义证明。

验收：`DefinitionLoaderTest.aBrokenProfileIsDroppedAndLoggedWithItsId`、
`SchemaParityTest.theSchemaChildrenBoundsMatchTheParserLimits` / `theSharedBadFixturesAreRejectedByTheParser`、
`python3 tools/validate_content.py` 32/32、`python3 tools/check_docs.py` ok。

### 2.2 C2 · 程序语义契约

程序是扁平有序的 op 列表；从火箭创建的 tick 开始，列表结束即最外层程序结束。

| op | 关键约束 |
|---|---|
| `launch` | 设速度，方向只来自属性；`flight.speed` 覆盖 op 的 `speed` |
| `wait` | 唯一的时间消耗方式；无 `ticks` 读 `flight.ticks`，有则 1..400 |
| `burst` | 立即烘焙并播放当前 `show`，参数全部来自属性 |
| `spawn` | `profile` 与 `children` 二选一；`count` 解析期展开，越界 slot 被拒，未填不生成 |
| `call` | 原地运行另一 profile（压栈）；禁止自调用，深度 ≤ 8 |
| `sound` | 播放一次声音；属性可覆盖 id/volume/pitch |
| `light` | 临时光源，文档边界 `0..400` tick、仅空气；解析器只夹下界，见 §2.11 |
| `end` | 提前结束当前程序（弹栈）；最外层弹空即火箭结束 |

时间契约：`waitUntil` 保存绝对 age 而非倒计时，存档再读回落在同一 tick；`wait` 长度在等待开始时读取（`Op.Wait.Flight`
读当时的 `flight.ticks`）；碰撞触发 `satisfyWaits()`，当前等待立即到期，后续 op 下一 tick 继续。

嵌套与预算：每 tick 每火箭最多 `maxOpsPerTick=256` 条 op；`spawn` 每目标消耗一次 `tryConsumeChild()`，总数受
`maxChildren` 限制；代际深度受 `maxDepth`、`RocketSpec` 树受 `maxNestingNodes=128`；op 只改 `ProgramState` 或产出
`Effect`，不写属性、不访问世界。

验收：`InterpreterTest`（20 条，含 `waitSpendsExactlyItsTicks`、`callRunsNestedProgramThenReturns`、
`launchUsesAttributeSpeedWhenPresent`、`savesAndResumesMidWait`）、`ProgramParserTest`（19 条）、
`RocketBrainTest.aCollisionSpendsTheWaitingTime`。

### 2.3 C3 · 属性叠加与优先级

前置：profile 有 `defaults`；物品可有 `overlay`，只存玩家改过的键。

后置：有效袋 = `profile.defaults.overlay(item.overlay)`，上层赢、其余键保留，且在火箭生命周期内不可变；优先级从高到低
是 overlay、profile defaults、`Attributes` 常量。

属性是输入覆盖而非 op 输出：`launch` 的速度不写回袋子，第二次 `launch` 仍用自己的速度，`sound`/`light` 同理。
不变量：未知键在叠加、存盘、网络往返后仍在，布尔键规范化为布尔 NBT（`AttributeBag.of`）。

验收：`AttributeBagTest.overlayWinsButKeepsOtherKeys` / `unknownKeysSurviveRoundTrip` /
`booleanRepresentationsCanonicalize`、`MagicFireworkLaunchTest.aPerInstanceOverlayWinsOverTheProfileDefault`。

### 2.4 C4 · 飞行与碰撞契约

- `launch` 设定速度向量；方向由 `flight.direction.yaw`（水平，0=发射者正前方，向右增大）与 `flight.direction.pitch`
  （极角，0=世界正上方）决定，两者皆 0 时垂直上升。
- 每 tick 先沿飞行线减速 `0.08` 格/tick，再套 `maxSpeed` 硬顶：只改速度大小、不改朝向，速度为 0 后悬停
  （`physics/FlightStep`）。
- 高度近似 `v² / 0.16` 格；撞方块只结束当前 `wait`，程序继续，不反弹也不改线。
验收：`FireworkSimulatorTest.theBrakeBleedsTheRiseToAHover` / `anAimedShotStopsWithoutChangingItsLine` / `fliesUpAndBursts`。

### 2.5 C5 · 烘焙、预算与缓存契约

前置：`burst` 能解析出一个 `Show`。

后置：`TickLedger.claimPoints(maxPointsPerShow)` 申请本 tick 预算，返回 ≤0 则本发不播放；`Evaluate.evaluate(show, seed,
budget)` 生成按时间稳定排序的 `Plan`；逐发几何与颜色覆盖在发送时应用，不改缓存；附近玩家（默认 256 格，`<=0` 关闭裁剪）
先筛协议能力，再只编码一次负载群发；`Plan.events` 进入 `ScheduledEffects`，按绝对游戏时间到期播放。

确定性：`(show, seed, budget)` 相同则 `Plan` 逐点相同，随机流由显式 seed 派生。缓存：`ShowPlanCache` 最多 32 条，key 为
`(show.id, seedSensitive ? seed : 0, points)`；截断的 plan 不缓存，否则把预算不足固化成永久残缺。`ScheduledEffects`
全局最多 `maxPendingEffects=1024`，维度卸载立即丢弃该维度条目。

验收：`EvaluateTest.sameSeedGivesTheSamePlan` / `aTightBudgetMarksThePlanTruncated`、
`ShowPlanCacheTest.truncatedPlansAreNotCached`、`TickLedgerTest`、
`ShowServiceBroadcastTest.oneEncodingIsSharedByEveryRecipient`。

### 2.6 C6 · 网络协议契约

- 1.20.1 自定义通道 + `FriendlyByteBuf`；包首字节为 `PROTOCOL_VERSION`（当前 4），版本不符即丢包，不做兼容解析。
- 四通道：`profile`、`cloud`（服务端到客户端，属性/种子/年龄/速度与烘焙点流）、`adjust_flight`、`adjust_direction`
  （客户端到服务端，制作台步进）。
- `cloud` 包为 `origin + FrameStream + flicker`，不发送 show id；量化位置 1/512 格、速度 1/4096 格/tick，超出 short 饱和。
- 读侧先验上限再分配：点数 ≤ `maxPointsPerShow`、闪光数 ≤ `MAX_STAMPS`，非法计数直接 `DecoderException`，防止计数 OOM。
- 客户端每 tick 所有 cloud 共享 `maxClientPointsPerTick=4096`，最多同时 64 个 cloud，超出的点丢弃不补发。
- 客户端只回放：不解析 profile、不执行 op、不推导爆发。

验收：`CloudProtocolReadLimitTest.aHostilePointCountIsRejectedBeforeAnyAllocation` 等负面用例、
`FireworkNetworkingTest`、`CloudCursorTest`。

### 2.7 C7 · 生命周期与持久化契约

运行时归属：一个运行中的 server 恰好一个 `FireworkRuntime`，持有 content、definitions、ledger、lights、scheduled、
plan cache 与 library；除 `RuntimeRegistry` 这个接缝外不新增静态可变状态。

启动：reload 可能早于 `SERVER_STARTING`，结果进入 `pendingDefinitions/pendingContent`，由第一个 runtime 领养；
`SERVER_STARTED` 后绑定世界库与光源账本，清理上一轮崩溃遗留的 light block；每 tick 顺序固定为 `ledger.reset()`、
`scheduled.tick()`、`lights.tick()`。

停服与维度：`SERVER_STOPPED` 触发 `runtime.close()`，清空排队效果、光源与 plan 缓存；维度卸载时丢弃该维度的排队效果与
已放置光源。

火箭持久化：`RocketBrain` 保存 profile、base bag、age/seed/depth/子计数、调用栈（program id、pc、绝对 wait）、子火箭树、
待生成子队列与朝向，chunk 重载后从同一 tick 继续；碰撞标记与 afterglow 计数不入盘（见 `impl.zh.md` §3.9）。

光源持久化：`LightLedger` 是 `SavedData`（`magic_firework_lights`），按维度记录 `pos` 到 `untilTick`；启动时只移除
仍是 `minecraft:light` 的方块。

创作库持久化：一 entry 一 NBT 文件，写入用临时文件 + `ATOMIC_MOVE`；`created` 取自注入的 `Clock`；`version` 为
`AtomicLong`，读者按版本失效缓存；每作者默认 32 条配额，名字限 `[a-z0-9_-]{1,32}`。

验收：`RocketBrainTest.saveAndLoadKeepsAgeSeedAndStack` / `pendingChildrenAndTheChildTreeSurviveSaveAndLoad`、
`LightLedgerTest`、`LightSourcesTest.startupCleanupRemovesOnlyStillLightBlocksAndDropsTheLedger`、
`ContentLibraryAtomicTest.aFailedWriteLeavesTheOldEntryAndNoTempFile`、GameTest 3 条。

### 2.8 C8 · 创作闭环契约

物品 NBT：`MagicFirework: { profile, overlay?, children? }`（children 递归同构）、
`MagicFireworkBlueprint: { v: 1, source, cost }`（有 source 即已写）。根节点缺失或 profile 非法时回退到
`magic-firework:ring12`；子树读写受 `maxNestingNodes=128` 约束；只存 overlay，所以数据包更新会作用于已有物品。

制作台：中心槽只接受烟花，速度 = 火药，飞行时间 = 线，方向每档 15°；调整在服务端重读物品并扣或退材料，伪造客户端包
只能落在允许范围内。

蓝图：1 张空白蓝图 + 1 枚烟花写入得到同一张已写蓝图，烟花作样本返还，清单按解析后的属性与子树计算一次并冻结；赎回
需恰好 1 张已写蓝图，付款与清单的总量和逐项都吻合，多余物品拒绝；已写蓝图不重算成本，数据包改动不改旧价。

验收：`FormulaCostTest`、`BlueprintCraftingTest`、`BlueprintCraftingRecipeTest.oneWrittenBlueprintPaidInFullMatches` /
`theSameTotalWithTheWrongDistributionIsRejected`、`BlueprintDataTest`、`ContentLibraryTest.quotaIsCountedPerAuthor`。

### 2.9 C9 · 错误与信任边界

| 输入 | 检查点 | 非法时行为 | 禁止的行为 |
|---|---|---|---|
| 数据包 JSON | schema（CI）+ `ProgramParser`/`TagCodec`（运行时） | 丢该文件 + `WARN` 带 id | 保留旧版、整包失败、静默忽略未知 op |
| 未知属性键 | `AttributeBag` | 保留并忽略 | 报错或删除 |
| 运营配置 | `FireworkConfig` | 缺键或坏 JSON 回默认，越界夹紧 | 突破硬上限 |
| 物品 NBT | `RocketSpec.load` | 截断到 128 节点，无 id 用 fallback | 信任深度或数量 |
| 网络包 | 版本字节 + 读侧计数上限 | 丢包或 `DecoderException` | 先分配再校验 |
| 库文件 | 名字正则、作者、大小、配额 | 拒绝并抛 `IOException` | 半写文件、跨作者覆盖 |
| `light` op | 仅空气 + 配置开关 | 不放置 | 破坏地形 |

### 2.10 不变量的位置

不变量分散在各节，这里只给索引：快照原子性与单 runtime 见 §2.1、§2.7；属性袋不可变见 §2.3；同 seed 同 plan、
截断不入缓存、单 tick 点数上限见 §2.5；调用栈与 op 预算、子树节点数见 §2.2；客户端只回放见 §2.6；已写蓝图成本冻结见
§2.8。

### 2.11 已知契约漂移

1. `ProgramParser` 的 Javadoc 仍承诺“保留旧版本”，而 `DefinitionLoader` 已改为丢弃坏文件加 `WARN`。这是 ENG-01 的残留
   文档债；以 C1 为准，下次触碰该文件时改注释，不改行为。
2. `docs/engineering-review.md` 的行号与统计是评审时口径（158 `@Test`，现为 260），引用时按符号名定位。
3. `tools/check_docs.py` 是 token 检查而非语义检查：能防止 op 表格或高度公式被删，不能证明 `content-format.zh.md` 与
   schema 等价。
4. schema 等价性只做了抽样：`SchemaParityTest` 钉住 `spawn.children` 边界和共享夹具，未证明全部字段的 Python 与 Java
   判定一致。
5. 覆盖率高于门禁（数值与命令见 `impl.zh.md` 基线块），但客户端回放、GUI 交互、网络回调仍有大量未覆盖路径；门禁是
   “不许倒退”，不是“已经可信”。
6. `light` 的 op 边界未夹紧：文档与 schema 写 `0..400`，`ProgramParser` 的 `light` 分支只做 `Math.max(0, …)`，
   `Attributes.LIGHT_TICKS` 的上限仅在属性覆盖时生效。数据包可写超长光照，它随 `LightLedger` 持久化到到期才移除：
   有界但不符合文档。修复方向是解析期夹到 `Attributes.LIGHT_TICKS` 并补边界测试；在那之前不要把 `0..400` 当作
   已强制执行的契约。

---

下一层：[`impl.zh.md`](impl.zh.md) —— 这些契约由哪些模块、接缝与门禁保证。
