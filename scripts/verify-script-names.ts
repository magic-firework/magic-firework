// Rule (docs/AGENTS.md, writing rule 3): the command table in AGENTS.md is the
// only place a command is named. This gate keeps that table and package.json
// from drifting: every command in the table must exist, and every npm script
// must either appear in the table or be called by one that does. `i18n:list` and
// `i18n:write` are owned by docs/i18n/README.md instead. Gradle tasks are out of
// scope: Gradle decides which tasks exist.
import { existsSync, readFileSync } from 'node:fs'
import { join } from 'node:path'
import { isMain, repoRoot, report } from './doc-scope.ts'

/** Scripts documented by another page, so the command table need not repeat them. */
export const OWNED_ELSEWHERE = new Set(['i18n:list', 'i18n:write'])

interface Package {
  scripts?: Record<string, string>
}

function commandCells(markdown: string): string[] {
  const lines = markdown.split('\n')
  const start = lines.findIndex((line) => line.trim() === '## Commands')
  const cells: string[] = []
  if (start < 0) return cells
  for (const line of lines.slice(start + 1)) {
    if (line.startsWith('## ')) break
    if (!line.trimStart().startsWith('|')) continue
    for (const match of line.matchAll(/`([^`]+)`/g)) {
      if (match[1]) cells.push(match[1].trim())
    }
  }
  return cells
}

export function checkScriptNames(root: string = repoRoot): string[] {
  const issues: string[] = []
  const pkgPath = join(root, 'package.json')
  const agentsPath = join(root, 'AGENTS.md')
  if (!existsSync(pkgPath) || !existsSync(agentsPath)) {
    return [`${existsSync(pkgPath) ? 'AGENTS.md' : 'package.json'} is missing`]
  }
  const pkg = JSON.parse(readFileSync(pkgPath, 'utf8')) as Package
  const scripts = pkg.scripts ?? {}
  const cells = commandCells(readFileSync(agentsPath, 'utf8'))

  const tableScripts = new Set<string>()
  for (const cell of cells) {
    const long = /^npm run ([\w:.-]+)$/.exec(cell)
    const short = /^npm ([\w:.-]+)$/.exec(cell)
    const name = long?.[1] ?? (short?.[1] && short[1] in scripts ? short[1] : undefined)
    if (name) {
      tableScripts.add(name)
      if (!(name in scripts)) issues.push(`AGENTS.md:${name}: package.json has no script "${name}"`)
    }
    const py = /^python3 (\S+\.py)$/.exec(cell)
    if (py?.[1] && !existsSync(join(root, py[1]))) {
      issues.push(`AGENTS.md:${py[1]}: the command table names a script that does not exist`)
    }
  }

  const reached = new Set<string>()
  const visit = (name: string): void => {
    const body = scripts[name] ?? ''
    for (const match of body.matchAll(/npm run ([\w:.-]+)/g)) {
      const callee = match[1]
      if (!callee || reached.has(callee) || tableScripts.has(callee)) continue
      reached.add(callee)
      visit(callee)
    }
  }
  for (const name of tableScripts) visit(name)

  for (const name of Object.keys(scripts).sort((left, right) => left.localeCompare(right))) {
    if (tableScripts.has(name) || reached.has(name) || OWNED_ELSEWHERE.has(name)) continue
    issues.push(`AGENTS.md: script "${name}" is missing from the command table`)
  }
  return issues
}

if (isMain(import.meta.url, process.argv[1])) {
  process.exit(report('the command table and package.json agree', checkScriptNames()))
}
