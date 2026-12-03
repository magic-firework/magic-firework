import { existsSync, readFileSync, writeFileSync } from 'node:fs'
import { join } from 'node:path'
import {
  compareSignatures,
  discover,
  isScopeSource,
  loadManifest,
  locateSwitcher,
  pairFor,
  parseMarkdown,
  parseRegions,
  sourceOfDerivative,
  structuralSignature,
  switcherText,
  walk,
  type Discovery,
  type Manifest,
  type PairPaths,
  type Violation,
} from './translation-pairing.ts'
import {
  computeRecord,
  diffRecords,
  parseRecord,
  renderRecord,
  type RecordMap,
  type SectionDelta,
} from './translation-pairing-record.ts'
import {
  checkLinkLocales,
  checkLinkTargets,
  collectLinkSites,
  linkViolations,
  normalizeDocument,
  resolveTarget,
  type LinkContext,
  type LinkSite,
} from './translation-links.ts'

const USAGE = `usage: verify-translation-pairing [--list | --write <pair...>] [<pair>...]

  (no arguments)      check every pair in scope; exit 1 on any violation
  --list              print each pair's state; never fails
  <pair>...           check only the named pairs (any of the three files, or the bare stem)
  --write <pair>...   re-record the named pairs; requires existing counterparts`

interface Options {
  skipRecord?: boolean
}

interface Inspection {
  violations: Violation[]
  record: RecordMap
}

function readText(root: string, path: string): string {
  return readFileSync(join(root, path), 'utf8')
}

function contextFor(root: string, pair: PairPaths, side: 'en' | 'zh', excluded: Set<string>): LinkContext {
  return {
    side,
    file: side === 'en' ? pair.source : pair.zh,
    sourcePath: pair.source,
    zhPath: pair.zh,
    isExcluded: (path: string) => excluded.has(path),
    exists: (path: string) => existsSync(join(root, path)),
  }
}

/** A dead link on either side is a defect of that side, so each side names its own file. */
function targetViolations(path: string, sites: LinkSite[], context: LinkContext): Violation[] {
  return checkLinkTargets(sites, context).map(problem => ({
    path,
    line: problem.line,
    message: problem.message,
    category: 'link-target',
  }))
}

function deltaMessage(delta: SectionDelta): string {
  if (delta.kind === 'added') {
    return `out of sync — section ${delta.key} has no recorded entry (${delta.side}); re-record the pair`
  }
  if (delta.kind === 'removed') {
    return `out of sync — section ${delta.key} no longer exists on either side; re-record the pair`
  }
  return `out of sync — section ${delta.key} changed since confirmation (${delta.side}); bring the other side along, then re-record`
}

function switcherViolations(markdown: string, pair: PairPaths, side: 'en' | 'zh'): Violation[] {
  const path = side === 'en' ? pair.source : pair.zh
  const expected = switcherText(side, pair)
  const tree = parseMarkdown(markdown)
  const children = tree.children ?? []
  const first = children[0]

  if (!first || first.type !== 'heading' || first.depth !== 1) {
    return [
      {
        path,
        message: 'document must start with an H1; the language switcher sits right after it',
        category: 'switcher',
      },
    ]
  }

  const switcher = locateSwitcher(tree, markdown)
  if (!switcher || switcher.side !== side) {
    return [
      {
        path,
        line: 1,
        message: `missing language switcher after the H1; expected "${expected}"`,
        category: 'switcher',
      },
    ]
  }

  const violations: Violation[] = []
  if (switcher.text !== expected) {
    violations.push({
      path,
      line: switcher.line,
      message: `language switcher reads "${switcher.text}"; expected "${expected}"`,
      category: 'switcher',
    })
  }
  if (children[1]?.position?.start.offset !== switcher.range.start) {
    violations.push({
      path,
      line: switcher.line,
      message: 'the language switcher must be the first block after the H1',
      category: 'switcher',
    })
  }

  const counterpartPath = side === 'en' ? pair.zh : pair.source
  let crossLocale = 0
  walk(tree, node => {
    if (node.type !== 'link') return
    const href = node.url ?? ''
    if (href.startsWith('#') || /^[A-Za-z][A-Za-z0-9+.-]*:/.test(href)) return
    if (resolveTarget(path, href) === counterpartPath) crossLocale += 1
  })
  if (crossLocale > 1) {
    violations.push({
      path,
      category: 'switcher',
      message: `the language switcher is the only legal cross-locale link; found ${crossLocale}`,
    })
  }
  return violations
}

