# Magic Firework：Impl（实现）

[English](impl.md) | 中文

> **三层契约**：[`intent.zh.md`](intent.zh.md) · [`spec.zh.md`](spec.zh.md) · [`impl.zh.md`](impl.zh.md)（本文）。
> 本文记录当前实现如何分层、状态归谁、在哪里可测、门禁拦住什么；意图见 `intent.zh.md`，
> 行为契约见 `spec.zh.md`。
>
> **基线**：`HEAD = e9de047`，Minecraft 1.20.1 + Fabric Loader 0.20.1 + Fabric API 0.92.12；构建 JVM 为 JDK 25，
> 产物字节码 Java 17。规模：main 91 个 Java 文件 / 9,094 行，client 9 / 1,139，test 46 / 4,735。
>
> **门禁现状**：`build/test-results` 共 260 个 `@Test`，GameTest 3 条（最近一次的 3/3 记录在
> [`engineering-review.md`](engineering-review.md)，本轮未重跑）；JaCoCo instruction coverage 53.1%（门禁 45%）；
> schema 与语义页 32/32（`python3 tools/validate_content.py`、`python3 tools/check_docs.py`）；双语文档配对 7 对 ok
> （`npm run i18n:list`）。

## 3. 实现（Impl）

### 3.1 分层与依赖方向

```text
command / screen / block / blockentity / item        ← 游戏对象适配
        │
entity ──► platform ──► network / effect / registry
   │           │
   └──► program ──► attribute ──► (NBT types)
              │
              └──► core  （0 个 net.minecraft import）

client （独立 source set，只读协议，不跑程序）
```

规则：

- `core` 不 import Minecraft（实测 0 条）：`Id`、`Vec3`、`Transform`、`Show`、`Evaluate` 可在纯 JVM 测试。
- `program` 只用 NBT、`ResourceLocation`、`Vec3`，不碰 `Level`/`Entity`，所以 `FireworkSimulator` 与单元测试能直接跑。
- `entity` 是薄适配器：程序、调用栈、延迟子队列在 `RocketBrain`；世界效果在 `ShowService`、
  `ScheduledEffects`、`LightSources`。
- `client` 不认识 `program`，只处理 `Profile` 与 `CloudPacket`。
- 转换只发生在边界：`Id` 与 `ResourceLocation`、`core.Vec3` 与 `net.minecraft.world.phys.Vec3`。

### 3.2 包职责

- `core`：纯几何/求值/预算/种子，关键类型 `Show`、`Stamp`、`Evaluate`、`FrameStream`、`ContentLimits`、`Rng`。
- `program`：程序表示与单 tick 解释，关键类型 `Op`、`Interpreter`、`Effect`、`ProgramState`、`ProgramParser`。
- `attribute`：扁平 NBT 属性袋与已知键，关键类型 `AttributeBag`、`Attributes`、`Attr`。
- `content`：读数据包、NBT codec、可写库，关键类型 `JsonResourceLoader`、`TagCodec`、`ContentLibrary`。
- `registry`：profile 注册表与游戏对象注册，关键类型 `DefinitionLoader`、`Definitions`、`ModRegistries`。
- `platform`：单 server 运行时、内容解析、服务编排，关键类型 `FireworkRuntime`、`RuntimeRegistry`、
  `ContentService`、`ShowService`、`TickLedger`、`CloudProtocol`。
- `entity`/`rocket`/`physics`：火箭实体、程序大脑、飞行步进，关键类型 `MagicFireworkEntity`、`RocketBrain`、
  `RocketSpec`、`FlightStep`。
- `effect`：声音、临时光、持久账本、轨迹，关键类型 `LightSources`、`LightLedger`、`ScheduledEffects`、`TrailEmitter`。
- `craft`/`recipe`/`item`/`screen`/`blockentity`：制作闭环与 UI 接缝，关键类型 `FormulaCost`、`BlueprintCrafting`、
  `FireworkEditorMenu`。
- `sim`/`command`/`gametest`：无头验收与运行期冒烟，关键类型 `FireworkSimulator`、`FireworkCommand`、
  `MagicFireworkGameTest`。
- `client`：回放、粒子、编辑器绘制，关键类型 `CloudPlayer`、`CloudCursor`、`FireworkSparkParticle`、`EditorLayout`。

### 3.3 关键流程

发射：`MagicFireworkItem.useOn` 先取 `RuntimeRegistry.of(server)`，再由 `FireworkDataHelper.spec(stack)` 造出
spec，交给 `MagicFireworkEntity.launch`。`resolveLaunch` 是纯接缝（profile + 深度 + bag），之后依次是
`ledger.trySpawn()`、`RocketBrain.launch()`、`addFreshEntity`。

