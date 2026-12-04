# Lint

[English](linting.md) | 中文

`./gradlew build` 对三个 Java 源集运行 Checkstyle，并跑一个项目一致性校验任务，因此违规在这里和 CI 都会让构建失败。除此之外没有别的 lint：`build.gradle`、JSON 与 `src/main/generated` 不在规则范围内。

```sh
./gradlew check             # verifyProject + checkstyleMain/Client/Test + tests + coverage gate
./gradlew checkstyleMain --info                 # one task, with the rule that fired
```

覆盖率不是 lint，它记录在 [`testing.md`](testing.zh.md) 里；`check` 之所以跑它，是因为忽略覆盖率的构建只报告了一半结果。

HTML 报告落在 `build/reports/checkstyle/main.html` 与 `client.html`。每条规则都报错，所以这里不存在警告，`maxWarnings = 0` 让它保持如此。

## 规则在哪里

- `config/checkstyle/checkstyle.xml` 承载每一条规则。每条规则都复述 `AGENTS.md` 已经要求的东西；没有 `AGENTS.md` 句子支撑的规则，两边都不该留。
- `build.gradle` 承载源集之间唯一的差异：id 以 `mainOnly-` 开头的模块只绑定 `src/main`，因为客户端与测试可以使用它们禁止的一切 API（`net.minecraft.client`、`Thread.sleep`、阻塞 IO 导入、`Component.literal`）。`checkstyleClient` 与 `checkstyleTest` 拿到的是匹配不到任何东西的模式，而不是规则文件的第二份副本。

## 豁免一行

把那一行包在两个注释标记之间，并在第一个里说明原因。豁免覆盖被包住的所有行上的每一条规则。

```java
// CHECKSTYLE:OFF: the mod builds every other ResourceLocation through this line.
return new ResourceLocation(MOD_ID, path);
// CHECKSTYLE:ON
```

豁免是评审人能核实的一句话。如果理由需要一整段，那错的是规则或代码，不是豁免。

## verifyProject 检查什么

下列任一项对不上，`./gradlew verifyProject` 就让构建失败，因为每一项都会造成"加载一个模组、注册成另一个"，或者不报错地跳过某个 mixin：

- `gradle.properties` 里的 `mod_id`、`fabric.mod.json` 的 `id` 与 `MagicFirework.MOD_ID`；
- 两个 mixin 配置文件名，对照 `mod_id` 与 `fabric.mod.json` 的 `mixins`；
- `com.magic.firework.mixin` 与 `com.magic.firework.client.mixin` 里的每个类，双向对照对应配置的类列表。

## 覆盖率门禁检查什么

`jacocoTestCoverageVerification` 与 `verifyCoverageScope` 决定一个类到底有没有被测量，它们的失败信息读起来与 Checkstyle 违规不同。100% 规则、排除表，以及每条信息的读法都在 [`testing.md`](testing.zh.md) 里。

## 让这份文档保持诚实

规则只与它所强制的 `AGENTS.md` 句子在同一次提交里一起改。Checkstyle 14 需要 Java 21 或更高，因此锁定版本的 `checkstyle_version` 跟随构建用的 JVM（25），而不是模组的 Java 17 目标。
