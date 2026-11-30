import assert from 'node:assert/strict'
import { test } from 'node:test'
import {
  parseRegions,
  renderRegion,
  structuralSignature,
  neutralTarget,
  locateSwitcher,
  parseMarkdown,
  switcherText,
  type PairPaths,
} from './translation-pairing.ts'
import {
  computeRecord,
  diffRecords,
  parseRecord,
  renderRecord,
  sectionHash,
  splitSections,
} from './translation-pairing-record.ts'
import { collectLinkSites, normalizeDocument, type LinkContext } from './translation-links.ts'

function context(side: 'en' | 'zh', file: string, existing: string[] = []): LinkContext {
  return {
    side,
    file,
    sourcePath: 'docs/a.md',
    zhPath: 'docs/a.zh.md',
    isExcluded: () => false,
    exists: (path: string) => existing.includes(path),
  }
}

test('sectionHasHashesBlocksAndnothingElse', () => {
  assert.equal(sectionHash([]), 'e3b0c44298fc1c14')
  assert.equal(sectionHash(['a', 'b']).length, 16)
  assert.notEqual(sectionHash(['a']), sectionHash(['a', 'b']))
})

test('splitSectionsKeysBySourceHeadingPathAndNumbersDuplicates', () => {
  const markdown = [
    'lead paragraph',
    '# Alpha',
    '## Usage',
    'body',
    '## Usage',
    'again',
    '# Alpha',
    'second alpha',
  ].join('\n')
  const { sections } = splitSections(markdown)
  assert.deepEqual(
    sections.map(section => section.key),
    ['/', '/alpha', '/alpha/usage', '/alpha/usage~2', '/alpha~2'],
  )
})

test('splitSectionsSkipsFencedCodeAndRegions', () => {
  const markdown = [
    '# Alpha',
    'kept',
    '```bash',
    'echo skipped',
    '```',
    renderRegion('demo', ['generated line']),
  ].join('\n')
  const { sections } = splitSections(markdown)
  const blocks = sections[0]?.blocks.join('\n') ?? ''
  assert.match(blocks, /kept/)
  assert.doesNotMatch(blocks, /echo skipped/)
  assert.doesNotMatch(blocks, /generated line/)
})

test('splitSectionsLeavesTheSwitcherOutOfTheHash', () => {
  const paths: PairPaths = { source: 'docs/a.md', zh: 'docs/a.zh.md', meta: 'docs/a.i18n.yaml' }
  const before = `# Alpha\n\nbody\n`
  const after = `# Alpha\n\n${switcherText('en', paths)}\n\nbody\n`
  assert.deepEqual(computeRecord(before, before).record.get('/alpha'), computeRecord(after, after).record.get('/alpha'))
})

test('recordRoundTripIsCanonical', () => {
  const record = new Map([['/alpha', { en: 'a'.repeat(16), zh: 'b'.repeat(16) }]])
  const text = renderRecord('docs/a.md', record)
  const parsed = parseRecord(text, 'docs/a.md')
  assert.equal(parsed.error, undefined)
  assert.deepEqual(parsed.record?.get('/alpha'), { en: 'a'.repeat(16), zh: 'b'.repeat(16) })
})

test('parseRecordRejectsNonCanonicalForms', () => {
  const text = renderRecord('docs/a.md', new Map([['/alpha', { en: 'a'.repeat(16), zh: 'b'.repeat(16) }]]))
  const cases = [
    text.replace('\n/alpha:', '\n\n/alpha:'),
    text.replace('  zh: ', ' zh: '),
    text.replace('# Canonical form; do not hand-edit.', '# canonical'),
    text.replace('/alpha:', 'alpha:'),
    `${text}\n`,
    text.trimEnd(),
    text.replace('a'.repeat(16), 'A'.repeat(16)),
    text.replace('a'.repeat(16), 'a'.repeat(15)),
    text.replace('  zh: ', '  zz: '),
    `${text}/alpha:\n  en: ${'a'.repeat(16)}\n  zh: ${'b'.repeat(16)}\n`,
  ]
  for (const broken of cases) {
    assert.notEqual(parseRecord(broken, 'docs/a.md').error, undefined, JSON.stringify(broken.slice(0, 40)))
  }
})