每 tick：`MagicFireworkEntity.tick` 调 `brain.tick`，`Interpreter.tick` 产出 `Effect` 列表；实体据此设速度、
爆发、生成子火箭、放声音与光，然后处理到期的延迟子队列，最后结算程序结束与 afterglow 并移除。

爆发：`ShowService.burst` 先 `ContentService.show(ref)`（数据包加库缓存），再 `ledger.claimPoints`；plan 来自
`ShowPlanCache.get` 或 `Evaluate`，逐发 `Transform` 与颜色覆盖、距离裁剪之后由 `encodeCloud` 编码一次并群发，
`ScheduledEffects.schedule` 收下非视觉事件。

客户端回放：`readCloud` 校验版本与上限，`CloudPlayer.accept` 入队（上限 64），每 tick 按共享点预算、依时间游标
发射 `FireworkSparkParticle` 或 dust；`CloudCursor` 可单测。

重载：`DefinitionReloadListener`/`ContentReloadListener` 触发 `RuntimeRegistry.reload*`，纯 loader 构建新快照后
由 `runtime.setDefinitions/setContent` 原子换引用并 `plans.clear()`；runtime 尚未存在时结果留在 `pending*`，
由 `start` 领养。

创作：制作台 `adjustFlight/adjustDirection` 在服务端校验并扣材料，写蓝图时 `FormulaCost` 冻结材料清单，赎回走
`BlueprintCrafting.matchesBill/pay`，`/magicfirework save|load|export` 负责进出世界库。

### 3.4 可测试性接缝

- `DefinitionLoader.load(Map<ResourceLocation,Tag>)`：生产走资源管理器重载，测试直接传 map 断言丢弃与日志。
- `ContentLibrary(root, maxPerAuthor, Clock, TagWriter)`：注入固定时钟与失败 writer，替代磁盘与系统时钟。
- `FireworkRuntime` 注入：每 server 一个，测试构造独立实例，不读全局。
- `Interpreter` + `Effect`：用纯状态与效果断言替代实体应用。
- `FlightStep`：实体与模拟器共用，可直接断言速度序列。
- `FireworkSimulator`：`/magicfirework sim` 与无世界跑完整程序共用同一条路径。
- `LightSurface` / `LightLedger.recover`：假 surface 加反序列化账本，替代 `ServerLevelSurface`。
- `MagicFireworkEntity.resolveLaunch`：只验证 profile、深度与默认值，不启动真发射。
- `FireworkCommand.register(dispatcher)`：用纯 Brigadier 解析测试替代 Fabric 回调。
- `EditorLayout`/`EditorSteps`/`EditorText`：纯几何与状态测试替代 GUI。
- GameTest：专用服务器里验证真实方块、维度与账本生命周期。

原则：时钟、随机、文件系统、网络、世界都外置；测试能推进时间、重放随机、模拟写失败。

### 3.5 状态、并发与生命周期

- 服务端逻辑假设单线程 tick；跨线程可见性靠 `volatile` 快照引用，不靠锁。
- `ContentService` 的 inline cache 是 LRU（≤256），library cache 按 `ContentLibrary.version()` 失效。
- `RuntimeRegistry.RUNNING` 用 `ConcurrentHashMap`，`current` 与 `pending*` 用 `volatile`。
- 客户端 `CloudPlayer.PLAYING`/`BUDGET` 是客户端静态状态，level 为空时清空，不参与服务端逻辑。
- 退出、切维度、崩溃恢复见 `spec.md` C7；没有靠 JVM 退出兜底的清理路径。

### 3.6 复杂度与预算

- 解析一个 profile：O(ops)，上界来自文件大小与 op 数。
- 单 tick 解释：O(执行的 op 数)，上界 `maxOpsPerTick=256`。
- 烘焙一个 show：O(点数 · 步数)，上界 `Meter`/`Budget` 与 `MAX_STEPS_PER_SHOW`。
- 单发网络包：O(点数) 一次编码加 O(接收者) 群发，上界 `maxPointsPerShow`。
- 客户端回放：O(本 tick 到期的点)，上界 `maxClientPointsPerTick=4096`。
- 物品子树读写：O(节点)，上界 `maxNestingNodes=128`。
- 库读写：O(entries)，上界每作者 32 条、单文件 64 KiB。

增长方向：内容变大时解析与烘焙成本线性增长但被预算截断；玩家变多时群发接收者线性增长，编码仍是常数次；
tick 变长时只有到期点数增长。

### 3.7 门禁（能写成检查的，不写成嘱咐）

