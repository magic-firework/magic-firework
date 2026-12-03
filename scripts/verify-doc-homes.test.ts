import assert from 'node:assert/strict'
import { posix } from 'node:path'
import { test } from 'node:test'
import { type HomeTree, checkHomes } from './verify-doc-homes.ts'

/** An ownership page whose Home column carries the cells under test. */
function ownership(homeCells: string[]): string {
  const rows = homeCells.map((cell) => `| a fact | ${cell} | elsewhere |`).join('\n')
  return `# AGENTS.md\n\n## Ownership\n\n| Fact | Home | Never stated in |\n|---|---|---|\n${rows}\n`
}

/** A tree backed by literal files, so no fixture can drift from the case. */
function treeOf(files: Record<string, string>): HomeTree {
  const dirs = new Set<string>()
  for (const path of Object.keys(files)) {
    for (let dir = posix.dirname(path); dir !== '.' && !dirs.has(dir); dir = posix.dirname(dir)) dirs.add(dir)
  }
  return {
    text: (path) => files[path] ?? null,
    kind: (path) => (path in files ? 'file' : dirs.has(path) ? 'dir' : null),
  }
}

/** The in-scope page list a fixture stands for, judged against its own tree. */
function judge(files: Record<string, string>): string[] {
  const docs = Object.keys(files)
    .filter((path) => path.endsWith('.md'))
    .sort((left, right) => left.localeCompare(right))
  return checkHomes(docs, treeOf(files))
}

const REALIZED = {
  'docs/AGENTS.md': ownership(['[decisions/](decisions/README.md)']),
  'docs/decisions/README.md': '# README.md\n\n| Page | Owns |\n|---|---|\n| [0001-x.md](0001-x.md) | the first decision |\n',
  'docs/decisions/README.zh.md': '# README.zh.md\n\n| 页面 | 拥有 |\n|---|---|\n| [0001-x.md](0001-x.zh.md) | 第一个决策 |\n',
  'docs/decisions/0001-x.md': '# 0001-x.md\n',
  'docs/decisions/0001-x.zh.md': '# 0001-x.zh.md\n',
}

test('a folder home whose index lists every page and counterpart passes', () => {
  assert.deepEqual(judge(REALIZED), [])
})

test('an index that misses a page is reported against the index', () => {
  const issues = judge({ ...REALIZED, 'docs/decisions/README.md': '# README.md\n\nNo rows yet.\n' })
  assert.equal(issues.length, 1)
  assert.match(issues[0] ?? '', /docs\/decisions\/README\.md: docs\/decisions\/0001-x\.md is not listed in this index/)
})

test('a Chinese index that misses the counterpart is reported against itself', () => {
  const issues = judge({ ...REALIZED, 'docs/decisions/README.zh.md': '# README.zh.md\n\n[0001-x.md](0001-x.md)\n' })
  assert.equal(issues.length, 1)
  assert.match(issues[0] ?? '', /docs\/decisions\/README\.zh\.md: docs\/decisions\/0001-x\.zh\.md is not listed in this index/)
})

test('a pair-excluded page is listed by the same name on both sides', () => {
  const files = {
    'docs/AGENTS.md': ownership(['[i18n/](i18n/README.md)']),
    'docs/i18n/README.md': '# README.md\n\n[samples](style-samples.md)\n',
    'docs/i18n/README.zh.md': '# README.zh.md\n\n[samples](style-samples.md)\n',
    'docs/i18n/style-samples.md': '# style-samples.md\n',
  }
  assert.deepEqual(judge(files), [])
})

test('a Home cell naming a directory is reported', () => {
  const issues = judge({ ...REALIZED, 'docs/AGENTS.md': ownership(['[decisions/](decisions/)']) })
  assert.equal(issues.length, 1)
  assert.match(issues[0] ?? '', /docs\/AGENTS\.md:\d+: Home names a directory; link its docs\/decisions\/README\.md/)
})

test('a folder-home label whose target is not the index page is reported', () => {
  const files = {
    ...REALIZED,
    'docs/AGENTS.md': ownership(['[decisions/](decisions/0001-x.md)']),
  }
  const issues = judge(files)
  assert.equal(issues.length, 1)
  assert.match(issues[0] ?? '', /docs\/AGENTS\.md:\d+: Home links decisions\/ but its index page is docs\/decisions\/README\.md/)
})

test('a naming pattern is reported once its directory holds a page', () => {
  const issues = judge({ ...REALIZED, 'docs/AGENTS.md': ownership(['`docs/decisions/YYYY-MM-DD-<topic>.md`']) })
  assert.equal(issues.length, 1)
  assert.match(issues[0] ?? '', /docs\/decisions now holds pages; link its index page docs\/decisions\/README\.md instead of the pattern/)
})

test('patterns for folders no page has realized pass', () => {
  const files = {
    'docs/AGENTS.md': ownership([
      '`docs/decisions/YYYY-MM-DD-<topic>.md`',
      '`docs/postmortem/YYYY-MM-DD-<topic>.md`',
      '`docs/cookbook/<topic>.md`',
    ]),
  }
  assert.deepEqual(judge(files), [])
})

test('a docs/ Home path in inline code without a placeholder is reported', () => {
  const issues = judge({ 'docs/AGENTS.md': ownership(['`docs/decisions/README.md`']) })
  assert.equal(issues.length, 1)
  assert.match(issues[0] ?? '', /a docs\/ path in the Home column is a link, or a naming pattern/)
})
