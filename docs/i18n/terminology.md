# Terminology

本表约定本仓库的中英术语统一译法，两个方向都受它约束。翻译前先读它；没注意到的术语正是会漂移的那些。无先例的新术语记在文末「待定术语」，不要在正文里临时发明译法。

**通用规则：**

- 「中文」列是中文译文的正文默认用词。该列为英文时，中文正文保留英文不译。
- 「首次出现」列只在术语第一次出现时书写（带括号注释），后续只写括号前的部分。
- 「不要译作」列是严格禁止的译法，评审据此判定。
- 某个术语作为更长的已括注术语的组成部分出现过之后，单独出现时不再重复括注。

## 缩写类（中英文均使用缩写）

| English | 中文 | 首次出现 | 不要译作 | 备注 |
|---|---|---|---|---|
| API | API | API（应用程序接口） | | |
| CI | CI | CI（持续集成） | 持续集成流水线 | |
| HUD | HUD | HUD（平视显示） | 抬头显示 | |
| NBT | NBT | | | 存档与物品数据的标签格式 |
| PR | PR | PR（拉取请求） | 合并请求 | |
| YAML | YAML | | | |

## 英文类（中英文正文均保留英文）

| English | 中文 | 首次出现 | 不要译作 | 备注 |
|---|---|---|---|---|
| block entity | block entity | block entity（方块实体） | 方块实体（正文） | 首现括注后仍写英文 |
| datapack | datapack | datapack（数据包） | 数据包（正文） | |
| fixture | fixture | fixture（测试前置数据） | 夹具、固件 | |
| hot path | hot path | hot path（热路径） | 热路径（正文） | 每 tick 都跑的代码 |
| mixin | mixin | | Mixin（首字母大写） | 保持小写，与配置里的名字一致 |
| mod | mod | mod（模组） | 模组（正文） | |
| registry id | registry id | registry id（注册 id） | 注册名、资源名 | 写入存档，改名等于迁移 |
| tick | tick | | 刻 | 时间单位与时序都写 tick |

## 双语类（各自使用本语言）

| English | 中文 | 首次出现 | 不要译作 | 备注 |
|---|---|---|---|---|
| client side | 客户端侧 | | 客户端、客户机 | |
| coverage gate | 覆盖率门禁 | | 覆盖率检查 | 指 `jacocoTestCoverageVerification` 与 `verifyCoverageScope` |
| decision record | 决策记录 | | 决策笔记、ADR | `.agents/notes/` 下的文档 |
| doc gate | 文档门禁 | 文档门禁（doc gate） | 文档校验 | 本仓库的六项检查 |
| extension point | 扩展点 | | 扩展接口 | 新增内容时应当修改的位置 |
| package contract README | 包契约 README | | 包说明文档 | 每个 Java 包目录下的一份 |
| server side | 服务端侧 | | 服务端、服务器端 | |
| translation pair | 翻译对 | 翻译对（pair） | 对照翻译 | 三个同级文件组成的一对 |

## 待定术语

目前为空。新术语在没有可引用的中文先例时记到这里，并给一个建议译法；定下来的那一行同时进入上面的表格。
