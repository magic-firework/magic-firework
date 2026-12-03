// Rule (docs/AGENTS.md, ownership "Content format semantics"): the JSON Schemas own
// the shape and docs/content-format.md owns the meaning. This gate decides presence
// only: every op the parser accepts is named in the page, and the height formula, both
// flight directions, and the collision sentence survive an edit. It cannot tell
// whether a sentence explains the op it names, and a page that passes is not thereby
// a correct contract.
import { existsSync, readFileSync } from 'node:fs'
import { isAbsolute, join } from 'node:path'
import { isMain, repoRoot, report } from './doc-scope.ts'

/** The page whose meaning this gate guards; the CLI may be pointed at a copy. */
export const PAGE = 'docs/content-format.md'

/** One whole-word pattern per op the parser accepts. */
export const OPS: Readonly<Record<string, RegExp>> = {
  launch: /\blaunch\b/,
  wait: /\bwait\b/,
  burst: /\bburst\b/,
  spawn: /\bspawn\b/,
  call: /\bcall\b/,
  sound: /\bsound\b/,
  light: /\blight\b/,
  end: /\bend\b/,
}

export const TOKENS = ['flight.ticks', 'flight.direction.yaw', 'flight.direction.pitch', 'v² / 0.16', 'Hitting a block ends the current']

/** A missing op or token is the failure mode a semantic page reaches by deletion. */
export function checkContentFormat(text: string, path: string = PAGE): string[] {
  const issues: string[] = []
  for (const [op, pattern] of Object.entries(OPS)) {
    if (!pattern.test(text)) issues.push(`${path}: the op table no longer names "${op}"`)
  }
  for (const token of TOKENS) {
    if (!text.includes(token)) issues.push(`${path}: the contract no longer states "${token}"`)
  }
  return issues
}

if (isMain(import.meta.url, process.argv[1])) {
  const target = process.argv[2] ?? PAGE
  const abs = isAbsolute(target) ? target : join(repoRoot, target)
  if (!existsSync(abs)) {
    process.exit(report('the meaning of the content format is stated', [`${target}: no such file`]))
  }
  process.exit(report('the meaning of the content format is stated', checkContentFormat(readFileSync(abs, 'utf8'), target)))
}
