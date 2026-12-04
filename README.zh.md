# Magic Firework

[English](README.md) | 中文

一个 Minecraft 1.20.1 的 Fabric 模组，烟花本身携带法术效果。处于 1.0 之前：脚手架能构建、能运行，只注册了一个 logger，并定义了所有注册调用都会经过的那一个 id 辅助方法。

## 构建

```sh
./gradlew build       # Checkstyle, project verification, tests, coverage gate, jar
./gradlew runClient   # dev client with a throwaway world under run/
```

## 接着读什么

- [AGENTS.md](AGENTS.md)——本仓库任何改动都要遵守的常驻规则。
- [docs/AGENTS.md](docs/AGENTS.md)——每一类事实的归属，以及一份包 README 欠读者什么。
- [docs/doc-gates.md](docs/doc-gates.zh.md)——在 `./gradlew test` 里运行的六项检查。
- [docs/testing.md](docs/testing.zh.md)、[docs/linting.md](docs/linting.zh.md)、[docs/failure-handling.md](docs/failure-handling.zh.md)——覆盖率门禁、Checkstyle 规则，以及失败怎么报告。
- [docs/i18n/README.md](docs/i18n/README.zh.md)——双语对、它的一致性记录，以及怎么修复一对文档。

## 包契约

每个 Java 包都在类旁边带着自己的契约：

- [com.magic.firework](src/main/java/com/magic/firework/README.zh.md)——入口、id 辅助方法、注册。
- [com.magic.firework.mixin](src/main/java/com/magic/firework/mixin/README.zh.md)——通用 mixin。
- [com.magic.firework.client](src/client/java/com/magic/firework/client/README.zh.md)——客户端入口。
- [com.magic.firework.client.mixin](src/client/java/com/magic/firework/client/mixin/README.zh.md)——客户端 mixin。

## 语言

除 agent 指令之外，每份文档都维护成一份英文、一份中文，并在旁边放一致性记录；契约见 [docs/i18n/README.md](docs/i18n/README.zh.md)。
