# Lint

[English](linting.md) | 中文

`./gradlew build` 对三个 Java 源集运行 Checkstyle，跑一个项目一致性校验任务，并跑一个测试门禁去管 Checkstyle 看不见的那条规则，因此违规在这里和 CI 都会让构建失败。除此之外没有别的 lint：`build.gradle`、JSON 与 `src/main/generated` 不在规则范围内。

```sh
./gradlew check             # verifyProject + checkstyleMain/Client/Test + tests + coverage gate
./gradlew checkstyleMain --info                 # one task, with the rule that fired
```

覆盖率不是 lint，它记录在 [testing.md](testing.zh.md) 里；`check` 之所以跑它，是因为忽略覆盖率的构建只报告了一半结果。

HTML 报告落在 `build/reports/checkstyle/main.html` 与 `client.html`。每条规则都报错，所以这里不存在警告，`maxWarnings = 0` 让它保持如此。

## 规则在哪里

- `config/checkstyle/checkstyle.xml` 承载 Checkstyle 能从语法树判断的每一条规则。每条规则都复述 `AGENTS.md` 已经要求的东西；没有 `AGENTS.md` 句子支撑的规则，两边都不该留。
- 有一条规则不在那个文件里：空 `catch`，因为解释它的注释不是语法。它由 `src/test/java/com/magic/firework/docs` 里的 `VerifyEmptyCatch` 负责，因此一条规则只有一个归属。
- `build.gradle` 承载源集之间唯一的差异：id 以 `mainOnly-` 开头的模块只绑定 `src/main`，因为客户端与测试可以使用它们禁止的一切 API（`net.minecraft.client`、`Thread.sleep`、阻塞 IO 导入、`Component.literal`）。`checkstyleClient` 与 `checkstyleTest` 拿到的是匹配不到任何东西的模式，而不是规则文件的第二份副本。

## 空 catch

函数体里没有任何语句的 `catch` 必须说明为什么什么都不需要做，而参数名是这句话的前半截。`VerifyEmptyCatch` 在 `./gradlew test` 里跑遍 `src` 下的每个 `.java` 文件，形状不对就失败：

```java
try {
	stream.close();
} catch (IOException ignored) {
	// the caller reports the outcome, so a failed close changes nothing it reads
}
```

参数名是 `ignored`，注释写明为什么这个失败不需要处理。带任何语句的函数体不在范围内，哪怕它只是打日志也一样，因为处理器该做什么由 [failure-handling.md](failure-handling.zh.md) 规定。这条规则没有基线，也没有豁免标记：代码树里本来就没有违例，新出现的一处会像其他门禁一样让构建失败。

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

`jacocoTestCoverageVerification` 与 `verifyCoverageScope` 决定一个类到底有没有被测量，它们的失败信息读起来与 Checkstyle 违规不同。100% 规则、排除表，以及每条信息的读法都在 [testing.md](testing.zh.md) 里。

## 让这份文档保持诚实

规则只与它所强制的 `AGENTS.md` 句子在同一次提交里一起改。Checkstyle 14 需要 Java 21 或更高，因此锁定版本的 `checkstyle_version` 跟随构建用的 JVM（25），而不是模组的 Java 17 目标。
