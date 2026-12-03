// Rule (docs/defensive-patterns/general.md, "Account for every discarded input";
// enforced here at the syntax level): a catch clause with no statements must name
// the discarded error `ignored` and say in a comment why nothing is required.
// Anything with a statement is out of scope even when it only logs, and
// try-with-resources is not covered. A baseline entry exempts one existing clause,
// fingerprinted by path, position in the file, and the catch header, so editing the
// header or adding a statement counts as a new violation.
import { createHash } from 'node:crypto'
import { existsSync, readFileSync, readdirSync, statSync } from 'node:fs'
import { join, relative, sep } from 'node:path'
import { isMain, repoRoot, report } from './doc-scope.ts'

export interface BaselineEntry {
  path: string
  ordinal: number
  condition: string
}

interface Baseline {
  version: number
  rule: string
  entries: BaselineEntry[]
}

const BASELINE_PATH = 'scripts/empty-catch.baseline.json'

/** Replace comments and string/char literals with spaces, keeping every offset. */
function mask(text: string): string {
  const out = text.split('')
  let i = 0
  while (i < text.length) {
    const here = text[i]
    const next = text[i + 1]
    if (here === '/' && next === '/') {
      while (i < text.length && text[i] !== '\n') out[i++] = ' '
      continue
    }
    if (here === '/' && next === '*') {
      out[i++] = ' '
      out[i++] = ' '
      while (i < text.length && !(text[i] === '*' && text[i + 1] === '/')) {
        if (text[i] !== '\n') out[i] = ' '
        i++
      }
      if (i < text.length) {
        out[i++] = ' '
        out[i++] = ' '
      }
      continue
    }
    if (here === '"' || here === "'") {
      const quote = here
      i++
      while (i < text.length && text[i] !== quote && text[i] !== '\n') {
        if (text[i] === '\\') {
          out[i] = ' '
          i++
        }
        if (i < text.length) out[i++] = ' '
      }
      i++
      continue
    }
    i++
  }
  return out.join('')
}

export function fingerprint(header: string): string {
  return createHash('sha256').update(header.replace(/\s+/g, ' ').trim()).digest('hex').slice(0, 8)
}

function lineAt(text: string, offset: number): number {
  return text.slice(0, offset).split('\n').length
}

function parameterName(header: string): string {
  const match = /([A-Za-z_$][\w$]*)\s*$/.exec(header)
  return match?.[1] ?? ''
}

function javaFiles(dir: string, root: string, out: string[]): void {
  if (!existsSync(dir)) return
  for (const name of readdirSync(dir).sort((left, right) => left.localeCompare(right))) {
    const abs = join(dir, name)
    if (statSync(abs).isDirectory()) javaFiles(abs, root, out)
    else if (name.endsWith('.java')) out.push(relative(root, abs).split(sep).join('/'))
  }
}

export function checkEmptyCatch(root: string = repoRoot): string[] {
  const issues: string[] = []
  const baselinePath = join(root, BASELINE_PATH)
  const baseline: Baseline = existsSync(baselinePath)
    ? (JSON.parse(readFileSync(baselinePath, 'utf8')) as Baseline)
    : { version: 1, rule: 'empty-catch', entries: [] }
  const exempt = new Set(baseline.entries.map((entry) => `${entry.path}#${entry.ordinal}#${entry.condition}`))

  const files: string[] = []
  javaFiles(join(root, 'src'), root, files)
  for (const path of files) {
    const text = readFileSync(join(root, path), 'utf8')
    const masked = mask(text)
    const catchPattern = /\bcatch\s*\(([^)]*)\)\s*\{/g
    let ordinal = 0
    for (let match = catchPattern.exec(masked); match; match = catchPattern.exec(masked)) {
      const open = match.index + match[0].length - 1
      let depth = 0
      let close = open
      for (let i = open; i < masked.length; i++) {
        if (masked[i] === '{') depth++
        if (masked[i] === '}') {
          depth--
          if (depth === 0) {
            close = i
            break
          }
        }
      }
      const header = match[1] ?? ''
      const body = text.slice(open + 1, close)
      const statements = (masked.slice(open + 1, close).match(/[^\s;]/g) ?? []).length
      const index = ordinal++
      if (statements > 0) continue
      const condition = fingerprint(header)
      if (exempt.has(`${path}#${index}#${condition}`)) continue
      const compliant = parameterName(header) === 'ignored' && /\/\/|\/\*/.test(body)
      if (compliant) continue
      const line = lineAt(text, match.index)
      issues.push(
        `${path}:${line}: empty catch must name the error \`ignored\` and say why nothing is required (condition ${condition})`,
      )
    }
  }
  return issues
}

if (isMain(import.meta.url, process.argv[1])) {
  process.exit(report('empty catch clauses explain themselves', checkEmptyCatch()))
}
