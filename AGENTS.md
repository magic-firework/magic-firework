# Agent instructions

This file carries what every session needs: the evidence requirement, the command table, and what to read before touching a surface. Everything else is one link away.

## Evidence

A claim that work is done is accepted only when it attaches the commands and their output. A restatement, a summary, or a plan of what would pass is not evidence; a reviewer treats it as a missing submission rather than a weaker one.

## Commands

| Command | What it proves |
|---|---|
| `npm run gates` | documentation style, comments, links, paragraph wrapping, code blocks, the command table, and the empty-catch rule |
| `npm run gates:content` | shipped and fixture content against the schemas |
| `npm run i18n:check` | every documentation pair is complete, consistent, and recorded |
| `npm test` | the gates' own counter-example tests |
| `npm run typecheck` | the TypeScript gates compile |
| `./gradlew test` | the Java suite still passes |

## Read before you change

| If you change | Read first |
|---|---|
| a page under `docs/` | `docs/AGENTS.md` |
| a comment or a file header | `docs/AGENTS.md` |
| a parse, network, persistence, or limit boundary | `docs/defensive-patterns/general.md` |
| anything, before claiming done | `.agents/skills/pre-push-checks/SKILL.md` |
