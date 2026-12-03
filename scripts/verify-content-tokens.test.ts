import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import { test } from 'node:test'
import { repoRoot } from './doc-scope.ts'
import { checkContentFormat } from './verify-content-tokens.ts'

function fixture(name: string): { path: string; text: string } {
  const path = `scripts/fixtures/docs/${name}`
  return { path, text: readFileSync(join(repoRoot, path), 'utf8') }
}

test('a page that names every op and token passes', () => {
  const page = fixture('content-tokens-good.md')
  assert.deepEqual(checkContentFormat(page.text, page.path), [])
})

test('a missing op and a missing token are each reported', () => {
  const page = fixture('content-tokens-bad.md')
  const issues = checkContentFormat(page.text, page.path)
  assert.equal(issues.length, 2)
  assert.match(issues.join('\n'), /no longer names "call"/)
  assert.match(issues.join('\n'), /no longer states "v² \/ 0\.16"/)
})
