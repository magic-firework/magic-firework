// Rule (docs/AGENTS.md, "Word budgets"): a budgeted page stays at or below its
// English word count ceiling, recorded only in scripts/doc-budgets.json. A ceiling
// is a trigger, not a verdict: this gate decides the count against the recorded
// integer and nothing else. It cannot tell a necessary paragraph from a padded
// one, it does not judge derivation against proposition, being under a ceiling
// certifies nothing, and it does not know whether the manifest still lists every
// page the root file's read-first table names. Counting is `wc -w`: whitespace
// separated tokens over the whole file, code blocks and tables included.
import { existsSync, readFileSync } from 'node:fs'
import { join } from 'node:path'
import { isMain, repoRoot, report } from './doc-scope.ts'

export const MANIFEST_PATH = 'scripts/doc-budgets.json'

export type Outcome = 'ok' | 'OVER' | 'MISS' | 'BAD'

export interface BudgetRow {
  path: string
  measured: number | null
  ceiling: number | null
  outcome: Outcome
}

/** The `wc -w` count: one token per run of non-whitespace. */
export function countWords(text: string): number {
  return text.split(/\s+/).filter(Boolean).length
}

function isCeiling(value: unknown): value is number {
  return typeof value === 'number' && Number.isInteger(value) && value > 0
}

/**
 * Judge every recorded ceiling. `read` returns the file's text, or null when the
 * path does not exist. A `BAD` ceiling is reported before the file is looked for:
 * a broken manifest stays broken whether or not the page is there.
 */
export function evaluate(
  ceilings: Record<string, unknown>,
  read: (path: string) => string | null,
): BudgetRow[] {
  const rows: BudgetRow[] = []
  for (const path of Object.keys(ceilings).sort((left, right) => left.localeCompare(right))) {
    const ceiling = ceilings[path]
    if (!isCeiling(ceiling)) {
      rows.push({ path, measured: null, ceiling: null, outcome: 'BAD' })
      continue
    }
    const text = read(path)
    if (text === null) {
      rows.push({ path, measured: null, ceiling, outcome: 'MISS' })
      continue
    }
    const measured = countWords(text)
    rows.push({ path, measured, ceiling, outcome: measured <= ceiling ? 'ok' : 'OVER' })
  }
  return rows
}

/** One repair instruction per failing row; an empty list means every page fits. */
export function checkBudgets(ceilings: Record<string, unknown>, read: (path: string) => string | null): string[] {
  const issues: string[] = []
  for (const row of evaluate(ceilings, read)) {
    if (row.outcome === 'OVER') {
      issues.push(
        `${row.path}: OVER ${row.measured} words > ceiling ${row.ceiling}; move what belongs to another home, cut the derivation around what stays, then raise the ceiling in ${MANIFEST_PATH}`,
      )
    } else if (row.outcome === 'MISS') {
      issues.push(
        `${row.path}: MISS file does not exist; if it moved or was deleted, update ${MANIFEST_PATH} in the same change`,
      )
    } else if (row.outcome === 'BAD') {
      issues.push(
        `${row.path}: BAD ceiling is not a positive integer; this is a configuration error in ${MANIFEST_PATH}, not an oversized page`,
      )
    }
  }
  return issues
}

/** The drafting view: one line per row, every outcome, for `--list`. */
export function describe(rows: BudgetRow[]): string[] {
  return rows.map((row) => {
    const measured = row.measured === null ? '-' : String(row.measured)
    const ceiling = row.ceiling === null ? '-' : String(row.ceiling)
    return `${row.outcome.padEnd(4)} ${row.path} ${measured}/${ceiling}`
  })
}

/** Read the recorded ceilings, or the reason the manifest cannot be used. */
export function readManifest(root: string = repoRoot): { ceilings: Record<string, unknown> } | { error: string } {
  const path = join(root, MANIFEST_PATH)
  if (!existsSync(path)) {
    return { error: `${MANIFEST_PATH}: manifest is missing; it is the one place a word ceiling is recorded` }
  }
  let parsed: unknown
  try {
    parsed = JSON.parse(readFileSync(path, 'utf8'))
  } catch (error) {
    const reason = error instanceof Error ? error.message : String(error)
    return { error: `${MANIFEST_PATH}: manifest does not parse (${reason})` }
  }
  const ceilings = (parsed as { ceilings?: unknown }).ceilings
  if (typeof ceilings !== 'object' || ceilings === null || Array.isArray(ceilings)) {
    return { error: `${MANIFEST_PATH}: manifest has no ceilings object; this is a configuration error, not an oversized page` }
  }
  return { ceilings: ceilings as Record<string, unknown> }
}

function diskReader(root: string): (path: string) => string | null {
  return (path) => {
    const absolute = join(root, path)
    return existsSync(absolute) ? readFileSync(absolute, 'utf8') : null
  }
}

if (isMain(import.meta.url, process.argv[1])) {
  const manifest = readManifest()
  if ('error' in manifest) {
    process.exit(report('every budgeted page is within its ceiling', [manifest.error]))
  }
  if (process.argv.slice(2).includes('--list')) {
    for (const line of describe(evaluate(manifest.ceilings, diskReader(repoRoot)))) console.log(line)
    process.exit(0)
  }
  process.exit(report('every budgeted page is within its ceiling', checkBudgets(manifest.ceilings, diskReader(repoRoot))))
}