test('diffRecordsNamesTheChangedSectionAndSide', () => {
  const before = new Map([['/alpha', { en: 'a'.repeat(16), zh: 'b'.repeat(16) }]])
  const after = new Map([['/alpha', { en: 'a'.repeat(16), zh: 'c'.repeat(16) }]])
  assert.deepEqual(diffRecords(after, before), [{ key: '/alpha', side: 'zh', kind: 'changed' }])
  assert.deepEqual(diffRecords(before, after), [{ key: '/alpha', side: 'zh', kind: 'changed' }])
})

test('parseRegionsAcceptsOnlyTheDocumentedGrammar', () => {
  const ok = parseRegions(`text\n${renderRegion('one', ['x'])}\n`)
  assert.equal(ok.errors.length, 0)
  assert.equal(ok.regions[0]?.slug, 'one')
  assert.equal(ok.regions[0]?.text, 'x')

  const malformed = [
    '<!-- END GENERATED one -->',
    '<!-- BEGIN GENERATED one -->\n<!-- BEGIN GENERATED two -->',
    '<!-- BEGIN GENERATED one -->\n<!-- END GENERATED two -->',
    '<!-- BEGIN GENERATED one -->\nunterminated',
    '<!-- BEGIN GENERATED  one -->',
    '<!-- begin generated one -->',
  ]
  for (const text of malformed) {
    assert.ok(parseRegions(text).errors.length > 0, text)
  }
})

test('structuralSignatureResolvesReferenceLinksAndKeepsQueryAndFragment', () => {
  const inline = '[x](b.md?view=1#frag)'
  const reference = '[x][ref]\n\n[ref]: b.md?view=1#frag'
  const inlineTree = structuralSignature(inline)
  const referenceTree = structuralSignature(reference)
  assert.deepEqual(inlineTree.signature.links, referenceTree.signature.links)
  assert.deepEqual(inlineTree.signature.links, ['b.md?view=1#frag'])
})

test('structuralSignatureMirrorsListsTablesAndFencesAcrossLanguages', () => {
  const en = [
    '# Alpha',
    '',
    '1. one',
    '2. two',
    '',
    '| a | b |',
    '| --- | --- |',
    '| 1 | 2 |',
    '',
    '```bash',
    'echo hi',
    '```',
  ].join('\n')
  const zh = en.replace('# Alpha', '# 甲').replace('one', '一').replace('two', '二')
  assert.deepEqual(structuralSignature(en).signature, structuralSignature(zh).signature)
  assert.notDeepEqual(structuralSignature(zh).signature, structuralSignature(zh.replace('echo hi', 'echo bye')).signature)
})

test('locateSwitcherFindsBothDirections', () => {
  const paths: PairPaths = { source: 'docs/a.md', zh: 'docs/a.zh.md', meta: 'docs/a.i18n.yaml' }
  const en = parseMarkdown(`# Alpha\n\n${switcherText('en', paths)}\n\nbody`)
  const zh = parseMarkdown(`# 甲\n\n${switcherText('zh', paths)}\n\nbody`)
  assert.equal(locateSwitcher(en, `# Alpha\n\n${switcherText('en', paths)}\n\nbody`)?.side, 'en')
  assert.equal(locateSwitcher(zh, `# 甲\n\n${switcherText('zh', paths)}\n\nbody`)?.side, 'zh')
})

test('neutralTargetOnlyRewritesTheLocaleSuffix', () => {
  assert.equal(neutralTarget('a.zh.md'), 'a.md')
  assert.equal(neutralTarget('../x/a.zh.md?q=1#f'), '../x/a.md?q=1#f')
  assert.equal(neutralTarget('a.md'), 'a.md')
  assert.equal(neutralTarget('https://example.com/a.zh.md'), 'https://example.com/a.md')
})

test('normalizeDocumentRewritesCounterpartLinksAndLeavesExternalOnes', () => {
  const markdown = 'see [b](b.zh.md?x=1#y) and [site](https://example.com/a.zh.md)'
  const result = normalizeDocument(markdown, context('zh', 'docs/a.zh.md', ['docs/b.md']))
  assert.deepEqual(result.problems, [])
  assert.match(result.content, /\(b\.md\?x=1#y\)/)
  assert.match(result.content, /example\.com\/a\.zh\.md/)
})

test('normalizeDocumentRefusesTitledDestinationsInsteadOfGuessing', () => {
  const markdown = 'see [b](b.zh.md "title")'
  const collected = collectLinkSites(markdown, context('zh', 'docs/a.zh.md', ['docs/b.md']))
  assert.equal(collected.sites.length, 0)
  assert.ok(collected.problems.length > 0)
})
