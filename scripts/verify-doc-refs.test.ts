import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import { test } from 'node:test'
import { repoRoot } from './doc-scope.ts'
import { checkRefs } from './verify-doc-refs.ts'

function fixture(name: string): { path: string; text: string } {
  const path = `scripts/fixtures/docs/${name}`
  return { path, text: readFileSync(join(repoRoot, path), 'utf8') }
}

test('a link and its anchor that resolve pass', () => {
  assert.deepEqual(checkRefs([fixture('refs-good.md')]), [])
})

test('a link to a missing page is reported', () => {
  const issues = checkRefs([fixture('refs-bad-missing.md')])
  assert.equal(issues.length, 1)
  assert.match(issues[0] ?? '', /refs-bad-missing\.md:3: link target missing-page\.md does not exist/)
})

test('an anchor that names no heading is reported', () => {
  const issues = checkRefs([fixture('refs-bad-anchor.md')])
  assert.equal(issues.length, 1)
  assert.match(issues[0] ?? '', /#no-such-heading names no heading in refs-target\.md/)
})

test('an external URL is not fetched and not judged', () => {
  const doc = { path: 'scripts/fixtures/docs/external.md', text: '[site](https://example.invalid/x)\n' }
  assert.deepEqual(checkRefs([doc]), [])
})
