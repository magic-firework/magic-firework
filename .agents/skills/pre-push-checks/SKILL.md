---
name: pre-push-checks
description: Use before claiming a change is done, before pushing a branch, or before opening a pull request, to pick the smallest evidence set for the surfaces the change touched.
---

# Pre-push checks

The evidence requirement is stated once in the repository's `AGENTS.md`; this file only chooses the set. A claim of completion carries the commands that ran and the tail of their output, and a plan of what would pass is not a claim.

Pick the row that covers what the change touched and run only that row. Running the full build for a one-paragraph documentation edit hides which check failed and spends minutes to prove nothing extra.

| Surface the change touched | Minimum evidence |
|---|---|
| a page under `docs/`, `README.md`, `AGENTS.md`, or `comments.md` | `npm run gates` and `npm run i18n:check` |
| Java under `src/main` or `src/client` | `./gradlew test` and `npm run gates` |
| a schema, `src/main/resources/data/**`, or a content fixture | `npm run gates:content` and the fixture loop in `.github/workflows/build.yml` |
| a gate script, its test, or `package.json` | `npm run typecheck`, `npm test`, and `npm run gates` |
| more than one of the above, or any behavior change | `./gradlew build` plus every row that applies |

A gate that fails is not "fixed" by relaxing it: the change is wrong or the rule is, and the difference belongs in the commit message with the output that shows it.
