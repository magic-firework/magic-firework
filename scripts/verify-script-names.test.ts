import assert from 'node:assert/strict'
import { mkdtempSync, writeFileSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
import { test } from 'node:test'
import { checkScriptNames } from './verify-script-names.ts'

function workspace(scripts: Record<string, string>, rows: string[]): string {
  const root = mkdtempSync(join(tmpdir(), 'script-names-'))
  writeFileSync(join(root, 'package.json'), JSON.stringify({ scripts }, null, 2))
  writeFileSync(join(root, 'AGENTS.md'), `# Agent instructions\n\n## Commands\n\n| Command | What it proves |\n|---|---|\n${rows.join('\n')}\n`)
  return root
}

test('a table that names every leaf script passes', () => {
  const root = workspace(
    { gates: 'npm run verify:md-wrap', 'verify:md-wrap': 'node scripts/verify-md-wrap.ts', 'i18n:list': 'node scripts/i18n/list.ts' },
    ['| `npm run gates` | everything |'],
  )
  assert.deepEqual(checkScriptNames(root), [])
})

test('a script missing from the table is reported', () => {
  const root = workspace({ gates: 'true', orphan: 'true' }, ['| `npm run gates` | everything |'])
  const issues = checkScriptNames(root)
  assert.equal(issues.length, 1)
  assert.match(issues[0] ?? '', /script "orphan" is missing from the command table/)
})

test('a table command with no script is reported', () => {
  const root = workspace({ gates: 'true' }, ['| `npm run gates` | everything |', '| `npm run missing` | nothing |'])
  const issues = checkScriptNames(root)
  assert.equal(issues.length, 1)
  assert.match(issues[0] ?? '', /package\.json has no script "missing"/)
})
