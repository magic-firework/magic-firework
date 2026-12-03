import assert from 'node:assert/strict'
import { mkdirSync, mkdtempSync, readFileSync, writeFileSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
import { test } from 'node:test'
import { repoRoot } from './doc-scope.ts'
import { checkEmptyCatch, fingerprint } from './verify-empty-catch.ts'

const FIXTURE = 'scripts/fixtures/java/Fixture.java'
const SOURCE = 'src/main/java/com/example/Fixture.java'

function workspace(java: string, entries: unknown[] = []): string {
  const root = mkdtempSync(join(tmpdir(), 'empty-catch-'))
  mkdirSync(join(root, 'src/main/java/com/example'), { recursive: true })
  mkdirSync(join(root, 'scripts'), { recursive: true })
  writeFileSync(join(root, SOURCE), java)
  writeFileSync(join(root, 'scripts/empty-catch.baseline.json'), JSON.stringify({ version: 1, rule: 'empty-catch', entries }, null, 2))
  return root
}

function fixture(): string {
  return readFileSync(join(repoRoot, FIXTURE), 'utf8')
}

test('an empty catch with no explanation is reported', () => {
  const issues = checkEmptyCatch(workspace(fixture()))
  assert.equal(issues.length, 1)
  assert.match(issues[0] ?? '', /Fixture\.java:10: empty catch must name the error/)
})

test('an empty catch named ignored with a reason passes', () => {
  const java = fixture().replace('catch (IOException failure) {\n\t\t}', 'catch (IOException ignored) {\n\t\t\t// Nothing to do: the caller reports it.\n\t\t}')
  assert.deepEqual(checkEmptyCatch(workspace(java)), [])
})

test('a baseline entry with the same condition is exempt', () => {
  const entry = { path: SOURCE, ordinal: 0, condition: fingerprint('IOException failure') }
  assert.deepEqual(checkEmptyCatch(workspace(fixture(), [entry])), [])
})

test('changing the catch header makes the clause a new violation', () => {
  const entry = { path: SOURCE, ordinal: 0, condition: fingerprint('IOException other') }
  const issues = checkEmptyCatch(workspace(fixture(), [entry]))
  assert.equal(issues.length, 1)
})

test('a catch with a statement is out of scope even without a reason', () => {
  const java = fixture().replace('catch (IOException failure) {\n\t\t}', 'catch (IOException failure) {\n\t\t\tthrow new IllegalStateException(failure);\n\t\t}')
  assert.deepEqual(checkEmptyCatch(workspace(java)), [])
})
