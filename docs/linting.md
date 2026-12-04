# Linting

English | [中文](linting.zh.md)

`./gradlew build` runs Checkstyle over all three Java source sets and a project verification task, so a violation fails the build here and in CI. Nothing else is linted: `build.gradle`, JSON, and `src/main/generated` are outside the rules.

```sh
./gradlew check             # verifyProject + checkstyleMain/Client/Test + tests + coverage gate
./gradlew checkstyleMain --info                 # one task, with the rule that fired
```

Coverage is not linting and is documented in [`testing.md`](testing.md); `check` runs it because a build that ignores coverage is a build that reports half a result.

The HTML report lands in `build/reports/checkstyle/main.html` and `client.html`. Every rule raises an error, so warnings do not exist here and `maxWarnings = 0` keeps it that way.

## Where the rules live

- `config/checkstyle/checkstyle.xml` holds every rule. Each one restates something `AGENTS.md` already requires, and a rule that no `AGENTS.md` sentence backs is a rule that belongs in neither.
- `build.gradle` holds the one difference between the source sets: the modules whose id starts with `mainOnly-` bind `src/main` only, because the client and the tests may use every API they forbid (`net.minecraft.client`, `Thread.sleep`, blocking IO imports, `Component.literal`). The `checkstyleClient` and `checkstyleTest` tasks get patterns that cannot match instead of a second copy of the rule file.

## Exempting a line

Wrap the line in the two comment markers and say why in the first one. The exemption covers every rule on the enclosed lines.

```java
// CHECKSTYLE:OFF: the mod builds every other ResourceLocation through this line.
return new ResourceLocation(MOD_ID, path);
// CHECKSTYLE:ON
```

An exemption is a statement a reviewer can check. If the reason needs a paragraph, the rule or the code is wrong, not the exemption.

## What verifyProject checks

`./gradlew verifyProject` fails the build when any of these disagree, because each one loads one mod and registers another, or skips a mixin without an error:

- the mod id in `gradle.properties` (`mod_id`), `fabric.mod.json` `id`, and `MagicFirework.MOD_ID`;
- the two mixin config filenames against `mod_id` and against `fabric.mod.json` `mixins`;
- every class in `com.magic.firework.mixin` and `com.magic.firework.client.mixin` against the class lists of the matching config, in both directions.

## What the coverage gate checks

`jacocoTestCoverageVerification` and `verifyCoverageScope` decide whether a class is measured at all, and their failures read differently from a Checkstyle violation. [`testing.md`](testing.md) holds the 100% rule, the exclusion list, and how to read each message.

## Keeping this honest

A rule changes only together with the `AGENTS.md` sentence it enforces, in the same commit. Checkstyle 14 runs on Java 21 or newer, so the pinned `checkstyle_version` follows the build JVM (25) rather than the mod's Java 17 target.
