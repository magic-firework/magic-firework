# Linting

English | [中文](linting.zh.md)

`./gradlew build` runs Checkstyle and Spotless over all three Java source sets, a project verification task, and one test gate for the rule Checkstyle cannot see, so a violation fails the build here and in CI. Nothing else is linted: `build.gradle`, JSON, and `src/main/generated` are outside the rules.

```sh
./gradlew check             # verifyProject + checkstyle + spotlessCheck + tests + coverage gate
./gradlew checkstyleMain --info                 # one task, with the rule that fired
./gradlew spotlessApply     # rewrite the tree into the canonical form
```

Coverage is not linting and is documented in [testing.md](testing.md); `check` runs it because a build that ignores coverage is a build that reports half a result.

The HTML report lands in `build/reports/checkstyle/main.html` and `client.html`. Every rule raises an error, so warnings do not exist here and `maxWarnings = 0` keeps it that way.

## Where the rules live

- `config/checkstyle/checkstyle.xml` holds the rules Checkstyle judges from the syntax tree: naming, imports, braces, banned APIs, the end-of-file rules, and the one difference between the source sets below. Each one restates something `AGENTS.md` already requires, and a rule that no `AGENTS.md` sentence backs is a rule that belongs in neither.
- `config/eclipse-formatter.xml` is the canonical wrapping and indentation, and Spotless enforces it. `LineLength`, `Indentation`, and the tab check left `checkstyle.xml` when the formatter took over, because a rule the formatter can rewrite should not fail twice; a line the formatter would join is a formatting failure, not a style opinion.
- One rule is not in `checkstyle.xml` either: the empty catch, because the comment that explains it is not syntax. `VerifyEmptyCatch` in `src/test/java/com/magic/firework/docs` owns it, so one rule has one owner.
- `build.gradle` holds the one difference between the source sets: the modules whose id starts with `mainOnly-` bind `src/main` only, because the client and the tests may use every API they forbid (`net.minecraft.client`, `Thread.sleep`, blocking IO imports, `Component.literal`). The `checkstyleClient` and `checkstyleTest` tasks get patterns that cannot match instead of a second copy of the rule file.

## Spotless

`spotlessCheck` runs inside `./gradlew check`, and it fails when a file is not in the form the profile asks for: tabs, a four-space tab width, and a split at 120 columns. Comments are never reflowed, and a line that is already wrapped stays wrapped.

```sh
./gradlew spotlessCheck     # what CI runs; changes nothing
./gradlew spotlessApply     # rewrite the tree, then review the diff
```

The profile is an Eclipse formatter profile, so an editor using Eclipse's formatter with `config/eclipse-formatter.xml` produces the same bytes. A formatting failure is fixed by running `spotlessApply`, never by widening the formatter: the diff of that run is the reviewable statement that nothing but whitespace moved.

## The empty catch

A `catch` clause whose body holds no statement has to say why nothing is required, and the parameter name is the first half of that sentence. `VerifyEmptyCatch` runs inside `./gradlew test` over every `.java` file under `src` and fails a clause that breaks the shape:

```java
try {
	stream.close();
} catch (IOException ignored) {
	// the caller reports the outcome, so a failed close changes nothing it reads
}
```

The parameter is `ignored`, and the comment states why the failure needs no handling. A clause holding any statement is out of scope, even when it only logs, because [failure-handling.md](failure-handling.md) governs what a handler does. There is no baseline and no exemption marker: the tree carries no violation, and a new one fails the build like any other gate.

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

`jacocoTestCoverageVerification` and `verifyCoverageScope` decide whether a class is measured at all, and their failures read differently from a Checkstyle violation. [testing.md](testing.md) holds the 100% rule, the exclusion list, and how to read each message.

## Keeping this honest

A rule changes only together with the `AGENTS.md` sentence it enforces, in the same commit. Checkstyle 14 runs on Java 21 or newer, so the pinned `checkstyle_version` follows the build JVM (25) rather than the mod's Java 17 target. Both versions live in `gradle.properties`, never inline in `build.gradle`.
