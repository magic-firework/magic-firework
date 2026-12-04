# Testing and coverage

English | [中文](testing.zh.md)

`./gradlew build` runs the JUnit tests and then fails when any measured class is below 100% line or 100% branch coverage. The gate is part of `check`, so the command you run locally is the command CI runs.

```sh
./gradlew test                    # the tests alone
./gradlew jacocoTestReport        # build/reports/jacoco/test/html/index.html
./gradlew check                   # everything the build verifies, coverage included
./gradlew verifyCoverageScope     # only the exclusion-list hygiene check
```

Documentation has its own six checks, listed in [doc-gates.md](doc-gates.md); they run inside the same `test` task, so a broken document fails this command too.

## What the gate enforces

- `jacocoTestCoverageVerification` walks every measured class and fails below 100% lines or 100% branches. JaCoCo treats a class with no branch as fully covered, so a straight-line class only needs its lines executed.
- `verifyCoverageScope` (in `build.gradle`) is the second half. `jacocoTestCoverageVerification` cannot see a class that never reached the report, so this task fails when a compiled class is neither measured nor excluded, when an exclusion matches no class at all, or when the measured scope is empty. Its `coverage scope: N classes measured, M excluded` line is the evidence a change adds to its pull request.
- Both source sets are measured. `splitEnvironmentSourceSets()` compiles `src/main` and `src/client` into two directories and Loom hands the test task only the common one, so `build.gradle` adds the client directory to the report by hand.

## The exclusion list

`coverageExcludes` in `build.gradle` holds the classes that cannot run without the game:

| Exclusion | Why the gate does not measure it |
| --- | --- |
| `com/magic/firework/mixin/**` | The injection runs inside a Minecraft method; only `runServer` or `runClient` proves it. |
| `com/magic/firework/client/mixin/**` | The same, and it needs a client. |
| `.../client/MagicFireworkClient` | A `ClientModInitializer`, which only runs in a client. |
| `.../client/MagicFireworkDataGenerator` | The datagen entrypoint is proven by `runDatagen`. |

A new class has two options: a test, or an entry in this list with a row in the table above. `verifyCoverageScope` fails when an entry stops matching a compiled class, so the list cannot outlive the code it excuses.

## Writing a test

- Tests live in `src/test/java`, one file per class under test, and the file name ends in `Test`.
- JUnit 5, versioned by `junit_version` in `gradle.properties`. `fabric-loader-junit` boots the loader before the first test, so a test sees the mapped Minecraft classes, `FabricLoader`, and the real logging binding.
- What that gives and what it does not: no server, no client, no tick loop, no mixin application. A test that needs a `Level`, a registry bootstrap, or a rendered frame belongs in `runServer`, `runClient`, or `runDatagen`, not here.
- Checkstyle runs over the test source set too (`checkstyleTest`): tabs, English, and imports in the order static, then `org.junit`, then `net.minecraft`.
- A test name states the behavior it pins. When behavior changes on purpose, the test changes with it and the reason goes in the pull request.

## Evidence that a change is done

1. `./gradlew build` output for the commit that ships it, including the `coverage scope:` line.
2. Exact steps that reproduce the behavior in game — which command, which item, which world type — not "tested locally".
3. For anything visible (rendering, particles, HUD, tooltip, screen), a screenshot or a short GIF.
4. For registration, world data, or a mixin, one run against a world created before the change.

Verify the world, not the self-report. `LOGGER.info("registered")` proves a line ran, not that the item exists in the creative menu. Open the menu.

Prefer the real environment over a stand-in: `runClient` and `runServer` are the real thing, and a mock proves nothing that a Minecraft API call would break. When logic is genuinely hard to exercise — a formula, a scheduler, an id resolver — extract it into a plain Java class that takes primitives and returns primitives. That class is testable and is the seam that keeps Minecraft types out of the part worth testing.

## Reading a failure

- `Rule violated for class com.magic.firework.X: lines covered ratio is 0.0` — `X` has no test, or its test does not reach the new branch. Cover it, or exclude it in `build.gradle` with a reason.
- `coverage exclusion '...' matches no compiled class` — the class was renamed or deleted. Fix the list in the same change.
- `is compiled but neither measured by JaCoCo nor excluded` — a source set compiles into a directory the report does not read. Add that directory to `coverageClassDirs`; do not exclude the class.
