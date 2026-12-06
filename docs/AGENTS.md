# AGENTS.md — the documentation standard

This file decides where a fact lives, what a package README owes its reader, and how a document is written. The root [AGENTS.md](../AGENTS.md) holds the standing orders; [doc-gates.md](doc-gates.md) lists the checks that enforce the mechanical half; [i18n/README.md](i18n/README.md) defines the bilingual pair.

## One home per fact

| Tier | Job | Does not belong there |
| --- | --- | --- |
| Root `AGENTS.md` | Entry point: the project summary, the build commands, the document map, and the standing orders an agent needs in every session, one to three lines each, linking its home | Stories, worked examples, restatement of a linked home |
| `docs/` | How-tos and standards: [testing.md](testing.md), [linting.md](linting.md), [failure-handling.md](failure-handling.md), these documentation rules, [doc-gates.md](doc-gates.md), the [bilingual contract](i18n/README.md) | Standing orders the root file already carries |
| [architecture.md](architecture.md), [content-format.md](content-format.md) | Module layering and its seams; the content format a data pack author reads | Code a class list already states, a restated package contract |
| Package `README.md` | The package's contract: configuration, semantics, limitations, extension points, Model Experience | Comment or JSDoc restatement, generated-catalog restatement, another package's business |
| `.agents/notes/` | Decision records: the problem, the decision, the alternatives that lost | Migration plans and checklists once the decision shipped |
| `.agents/skills/` | Reusable workflows with their templates | Product or runtime contracts, which belong beside the code |
| `src/main/generated/` | Datagen output | Hand edits of any kind |

## The package contract README

Every package under `src/main/java` and `src/client/java` has a `README.md` beside its classes, and the doc gate fails without it. The six sections appear in this fixed order:

- `## Summary` — at most 100 words on what a reader can do with the package.
- `## Configuration` — the fields it accepts, or the sentence that it accepts none.
- `## Semantics` — behaviour a reader cannot infer from type names, including the side and the thread where they matter.
- `## Extension Points` — where new content is added, named precisely enough to edit without reading the package twice.
- `## Limitations` — current constraints, one bullet each; a package with none registers that in `PackageContracts`.
- `## Model Experience` — what an agent sees before editing here.

Three things never appear in a package README: a restatement of the comments or JSDoc in the package, a restatement of a generated catalog such as an event or tool table, and another package's business. Each has its own owner, and a second copy drifts from the first.

One package name may own two directories: `splitEnvironmentSourceSets()` lets `com.magic.firework.client` and its `screen` subpackage hold server-safe classes in `src/main/java` and client-only ones in `src/client/java`. Both directories carry a six-section README, and `PackageContracts.TERSE` names the package once, with a reason covering both.

`## Model Experience` answers what the agent needs, not what the game does. A package with agent-visible context writes the three blocks `#### What an agent reads`, `#### What an agent must be told`, and `#### What the code already states`. A package without that context writes one sentence, and the reason lives in `PackageContracts.TERSE` so a missing section cannot pose as an exemption.

## Writing rules

- Document current state. History belongs in commits, decisions records, and the pull request body.
- One paragraph per physical line; the line-wrap gate enforces it.
- Link to the owner of a fact instead of restating it.
- A folder is reached through its map page: `docs/AGENTS.md` indexes `docs/`, and a subfolder carries a `README.md` listing every page it holds.
- A link's text is prose, not inline code: a file name inside the brackets is written without backticks, so a link never renders in the code color.
- Never edit `src/main/generated`; change the generator and run `./gradlew runDatagen`.
- Add a language pair in the same change as the English text; see [i18n/README.md](i18n/README.md).

## Wordcount budgets

Every document has a ceiling in `DocBudgets`, and the budget gate fails on an unregistered document or an exceeded ceiling. A ceiling measures the English side in words; a Chinese counterpart inherits the same number and is not measured again. When a document goes over, work in this order:

1. Relocate content that belongs to another tier, leaving one line and a link.
2. Condense content that belongs here.
3. Raise the ceiling only when the words need the space, and justify the diff.

A ceiling is a guardrail, not a reduction target. A document at or under target keeps its headroom.

## The slop checklist

- Duplicated rules: grep a distinctive phrase, keep one home, link the rest.
- History outside its tier: state the current fact, link the decision that explains it.
- Restated catalogs and inventories when source or a generator is authoritative.
- Reasoning transcripts: the path used to derive an answer, rather than the answer.
- Paragraph walls and emphasis inflation: split the wall, reserve emphasis for the clause that changes behaviour.

## Prose, comments, and names

- A comment states a fact the code cannot: the unit, the valid range, the side, the thread, how long a value lives. It never narrates the change that produced it and never mentions a pull request or an issue.
- A comment that can be deleted without losing a fact is deleted. Restating the code in prose is noise.
- Delete scaffold comments as the code they describe becomes real.
- Indentation is tabs; every file ends with exactly one newline.
- English, sentence case, for anything a player sees; `camelCase` methods, `PascalCase` types, lowercase `snake_case` registry paths.
- Every player-visible string is a translation key in `assets/magic-firework/lang/en_us.json`, added with the code that uses it.