function regionViolations(en: string, zh: string, pair: PairPaths): Violation[] {
  const enRegions = parseRegions(en).regions
  const zhRegions = parseRegions(zh).regions
  const enBySlug = new Map(enRegions.map(region => [region.slug, region]))
  const zhBySlug = new Map(zhRegions.map(region => [region.slug, region]))
  const violations: Violation[] = []

  for (const [slug, region] of enBySlug) {
    const counterpart = zhBySlug.get(slug)
    if (!counterpart) {
      violations.push({
        path: pair.zh,
        category: 'region',
        message: `generated region "${slug}" from ${pair.source} is missing; write the same region on both sides`,
      })
      continue
    }
    if (counterpart.text !== region.text) {
      violations.push({
        path: pair.zh,
        line: counterpart.beginLine,
        category: 'region',
        message: `generated region "${slug}" differs from ${pair.source} outside localized link paths; regenerate both sides`,
      })
    }
  }
  for (const [slug, region] of zhBySlug) {
    if (enBySlug.has(slug)) continue
    violations.push({
      path: pair.zh,
      line: region.beginLine,
      category: 'region',
      message: `generated region "${slug}" has no counterpart in ${pair.source}`,
    })
  }
  return violations
}

function inspect(root: string, pair: PairPaths, excluded: Set<string>, options: Options = {}): Inspection {
  const violations: Violation[] = []
  const required = options.skipRecord ? [pair.source, pair.zh] : [pair.source, pair.zh, pair.meta]
  const missing = required.filter(path => !existsSync(join(root, path)))
  if (missing.length > 0) {
    return {
      violations: [
        {
          path: pair.source,
          category: 'missing',
          message: `incomplete pair — missing ${missing.join(', ')} (pairs merge whole)`,
        },
      ],
      record: new Map(),
    }
  }

  const en = readText(root, pair.source)
  const zh = readText(root, pair.zh)
  const meta = existsSync(join(root, pair.meta)) ? readText(root, pair.meta) : ''
  const enContext = contextFor(root, pair, 'en', excluded)
  const zhContext = contextFor(root, pair, 'zh', excluded)

  const enNormalized = normalizeDocument(en, enContext)
  const zhNormalized = normalizeDocument(zh, zhContext)
  violations.push(...linkViolations(pair.source, enNormalized.problems))
  violations.push(...linkViolations(pair.zh, zhNormalized.problems))

  violations.push(...switcherViolations(en, pair, 'en'))
  violations.push(...switcherViolations(zh, pair, 'zh'))

  const enSites = collectLinkSites(en, enContext)
  const zhSites = collectLinkSites(zh, zhContext)
  violations.push(...linkViolations(pair.source, checkLinkLocales(enSites.sites, enContext)))
  violations.push(...linkViolations(pair.zh, checkLinkLocales(zhSites.sites, zhContext)))
  for (const violation of violations) if (!violation.category) violation.category = 'link-locale'

  violations.push(...targetViolations(pair.source, enSites.sites, enContext))
  violations.push(...targetViolations(pair.zh, zhSites.sites, zhContext))

  violations.push(...regionViolations(enNormalized.content, zhNormalized.content, pair))

  const enSignature = structuralSignature(enNormalized.content)
  const zhSignature = structuralSignature(zhNormalized.content)
  for (const problem of enSignature.problems) {
    violations.push({ path: pair.source, line: problem.line, message: problem.message, category: 'region' })
  }
  for (const problem of zhSignature.problems) {
    violations.push({ path: pair.zh, line: problem.line, message: problem.message, category: 'region' })
  }
  violations.push(...compareSignatures(enSignature.signature, zhSignature.signature, pair.source, pair.zh))

  const computed = computeRecord(enNormalized.content, zhNormalized.content)
  if (options.skipRecord) return { violations, record: computed.record }

  const parsed = parseRecord(meta, pair.source)
  if (parsed.error) {
    violations.push({
      path: pair.meta,
      line: parsed.error.line,
      message: parsed.error.message,
      category: 'non-canonical',
    })
  }
  if (computed.mismatch) {
    violations.push({
      path: pair.zh,
      category: 'structural',
      message: `heading count ${computed.mismatch.zh} differs from ${pair.source} (${computed.mismatch.en}); add or remove headings so the sections line up`,
    })
    return { violations, record: computed.record }
  }
  if (parsed.record) {
    for (const delta of diffRecords(computed.record, parsed.record)) {
      violations.push({ path: pair.meta, category: 'out-of-sync', message: deltaMessage(delta) })
    }
  }
  return { violations, record: computed.record }
}

