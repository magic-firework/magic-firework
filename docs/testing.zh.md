# 测试与覆盖率

[English](testing.md) | 中文

`./gradlew build` 先运行 JUnit 测试，然后在任何一个被测量的类低于 100% 行覆盖或 100% 分支覆盖时失败。门禁是 `check` 的一部分，因此你本地跑的命令就是 CI 跑的命令。

```sh
./gradlew test                    # the tests alone
./gradlew jacocoTestReport        # build/reports/jacoco/test/html/index.html
./gradlew check                   # everything the build verifies, coverage included
./gradlew verifyCoverageScope     # only the exclusion-list hygiene check
```

文档也有自己的六项检查，列在 [doc-gates.md](doc-gates.zh.md) 里；它们在同一条 `test` 任务中运行，所以文档坏掉同样会让这条命令失败。

## 门禁强制什么

- `jacocoTestCoverageVerification` 遍历每个被测量的类，低于 100% 行或 100% 分支就失败。JaCoCo 把没有分支的类视为完全覆盖，所以一条直线式的类只需要它的行被执行过。
- `verifyCoverageScope`（在 `build.gradle` 里）是另一半。`jacocoTestCoverageVerification` 看不到从未进入报告的类，因此这个任务在下列情况失败：某个已编译的类既没被测量也没被排除、某条排除没匹配到任何类、或者被测量的范围为空。它打印的 `coverage scope: N classes measured, M excluded` 就是一次改动放进 PR 的证据。
- 两个源集都被测量。`splitEnvironmentSourceSets()` 把 `src/main` 与 `src/client` 编到两个目录，而 Loom 只把通用那个交给测试任务，所以 `build.gradle` 手工把客户端目录加进报告。

## 排除表

`build.gradle` 里的 `coverageExcludes` 承载那些离开游戏就跑不起来的类：

| 排除项 | 门禁为什么不测量它 |
| --- | --- |
| `com/magic/firework/mixin/**` | 注入运行在 Minecraft 的方法里；只有 `runServer` 或 `runClient` 能证明它。 |
| `com/magic/firework/client/mixin/**` | 同上，而且需要一个客户端。 |
| `.../client/MagicFireworkClient` | 一个 `ClientModInitializer`，只在客户端里运行。 |
| `.../client/MagicFireworkDataGenerator` | datagen 入口由 `runDatagen` 证明。 |

新类有两条路：写一个测试，或者进这张表并在上表里占一行。某条排除不再匹配任何已编译类时 `verifyCoverageScope` 会失败，因此这张表活不过它所豁免的代码。

## 写一个测试

- 测试放在 `src/test/java`，每个被测类一个文件，文件名以 `Test` 结尾。
- JUnit 5，版本由 `gradle.properties` 的 `junit_version` 决定。`fabric-loader-junit` 在第一个测试之前启动加载器，因此测试能看到映射过的 Minecraft 类、`FabricLoader`，以及真实的日志绑定。
- 它给了什么、没给什么：没有服务端、没有客户端、没有 tick 循环、不应用 mixin。需要 `Level`、注册表引导或渲染帧的测试属于 `runServer`、`runClient` 或 `runDatagen`，不在这里。
- Checkstyle 同样跑测试源集（`checkstyleTest`）：tab 缩进、英文，导入顺序是 static、`org.junit`、`net.minecraft`。
- 测试名陈述它钉住的行为。行为有意改变时，测试跟着改，理由写进 PR。

## 一次改动算完成的证据

1. 交付该提交的 `./gradlew build` 输出，包含 `coverage scope:` 那一行。
2. 在游戏里复现该行为的确切步骤——哪条命令、哪个物品、哪种世界——而不是"本地测过了"。
3. 任何可见的东西（渲染、粒子、HUD、提示框、界面）附截图或短 GIF。
4. 涉及注册、世界数据或 mixin 时，用改动之前创建的世界跑一次。

验证世界，而不是自我报告。`LOGGER.info("registered")` 只证明某一行跑过，不证明物品出现在创造模式菜单里。去把菜单打开。

优先用真实环境而不是替身：`runClient` 与 `runServer` 就是真东西，而 mock 证明不了任何会被 Minecraft API 打碎的东西。当逻辑确实难以在游戏里跑到——一个公式、一个调度器、一个 id 解析器——把它抽成一个接收原始类型、返回原始类型的普通 Java 类。那个类可测，而且是让 Minecraft 类型留在值得测的部分之外的接缝。

## 读失败信息

- `Rule violated for class com.magic.firework.X: lines covered ratio is 0.0`——`X` 没有测试，或者它的测试没走到新分支。覆盖它，或者在 `build.gradle` 里带理由排除它。
- `coverage exclusion '...' matches no compiled class`——那个类被改名或删除了。在同一次改动里修正这张表。
- `is compiled but neither measured by JaCoCo nor excluded`——某个源集编译到报告不读取的目录。把那个目录加进 `coverageClassDirs`；不要排除这个类。
