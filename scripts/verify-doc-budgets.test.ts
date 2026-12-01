import assert from 'node:assert/strict'
import { test } from 'node:test'
import { MANIFEST_PATH, checkBudgets, countWords, describe, evaluate } from './verify-doc-budgets.ts'

/** A reader backed by a literal table, so no fixture file can drift from the case. */
function readerOf(files: Record<string, string>): (path: string) => string | null {
  return (path) => files[path] ?? null
}

test('counting matches wc -w', () => {
  assert.equal(countWords('one two\n\nthree\tfour\n'), 4)
  assert.equal(countWords(''), 0)
  assert.equal(countWords('   \n  '), 0)
})

test('a page at or below its ceiling passes', () => {
  const ceilings = { 'a.md': 3 }
  const read = readerOf({ 'a.md': 'one two three' })
  assert.deepEqual(checkBudgets(ceilings, read), [])
  const [row] = evaluate(ceilings, read)
  assert.equal(row?.outcome, 'ok')
  assert.equal(row?.measured, 3)
  assert.equal(row?.ceiling, 3)
})

test('a page over its ceiling reports both numbers and the three steps', () => {
  const issues = checkBudgets({ 'a.md': 2 }, readerOf({ 'a.md': 'one two three' }))
  assert.equal(issues.length, 1)
  const issue = issues[0] ?? ''
  assert.match(issue, /a\.md: OVER 3 words > ceiling 2/)
  assert.match(issue, /move .* cut the derivation .* then raise the ceiling/)
  assert.ok(issue.includes(MANIFEST_PATH))
})

test('a recorded page that no longer exists is a failure, not a silent pass', () => {
  const issues = checkBudgets({ 'gone.md': 10 }, readerOf({}))
  assert.equal(issues.length, 1)
  assert.match(issues[0] ?? '', /gone\.md: MISS file does not exist/)
  assert.ok((issues[0] ?? '').includes(MANIFEST_PATH))
})

test('a ceiling that is not a positive integer is a configuration error', () => {
  const read = readerOf({ 'a.md': 'one' })
  for (const ceiling of [0, -5, '390', 3.5]) {
    const issues = checkBudgets({ 'a.md': ceiling }, read)
    assert.equal(issues.length, 1, `ceiling ${String(ceiling)} should be rejected`)
    assert.match(issues[0] ?? '', /a\.md: BAD ceiling is not a positive integer/)
    assert.match(issues[0] ?? '', /configuration error/)
    assert.ok((issues[0] ?? '').includes(MANIFEST_PATH))
  }
})

test('the drafting view reports every row and never throws', () => {
  const ceilings = { 'ok.md': 2, 'over.md': 1, 'gone.md': 5, 'bad.md': 0 }
  const read = readerOf({ 'ok.md': 'one two', 'over.md': 'one two three' })
  const rows = evaluate(ceilings, read)
  assert.deepEqual(
    rows.map((row) => `${row.path} ${row.outcome}`),
    ['bad.md BAD', 'gone.md MISS', 'ok.md ok', 'over.md OVER'],
  )
  assert.equal(describe(rows).length, 4)
  assert.deepEqual(describe(rows).slice(0, 2), ['BAD  bad.md -/-', 'MISS gone.md -/5'])
  assert.equal(checkBudgets(ceilings, read).length, rows.filter((row) => row.outcome !== 'ok').length)
})
