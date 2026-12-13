# Style samples

Each sample below is a human-approved pair for one genre this repository writes. The register is calibrated here: when a sample and a general prose rule disagree, the sample wins. Samples are the English and the Chinese text side by side, which is why this file is bilingual by construction rather than a paired document.

## Project summary

A summary says what a reader can do with the subject and what it costs, never what the subject "is" internally; this sample is the opening of `AGENTS.md`, the repository entry point.

#### English

> A Fabric mod for Minecraft 1.20.1 whose fireworks carry spell effects. The mod is unreleased: data packs describe the shows, a program interpreter evaluates them, and the entrypoint wires one runtime per server.

#### 中文

> 一个 Minecraft 1.20.1 的 Fabric 模组，烟花本身携带法术效果。模组尚未发布：数据包描述表演，程序解释器求值它们，入口为每个服务器装配一个 runtime。

## Package contract semantics

A semantics section states behaviour a reader cannot infer from the type names, and names the side and the thread when they matter.

#### English

> Registrations happen once, in `onInitialize`, on the server tick's thread. A second call in a tick handler double-registers and throws; the registry id is permanent, so a rename is a migration with a data fixer.

#### 中文

> 注册只发生一次，位置是 `onInitialize`，线程是服务端 tick 线程。在 tick 处理器里再注册一次会重复注册并抛异常；registry id 是永久的，因此改名属于带数据修复的迁移。

## How-to procedure

A procedure opens with the reader's starting state and ends with how to recognise success.

#### English

> Run `./gradlew runClient` and open the creative menu. The item appears in the Tools tab; if it does not, the registration ran after the creative tabs were built, and the fix is to register during `onInitialize`.

#### 中文

> 运行 `./gradlew runClient` 并打开创造模式菜单。物品出现在工具页签里；如果没有出现，说明注册发生在创造页签构建之后，修法是在 `onInitialize` 期间注册。

## Decision record decision

A decision states what was chosen, then what it costs.

#### English

> We use one mixin class per target class, each with its own config entry. The cost is more classes; the benefit is that a Minecraft update breaks one injection instead of one hundred lines of unrelated code.

#### 中文

> 每个目标类使用一个 mixin 类，各自有独立的配置条目。代价是类更多；好处是 Minecraft 升级时坏掉的是一处注入，而不是上百行无关代码。

## Agent instruction rule

A standing order is one to three lines, links the place it is enforced, and never restates that place.

#### English

> Item and block ids go through `MagicFirework.id()`. A registry id is permanent: renaming one is a migration, not a refactor.

#### 中文

> 物品与方块 id 一律走 `MagicFirework.id()`。registry id 是永久的：改名是迁移，不是重构。
