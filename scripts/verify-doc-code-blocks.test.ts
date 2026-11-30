import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import { test } from 'node:test'
import { repoRoot } from './doc-scope.ts'
import { checkFiles } from './verify-doc-code-blocks.ts'

function fixture(name: string): { path: string; text: string } {
  const path = `scripts/fixtures/docs/${name}`
  return { path, text: readFileSync(join(repoRoot, path), 'utf8') }
}

test('json, yaml, and bash blocks that parse pass', () => {
  assert.deepEqual(checkFiles([fixture('blocks-good.md')]), [])
})

test('an unverifiable fence language is reported', () => {
  const issues = checkFiles([fixture('blocks-bad-lang.md')])
  assert.equal(issues.length, 1)
  assert.match(issues[0] ?? '', /blocks-bad-lang\.md:3: fenced block language "text" is not verifiable/)
})

test('broken json is reported', () => {
  const issues = checkFiles([fixture('blocks-bad-json.md')])
  assert.equal(issues.length, 1)
  assert.match(issues[0] ?? '', /json does not parse/)
})

test('a bash syntax error is reported', () => {
  const issues = checkFiles([fixture('blocks-bad-bash.md')])
  assert.equal(issues.length, 1)
  assert.match(issues[0] ?? '', /bash -n rejected the block/)
})
