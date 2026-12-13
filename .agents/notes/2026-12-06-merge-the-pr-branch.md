# Merge the PR branch into the documentation branch

English | [中文](2026-12-06-merge-the-pr-branch.zh.md)

This record settles how the two halves of this repository became one branch: the documentation corpus with its Java gates on one side, the content system with its Node and Python gates on the other. It belongs to the toolchain area and is written 2026-12-06; which documents arrive is [the surplus-document record](docs/2026-12-06-surplus-documents.md), and which gates exist is [the gate record](docs/2026-12-06-doc-gate-family-verdicts.md).

## Problem

`docs/word-ceilings` was rebuilt from the scaffold: eighteen commits of rulebook, ten documentation gates as Java tests, and no content. `origin/docs/word-ceilings` is the pull request branch: a hundred and ten commits carrying the whole mod, the same documentation gates written as TypeScript and Python scripts, and its own `build.gradle`. One of the two has to become the branch, and a reader who lands on the wrong one sees a mod with no rules or rules with no mod.

## Decision

Merge `origin/docs/word-ceilings` into `docs/word-ceilings`, resolve every conflict in favour of this branch's rulebook, and require a green `./gradlew build` at the tip. No force-push and no rebase: the pull request keeps its hundred and ten commits, and the eighteen local commits keep their history.

The merge resolution itself carries four deletions, because leaving them for later would leave a second host in the tree:

- The TypeScript gates under `scripts/`, `package.json` and `tsconfig.json` leave. `./gradlew test` is the only documentation host; two implementations of one rule set is the drift this repository exists to avoid.
- The Python content validator leaves with them.
- Five skills and three documents the surplus-document record has already judged NOT-TAKEN leave again.
- The remote build additions do not arrive: Error Prone, dependency locking, the Spotless ratchet, `-Pmod_version`, and a coverage floor expressed as 45% of instructions. The first four contradict stored rules — every version lives in `gradle.properties`, the tree is formatted, not ratcheted — and the fifth measures a different thing from the per-class line and branch gate that replaced it.

Coverage is partitioned rather than measured everywhere. A class that cannot execute outside a running client or server is excluded in `build.gradle` with the reason written above its entry, and everything else stays at 100% of lines and branches. `verifyCoverageScope` fails on an exclusion that matches no class, so an exclusion cannot outlive its reason.

Two remote-only pages arrive and the other twelve do not, per the surplus-document record. The content schemas under `src/main/resources/schemas` stay as the format's documentation; nothing validates content JSON after the Python validator leaves, and a Java gate over the schemas is the named follow-up, not part of this change.

`./gradlew runGameTest` is documented and also attached to `check`, so `./gradlew build` boots the test server once; the game files are already a build dependency, so the run adds time, not a new download.

## Alternatives considered

- Force-push the eighteen local commits over the pull request: it loses a hundred and ten commits of reviewable history to save one merge commit, and the reviewer loses the ability to see what the merge changed.
- Rebase the local commits onto the remote: the local tree is a from-scratch rebuild that shares only the scaffold with the remote, so every rebased commit conflicts on every document; a merge states the resolution once, in one commit, which is where a reviewer looks for it.
- Take the remote's build because the arriving code was written against it: it would carry Error Prone, locking, the ratchet and a version passed on the command line, and each of those is a rule this branch states the opposite of. A build is the cheapest thing to reconcile; a rule set is the most expensive thing to hold in two versions.
- Keep both gate hosts and let each own a subset: the two implementations already disagree in small ways, and every new rule then has to be written twice or silently exist in one host only.
- Measure everything at 100%: a renderer, a recipe and a block entity cannot execute in a JUnit test, so the gate would either fail forever or be lowered for everything.
