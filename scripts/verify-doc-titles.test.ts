import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import { test } from 'node:test'
import { repoRoot } from './doc-scope.ts'
import { checkTitles } from './verify-doc-titles.ts'

function fixture(name: string): { path: string; text: string } {
  const path = `scripts/fixtures/docs/${name}`
  return { path, text: readFileSync(join(repoRoot, path), 'utf8') }
}

test('a heading equal to the file name passes', () => {
  assert.deepEqual(checkTitles([fixture('title-good.md')]), [])
})

test('a descriptive heading is reported with its line', () => {
  const issues = checkTitles([fixture('title-bad.md')])
  assert.equal(issues.length, 1)
  assert.match(issues[0] ?? '', /title-bad\.md:1: first heading is "Some descriptive title"; expected "title-bad\.md"/)
})

test('a page with no heading is reported', () => {
  const issues = checkTitles([{ path: 'docs/empty.md', text: 'just a paragraph\n' }])
  assert.equal(issues.length, 1)
  assert.match(issues[0] ?? '', /empty\.md:1: page has no heading; expected # empty\.md/)
})