- 编译加 `-Werror` 与 Error Prone（`build.gradle`）：拦住警告级 bug、未使用或错误用法。
- Spotless（ratchet from `9493d51`，`build.gradle`）：拦住新改动的格式漂移，历史文件不被整体重排。
- JaCoCo 覆盖率 `>= 45%` instruction（`build.gradle`）：拦住覆盖率倒退，当前值见本文基线块。
- 依赖锁定（`dependencyLocking` + `gradle.lockfile`）：拦住依赖漂移。
- 单测与 GameTest（`test` 与 Loom `configureTests`）：纯逻辑加真实世界冒烟。
- schema、坏夹具与文档 token（CI 与 `tools/`）：拦住结构契约漂移、已知坏样例回归、语义页被删。
- 版本注入（`processResources` 与 CI `-Pmod_version`）：拦住本地 dev 版本与发布版本混淆。
- 双语文档配对（`tools/i18n/` 与 `npm run i18n:check`）：拦住缺对侧、记录与当前内容不符、结构签名分歧、
  链接 locale 与语言切换行错误、生成区域不一致。通过只表示这些内容被确认过，不表示配对已被评审。

### 3.8 扩展指南（改哪里、别改哪里）

- 新属性：在 `Attributes` 加常量、使用点读取、schema 补键；不要在 op 里写属性，也不要给属性加注册表。
- 新 op：在 `Op` 加 record，补 `ProgramParser` 键集与分支、schema enum、`Interpreter` 分支（产出 `Effect`）、
  `content-format.md` 行；不要让 op 直接操作 `Level` 或改 bag。
- 新效果：`Effect` 加 record，宿主（实体或模拟器）加一个 case；不要改程序格式来传世界对象。
- 新内容种类：新目录加 schema、`JsonResourceLoader` 调用、`ContentSnapshot` 字段；不要在 loader 里复制读文件逻辑。
- 新客户端表现：让 `CloudPlayer`、粒子或渲染器读取已有 `FrameStream` 字段；不要让客户端解析 `program`。
- 新持久化状态：`SavedData` 或 `RocketBrain` 显式字段、版本化 tag、迁移或丢弃策略；不要用静态 Map 跨 server 存活。

冻结（改动需要迁移或评审）：`FriendlyByteBuf` 协议版本与字段顺序、`MagicFirework`/`MagicFireworkBlueprint`
tag 形状、`Frame` 的 `pc/wait` 语义、`SavedData` 名称与键形状、`DefinitionLoader` 的整表替换加丢弃坏文件决策。

扩展（欢迎）：form 类型、path、show 内容、属性键、颜色或调色板、编辑器布局、预算默认值。

### 3.9 已知不足与未验证项

- 真实崩溃路径未自动验证：GameTest 只做序列化、反序列化、recover 三段往返，真正的 `kill -9` 后重启仍是发布前手工步骤。
- 客户端交互覆盖薄：粒子回放、GUI hold-repeat、光标滑出主要靠纯接缝测试与人工试玩。
- 性能未 benchmark：预算按路径计数，不是毫秒级实测；`maxPointsPerTick` 等默认值未做压测标定。
- 跨版本兼容不在承诺内：1.20.1 之外的行为不保证，协议版本不符一律丢包。
- schema 与 Java 的等价性未形式化，见 `spec.md` §2.11。
- 配置缓存曾出现测试结果写竞争：评审记录中有 `EOFException`，`--no-configuration-cache --max-workers=1` 稳定；
  CI 仍开启缓存，属于已知观察项。
- 文档债：`ProgramParser` 两处 Javadoc 与 C1 冲突；`engineering-review.md` 的统计是历史快照。
- 配对门禁不判断含义：记录与结构都能对上、而两侧说法不同的配对仍然会通过；那部分只能由评审拦。
- 恢复与提示工具未实现：`translation-brief`、`--apply`、`--cached` 与提示词流水线都不在本仓库；失去同步的配对
  由作者按门禁点名的分节直接补齐。
- 导入件只改了命令与路径：`docs/i18n/` 的合同页与规则页用本仓库的真实命令、路径与范围，其余叙述沿用导入版本。
- afterglow 计数不持久化：`RocketBrain.doneTicks` 与 `collided` 没有写入存档，chunk 重载可能把 afterglow
  重新计起（上界 `AFTERGLOW=200` tick）；碰撞标记每 tick 由实体重新计算，影响较小。

---

## 4. 核对命令（复制即用）

```bash
# 结构与语义内容
python3 tools/validate_content.py
python3 tools/check_docs.py

# 双语文档配对（首次先 npm ci）
npm ci
npm run i18n:check

# 快速逻辑反馈（不含 GameTest）
./gradlew test

# 全量门禁（编译 + 单测 + GameTest + Spotless + ErrorProne + JaCoCo）
./gradlew check

# 完整构建（含版本注入与产物）
./gradlew build -Pmod_version=0.0.0-dev

# 运行期冒烟
./gradlew runServer   # 进入后执行 /magicfirework sim magic-firework:ring12 200
```

改行为之前先改 `spec.md` §2 与对应验收；做不到就说明这次改动还没有被理解到可以交付。
