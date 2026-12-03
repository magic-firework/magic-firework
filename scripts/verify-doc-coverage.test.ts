import assert from 'node:assert/strict'
import { test } from 'node:test'
import { SCOPE_EXCLUSIONS, type ScopeExclusion } from './doc-scope.ts'
import { MANIFEST_PATH } from './verify-doc-budgets.ts'
import { PAGE } from './verify-content-tokens.ts'
import { checkCoverage, repositoryWorld, type CoverageWorld } from './verify-doc-coverage.ts'

/** A world backed by literal lists, so no repository edit can drift one of these cases. */
function worldOf(overrides: Partial<CoverageWorld> = {}): CoverageWorld {
  return {
    pages: ['README.md', 'docs/a.md', 'docs/a.zh.md', '.agents/skills/x/SKILL.md'],
    judged: ['README.md', 'docs/a.md', 'docs/a.zh.md'],
    exclusions: [{ path: '.agents/skills/**', reason: 'process files' }],
    budgets: ['docs/a.md'],
    contentPage: 'docs/a.md',
    pairingExcluded: ['README.md'],
    ...overrides,
  }
}

test('a page judged by a gate needs no exclusion', () => {
  assert.deepEqual(checkCoverage(worldOf()), [])
})

test('a page no gate reads and no exclusion records is a failure', () => {
  const issues = checkCoverage(worldOf({ pages: [...worldOf().pages, 'docs/orphan.md'] }))
  assert.equal(issues.length, 1)
  assert.match(issues[0] ?? '', /docs\/orphan\.md: no check reads this page/)
  assert.match(issues[0] ?? '', /GATE_ROOTS/)
  assert.match(issues[0] ?? '', /SCOPE_EXCLUSIONS/)
})

test('a recorded exclusion that matches no page is a failure, not a silent pass', () => {
  const exclusions: ScopeExclusion[] = [
    { path: '.agents/skills/**', reason: 'process files' },
    { path: 'docs/gone.md', reason: 'deleted page' },
  ]
  const issues = checkCoverage(worldOf({ exclusions }))
  assert.equal(issues.length, 1)
  assert.match(issues[0] ?? '', /docs\/gone\.md: SCOPE_EXCLUSIONS records a page no walk finds/)
})

test('an exclusion without a reason is a configuration error', () => {
  const exclusions: ScopeExclusion[] = [
    { path: '.agents/skills/**', reason: 'process files' },
    { path: 'docs/imported.md', reason: '   ' },
  ]
  const pages = [...worldOf().pages, 'docs/imported.md']
  const issues = checkCoverage(worldOf({ pages, exclusions }))
  assert.equal(issues.length, 1)
  assert.match(issues[0] ?? '', /docs\/imported\.md: SCOPE_EXCLUSIONS records no reason/)
})

test('a prefix exclusion covers every page below it', () => {
  const exclusions: ScopeExclusion[] = [{ path: '.agents/skills/**', reason: 'process files' }]
  const pages = ['.agents/skills/a/SKILL.md', '.agents/skills/b/references/c.md', 'docs/a.md']
  const world = { pages, exclusions, judged: ['docs/a.md'], pairingExcluded: [] }
  assert.deepEqual(checkCoverage(worldOf(world)), [])
})

test('a ceiling for a page no gate reads is a failure that names the manifest', () => {
  const issues = checkCoverage(worldOf({ budgets: ['docs/a.md', 'docs/unjudged.md'] }))
  assert.equal(issues.length, 1)
  assert.match(issues[0] ?? '', /docs\/unjudged\.md: .*records a ceiling for a page no documentation gate reads/)
  assert.ok((issues[0] ?? '').includes(MANIFEST_PATH))
})

test('the content-format page the token gate reads must be a judged page', () => {
  const issues = checkCoverage(worldOf({ contentPage: 'docs/elsewhere.md' }))
  assert.equal(issues.length, 1)
  assert.match(issues[0] ?? '', /docs\/elsewhere\.md: verify-content-tokens reads a page no documentation gate judges/)
})

test('a pairing exclusion is not a gate exclusion', () => {
  const issues = checkCoverage(worldOf({ pairingExcluded: ['README.md', 'docs/never-judged.md'] }))
  assert.equal(issues.length, 1)
  assert.match(issues[0] ?? '', /docs\/never-judged\.md: excluded from pairing, and no documentation gate reads it either/)
})

test('a pairing exclusion this repository records stays covered', () => {
  const world = worldOf()
  assert.deepEqual(checkCoverage({ ...world, pairingExcluded: [...world.pairingExcluded, 'docs/a.zh.md'] }), [])
})

test('the repository as it stands has no page between the lists', () => {
  const world = repositoryWorld()
  assert.deepEqual(checkCoverage(world), [])
  assert.ok(world.pages.length > world.judged.length, 'the exclusion list is not vacuous')
  assert.ok(world.pairingExcluded.every((page) => world.pages.includes(page)), 'every pairing exclusion names a real page')
  assert.ok(SCOPE_EXCLUSIONS.every((entry) => entry.reason.length > 0))
  assert.ok(world.judged.includes(PAGE), 'the content-format page is judged')
})