function printViolation(violation: Violation): void {
  const where = violation.line === undefined ? violation.path : `${violation.path}:${violation.line}`
  console.error(`${where}: ${violation.message}`)
}

function misuse(message: string): number {
  console.error(`error   ${message}`)
  console.error(USAGE)
  return 2
}

function resolveName(name: string): string | null {
  const cleaned = name.replace(/^\.\//, '')
  const source = sourceOfDerivative(cleaned) ?? (cleaned.endsWith('.md') ? cleaned : `${cleaned}.md`)
  return isScopeSource(source) ? source : null
}

function pairExists(root: string, pair: PairPaths): boolean {
  return [pair.source, pair.zh, pair.meta].some(path => existsSync(join(root, path)))
}

function checkCorpus(root: string, discovery: Discovery, excluded: Set<string>): number {
  let count = 0
  let failingPairs = 0
  for (const violation of discovery.violations) {
    printViolation(violation)
    count += 1
  }
  for (const pair of discovery.pairs) {
    const { violations } = inspect(root, pair, excluded)
    if (violations.length > 0) failingPairs += 1
    for (const violation of violations) {
      printViolation(violation)
      count += 1
    }
  }
  if (count === 0) {
    console.log(
      `ok    ${discovery.pairs.length} pairs checked (${discovery.excluded.length} excluded); a passing check confirms the recorded contents, not that the pair was reviewed`,
    )
    return 0
  }
  console.error(`${count} violation(s) in ${failingPairs} of ${discovery.pairs.length} pairs; fix each, then re-record the pairs you confirmed`)
  return 1
}

function list(root: string, discovery: Discovery, excluded: Set<string>): number {
  const counts = new Map<string, number>()
  for (const violation of discovery.violations) {
    console.log(`violation    ${violation.path}: ${violation.message}`)
  }
  for (const pair of discovery.pairs) {
    const state = inspect(root, pair, excluded).violations[0]?.category ?? 'ok'
    counts.set(state, (counts.get(state) ?? 0) + 1)
    console.log(`${state.padEnd(12)} ${pair.source}`)
  }
  const summary = [...counts.entries()]
    .sort(([left], [right]) => left.localeCompare(right))
    .map(([state, count]) => `${count} ${state}`)
    .join(', ')
  console.log(`${summary || '0 pairs'} (${discovery.excluded.length} excluded)`)
  return 0
}

function checkNamed(root: string, names: string[], excluded: Set<string>): number {
  let count = 0
  for (const name of names) {
    const source = resolveName(name)
    if (source === null) return misuse(`"${name}" is not a pair in scope; name docs/<name>.md, its .zh.md, its .i18n.yaml, or docs/<name>`)
    if (excluded.has(source)) return misuse(`"${name}" is excluded from pairing; see scripts/i18n/manifest.json`)
    const pair = pairFor(source)
    if (!pairExists(root, pair)) {
      return misuse(`"${name}" names no pair; create ${pair.source} and ${pair.zh} first`)
    }
    const { violations } = inspect(root, pair, excluded)
    for (const violation of violations) {
      printViolation(violation)
      count += 1
    }
  }
  if (count === 0) {
    console.log(`${names.length} named pair(s) checked; a named run never substitutes for the corpus-wide check`)
    return 0
  }
  console.error(`${count} violation(s) in the named pairs`)
  return 1
}

function writePairs(root: string, names: string[], excluded: Set<string>): number {
  const pending: { pair: PairPaths; rendered: string }[] = []
  let failed = false

  for (const name of names) {
    const source = resolveName(name)
    if (source === null) return misuse(`"${name}" is not a pair in scope; name docs/<name>.md, its .zh.md, its .i18n.yaml, or docs/<name>`)
    if (excluded.has(source)) return misuse(`"${name}" is excluded from pairing; see scripts/i18n/manifest.json`)
    const pair = pairFor(source)
    if (!pairExists(root, pair)) {
      return misuse(`"${name}" names no pair; create ${pair.source} and ${pair.zh} first`)
    }
    const unreadable = [pair.source, pair.zh].filter(path => !existsSync(join(root, path)))
    if (unreadable.length > 0) {
      return misuse(`${pair.source}: cannot re-record — missing ${unreadable.join(', ')}; write the counterpart first`)
    }
    const inspection = inspect(root, pair, excluded, { skipRecord: true })
    if (inspection.violations.length > 0) {
      failed = true
      for (const violation of inspection.violations) printViolation(violation)
      continue
    }
    pending.push({ pair, rendered: renderRecord(pair.source, inspection.record) })
  }

  for (const item of pending) {
    const existing = existsSync(join(root, item.pair.meta)) ? readText(root, item.pair.meta) : null
    if (existing === item.rendered) {
      console.log(`unchanged  ${item.pair.meta}`)
      continue
    }
    writeFileSync(join(root, item.pair.meta), item.rendered)
    console.log(`wrote      ${item.pair.meta}`)
  }

  let count = 0
  for (const item of pending) {
    const { violations } = inspect(root, item.pair, excluded)
    for (const violation of violations) {
      printViolation(violation)
      count += 1
    }
  }
  if (failed || count > 0) {
    console.error(`${count} violation(s) after re-recording; fix them before merging`)
    return 1
  }
  console.log(`${pending.length} pair(s) re-recorded; run the corpus-wide check before merging`)
  return 0
}

function main(argv: string[]): number {
  const flags = argv.filter(argument => argument.startsWith('--'))
  const names = argv.filter(argument => !argument.startsWith('--'))
  const root = process.cwd()

  for (const flag of flags) {
    if (flag !== '--list' && flag !== '--write') return misuse(`unknown option ${flag}`)
  }
  if (flags.includes('--list') && flags.includes('--write')) {
    return misuse('--list and --write cannot be combined')
  }
  if (flags.includes('--write') && names.length === 0) {
    return misuse('--write needs the pairs you confirmed; name them explicitly')
  }

  let manifest: Manifest
  try {
    manifest = loadManifest(root)
  } catch (error) {
    console.error(`error   ${(error as Error).message}`)
    return 2
  }

  const excluded = new Set(manifest.excluded.map(entry => entry.path))
  const discovery = discover(root, manifest)

  if (flags.includes('--list')) return list(root, discovery, excluded)
  if (flags.includes('--write')) return writePairs(root, names, excluded)
  if (names.length > 0) return checkNamed(root, names, excluded)
  return checkCorpus(root, discovery, excluded)
}

process.exitCode = main(process.argv.slice(2))
