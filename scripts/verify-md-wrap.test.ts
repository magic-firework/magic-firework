import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import { test } from 'node:test'
import { repoRoot } from './doc-scope.ts'
import { checkFiles } from './verify-md-wrap.ts'

function fixture(name: string): { path: string; text: string } {
  const path = `scripts/fixtures/docs/${name}`
  return { path, text: readFileSync(join(repoRoot, path), 'utf8') }
}

test('a paragraph on one source line passes', () => {
  assert.deepEqual(checkFiles([fixture('wrap-good.md')]), [])
})

test('a wrapped paragraph is reported with its line', () => {
  const issues = checkFiles([fixture('wrap-bad.md')])
  assert.equal(issues.length, 1)
  assert.match(issues[0] ?? '', /wrap-bad\.md:3: paragraph spans 2 lines/)
})
