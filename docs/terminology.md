# terminology.md

本表约定本仓库中英两种译法的唯一用词，供写对侧文件时逐条对照。代码标识符、类型名与文件名在两种语言里都保持英文原样，不在此表重复。

| English | 中文 | 备注 |
|---|---|---|
| counterpart | 对侧文件 | 配对中与当前文件相对的那一份 |
| consistency record | 一致性记录 | 与配对同目录的 `foo.i18n.yaml` |
| structural signature | 结构签名 | 门禁比对的有序结构序列 |
| generated region | 生成区域 | 由生成器写入、两侧字节相同的区间 |
| language switcher | 语言切换行 | H1 之后唯一合法的跨语种链接 |
| re-record | 重录 | 用 `npm run i18n:write` 重新确认一对 |
| gate | 门禁 | 能写成检查、写进 CI 的约束 |
| tutorial | 教程 | 一条通往某个结果的有序路径 |
| reference | 参考 | 定义查找范围与当前行为，没有教学顺序 |
| architecture | 架构 | 分层、依赖方向与接缝；不等于类型语义 |
| defensive pattern | 防御式规则 | 由真实缺陷抽出的、带评审判据的规则 |
| postmortem | 事故复盘 | 记录出过什么事；目录或路径中的 `postmortem` 保持代码形式 |
| cookbook | 实操手册 | 可重复的操作步骤；目录或路径中的 `cookbook` 保持代码形式 |
| seam | 接缝 | 可替换、可在纯 JVM 测试里驱动的边界 |
| contract | 契约 | 可观察行为与可执行验收 |
| drift | 漂移 | 文档、schema 与实现互不一致 |
| acceptance | 验收 | 可复跑、会变红的检查 |
| fixture | 夹具 | 预先构造的输入语料 |
| snapshot | 快照 | 某一时点的记录，不随后续改动更新 |
| source of truth | 真源 | 一个事实只在一处写 |
| semantic page | 语义页 | 规定数据含义的文档页 |
| point cloud | 点云 | 一次烘焙产出的点集 |
| point stream | 点流 | 按时间游标取点的序列 |
| bake | 烘焙 | 把 show 解释成点云并缓存 |
| replay | 回放 | 客户端按时间游标播放点云 |
| palette | 调色板 | show 的颜色定义 |
| blueprint | 蓝图 | 冻结了材料清单的配方 |
| child rocket | 子火箭 | `spawn` 产生的火箭 |
| deferred child queue | 延迟子队列 | 到点才生成的子火箭队列 |
| durable ledger | 持久账本 | 跨重载保留的已放置状态 |
| temporary light | 临时光 | 由 `light` 放置并回收的光源 |
| trail | 轨迹 | 飞行中发射的粒子路径 |
| interpreter | 解释器 | 每 tick 推进程序并产出效果 |
| parser | 解析器 | 把 JSON 读成内容对象 |
| budget | 预算 | 每次运行的硬上限 |
| limit | 上限 | 结构或服务器策略的边界 |
| coverage | 覆盖率 | 测试覆盖的指令比例，门禁按阈值判定 |

标识符与代码名（两种语言都保持英文原文）：`Ink`、`Show`、`Stamp`、`Plan`、`RocketSpec`、`AttributeBag`、`ContentLimits`、`FireworkLimits`、`FireworkConfig`、`Interpreter`、`ProgramParser`、`ShowService`、`TickLedger`、`CloudPlayer`。
