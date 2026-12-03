import { readdirSync, readFileSync } from 'node:fs'
import { basename, join } from 'node:path'
import { fromMarkdown } from 'mdast-util-from-markdown'
import { gfmFromMarkdown } from 'mdast-util-gfm'
import { gfm } from 'micromark-extension-gfm'
import GithubSlugger from 'github-slugger'

/** A pair is three sibling files; a change merges all three. */
export interface PairPaths {
  source: string
  zh: string
  meta: string
}

export interface Point {
  offset: number
  line: number
  column: number
}

export interface NodePosition {
  start: Point
  end: Point
}

/** The subset of mdast this gate reads. */
export interface MdNode {
  type: string
  position?: NodePosition
  children?: MdNode[]
  depth?: number
  ordered?: boolean
  start?: number | null
  url?: string
  identifier?: string
  label?: string
  value?: string
}

export interface Range {
  start: number
  end: number
}

export type ViolationCategory =
  | 'missing'
  | 'excluded'
  | 'manifest'
  | 'non-canonical'
  | 'out-of-sync'
  | 'switcher'
  | 'link-locale'
  | 'link-target'
  | 'region'
  | 'structural'

export interface Violation {
  path: string
  line?: number
  message: string
  category?: ViolationCategory
}

export const BEGIN_REGION = /^<!-- BEGIN GENERATED ([A-Za-z0-9._-]+) -->$/
export const END_REGION = /^<!-- END GENERATED ([A-Za-z0-9._-]+) -->$/
const REGION_LOOKALIKE = /^<!--\s*(?:begin|end)\s+generated\b/i

/** The one page walk: skipping, pairing scope, and gate scope live in scripts/doc-scope.ts. */
import { isScopeSource, SKIP_DIRS, SKIP_PREFIXES } from '../doc-scope.ts'

export { isScopeSource, SKIP_DIRS, SKIP_PREFIXES }

export interface Exclusion {
  path: string
  reason: string
}

export interface Manifest {
  excluded: Exclusion[]
}

export function loadManifest(root: string): Manifest {
  const path = join(root, 'scripts/i18n/manifest.json')
  let text: string
  try {
    text = readFileSync(path, 'utf8')
  } catch {
    throw new Error(`missing ${path}; the gate needs its exclusion list`)
  }
  let parsed: unknown
  try {
    parsed = JSON.parse(text)
  } catch (error) {
    throw new Error(`${path} is not valid JSON: ${(error as Error).message}`)
  }
  const excluded = (parsed as Manifest | null)?.excluded
  if (!Array.isArray(excluded)) {
    throw new Error(`${path} must hold an "excluded" array of {path, reason} entries`)
  }
  for (const entry of excluded) {
    if (typeof entry?.path !== 'string' || typeof entry?.reason !== 'string') {
      throw new Error(`${path} holds an exclusion without a string path and reason`)
    }
  }
  return { excluded }
}

export function pairFor(source: string): PairPaths {
  const stem = source.slice(0, -'.md'.length)
  return { source, zh: `${stem}.zh.md`, meta: `${stem}.i18n.yaml` }
}

export function sourceOfDerivative(path: string): string | null {
  if (path.endsWith('.zh.md')) return `${path.slice(0, -'.zh.md'.length)}.md`
  if (path.endsWith('.i18n.yaml')) return `${path.slice(0, -'.i18n.yaml'.length)}.md`
  return null
}

export function walkFiles(root: string, dir = ''): string[] {
  const files: string[] = []
  for (const entry of readdirSync(join(root, dir), { withFileTypes: true })) {
    const rel = dir ? `${dir}/${entry.name}` : entry.name
    if (entry.isDirectory()) {
      if (SKIP_DIRS.has(entry.name)) continue
      if (SKIP_PREFIXES.some(prefix => rel === prefix || rel.startsWith(`${prefix}/`))) continue
      files.push(...walkFiles(root, rel))
      continue
    }
    if (entry.isFile()) files.push(rel)
  }
  return files
}

export interface Discovery {
  pairs: PairPaths[]
  excluded: string[]
  violations: Violation[]
}

/**
 * Finds every pair in scope. Anchors are the union of `.zh.md` files and records, so a pair
 * that lost one side is still reported from whichever artifact survived.
 */
export function discover(root: string, manifest: Manifest): Discovery {
  const files = walkFiles(root)
  const fileSet = new Set(files)
  const excludedSet = new Set(manifest.excluded.map(entry => entry.path))
  const violations: Violation[] = []

  for (const entry of manifest.excluded) {
    if (!fileSet.has(entry.path)) {
      violations.push({
        path: entry.path,
        message: 'manifest excludes a file that does not exist; update scripts/i18n/manifest.json',
      })
    }
  }

  const sources = files.filter(isScopeSource).sort((left, right) => left.localeCompare(right))
  const pairs: PairPaths[] = []
  const paired = new Set<string>()

  for (const source of sources) {
    const pair = pairFor(source)
    if (excludedSet.has(source)) {
      for (const artifact of [pair.zh, pair.meta]) {
        if (fileSet.has(artifact)) {
          violations.push({
            path: artifact,
            message: 'excluded document must not carry a counterpart; remove it or drop the exclusion',
          })
        }
      }
      continue
    }
    pairs.push(pair)
    paired.add(source)
  }

  for (const file of files) {
    const source = sourceOfDerivative(file)
    if (source === null || paired.has(source) || excludedSet.has(source)) continue
    if (!isScopeSource(source)) continue
    pairs.push(pairFor(source))
    paired.add(source)
  }

  pairs.sort((left, right) => left.source.localeCompare(right.source))
  return { pairs, excluded: [...excludedSet].sort((left, right) => left.localeCompare(right)), violations }
}

export function parseMarkdown(markdown: string): MdNode {
  // SAFETY: from-markdown returns an mdast Root; MdNode is exactly the subset of that tree
  // this gate reads, and no field outside the subset is ever accessed.
  return fromMarkdown(markdown, {
    extensions: [gfm()],
    mdastExtensions: [gfmFromMarkdown()],
  }) as unknown as MdNode
}

export function walk(node: MdNode, visit: (node: MdNode) => boolean | void): void {
  if (visit(node) === false) return
  for (const child of node.children ?? []) walk(child, visit)
}

export function sliceOf(markdown: string, node: MdNode): string {
  if (!node.position) return ''
  return markdown.slice(node.position.start.offset, node.position.end.offset)
}

export function textOf(node: MdNode): string {
  let text = ''
  walk(node, current => {
    if (current.type === 'text' || current.type === 'inlineCode') text += current.value ?? ''
    if (current.type === 'break') text += ' '
  })
  return text
}

export function slugify(text: string): string {
  return new GithubSlugger().slug(text)
}

export interface Region {
  slug: string
  beginLine: number
  endLine: number
  startOffset: number
  endOffset: number
  text: string
}

export interface RegionError {
  line: number
  message: string
}

/** Parses generated regions from the source text; malformed markers are errors, never repairs. */
export function parseRegions(markdown: string): { regions: Region[]; errors: RegionError[] } {
  const lines = markdown.split('\n')
  const offsets: number[] = []
  let offset = 0
  for (const line of lines) {
    offsets.push(offset)
    offset += line.length + 1
  }

  const regions: Region[] = []
  const errors: RegionError[] = []
  let open: { slug: string; line: number } | null = null

  for (let index = 0; index < lines.length; index += 1) {
    const raw = lines[index] ?? ''
    const line = raw.replace(/\r$/, '')
    const begin = BEGIN_REGION.exec(line)
    const end = END_REGION.exec(line)
    const lineNumber = index + 1

    if (!begin && !end && REGION_LOOKALIKE.test(line)) {
      errors.push({
        line: lineNumber,
        message: `malformed generated-region marker; expected "<!-- BEGIN GENERATED <slug> -->" or "<!-- END GENERATED <slug> -->"`,
      })
      continue
    }

    if (begin) {
      if (open) {
        errors.push({
          line: lineNumber,
          message: `nested generated region "${begin[1]}" inside "${open.slug}" opened at line ${open.line}; close it first`,
        })
        continue
      }
      open = { slug: begin[1] ?? '', line: lineNumber }
      continue
    }

    if (!end) continue

    if (!open) {
      errors.push({
        line: lineNumber,
        message: `generated region "${end[1]}" ends without a beginning; add the BEGIN marker or delete this line`,
      })
      continue
    }

    if (end[1] !== open.slug) {
      errors.push({
        line: lineNumber,
        message: `generated region ends as "${end[1]}" but began as "${open.slug}" at line ${open.line}; make the slugs match`,
      })
      open = null
      continue
    }

    regions.push({
      slug: open.slug,
      beginLine: open.line,
      endLine: lineNumber,
      startOffset: offsets[open.line - 1] ?? 0,
      endOffset: (offsets[index] ?? 0) + raw.length,
      text: lines.slice(open.line, index).join('\n'),
    })
    open = null
  }

  if (open) {
    errors.push({
      line: open.line,
      message: `generated region "${open.slug}" has no END marker; close it or delete the BEGIN marker`,
    })
  }

  return { regions, errors }
}

/** Renders a region with the same grammar the parser accepts, so generator and gate cannot disagree. */
export function renderRegion(slug: string, lines: string[]): string {
  return `<!-- BEGIN GENERATED ${slug} -->\n${lines.join('\n')}\n<!-- END GENERATED ${slug} -->`
}

const SWITCHER_EN = /^English \| \[中文\]\(([^()\s]+)\)$/
const SWITCHER_ZH = /^\[English\]\(([^()\s]+)\) \| 中文$/

export interface Switcher {
  side: 'en' | 'zh'
  text: string
  target: string
  line: number
  range: Range
}

export function switcherText(side: 'en' | 'zh', paths: PairPaths): string {
  return side === 'en'
    ? `English | [中文](${basename(paths.zh)})`
    : `[English](${basename(paths.source)}) | 中文`
}

export function locateSwitcher(tree: MdNode, markdown: string): Switcher | null {
  for (const node of tree.children ?? []) {
    if (node.type !== 'paragraph' || !node.position) continue
    const text = markdown.slice(node.position.start.offset, node.position.end.offset).trim()
    const english = SWITCHER_EN.exec(text)
    const chinese = SWITCHER_ZH.exec(text)
    const match = english ?? chinese
    if (!match) continue
    return {
      side: english ? 'en' : 'zh',
      text,
      target: match[1] ?? '',
      line: node.position.start.line,
      range: { start: node.position.start.offset, end: node.position.end.offset },
    }
  }
  return null
}

export function neutralTarget(target: string): string {
  const match = /^([^?#]*)(.*)$/.exec(target)
  if (!match) return target
  const path = match[1] ?? ''
  if (!path.endsWith('.zh.md')) return target
  return `${path.slice(0, -'.zh.md'.length)}.md${match[2] ?? ''}`
}

export interface Signature {
  headings: number[]
  code: string[]
  tables: string[]
  lists: string[]
  links: string[]
}

const SIGNATURE_FIELDS: { key: keyof Signature; label: string }[] = [
  { key: 'headings', label: 'heading depth' },
  { key: 'code', label: 'code fence' },
  { key: 'tables', label: 'table dimensions' },
  { key: 'lists', label: 'list shape' },
  { key: 'links', label: 'link target' },
]

export function structuralSignature(markdown: string): {
  signature: Signature
  problems: RegionError[]
} {
  const tree = parseMarkdown(markdown)
  const { regions, errors } = parseRegions(markdown)
  const switcher = locateSwitcher(tree, markdown)
  const excluded: Range[] = regions.map(region => ({ start: region.startOffset, end: region.endOffset }))
  if (switcher) excluded.push(switcher.range)

  const outside = (node: MdNode): boolean => {
    const position = node.position
    if (!position) return true
    return !excluded.some(range => position.start.offset < range.end && position.end.offset > range.start)
  }

  // The root spans every excluded range, so it is the one node the guard must not prune.
  const walkOutside = (visit: (node: MdNode) => boolean | void): void => {
    walk(tree, node => {
      if (node.type !== 'root' && !outside(node)) return false
      return visit(node)
    })
  }

  const definitions = new Map<string, string>()
  walkOutside(node => {
    if (node.type === 'definition' && node.identifier && node.url) {
      definitions.set(node.identifier, node.url)
    }
    return true
  })

  const signature: Signature = { headings: [], code: [], tables: [], lists: [], links: [] }
  walkOutside(node => {
    switch (node.type) {
      case 'heading':
        signature.headings.push(node.depth ?? 0)
        break
      case 'code':
        signature.code.push(sliceOf(markdown, node))
        break
      case 'table': {
        const rows = node.children?.length ?? 0
        const columns = node.children?.[0]?.children?.length ?? 0
        signature.tables.push(`${rows}x${columns}`)
        break
      }
      case 'list':
        signature.lists.push(
          `${node.ordered ? 'ordered' : 'unordered'}:${node.ordered ? (node.start ?? 1) : ''}:${node.children?.length ?? 0}`,
        )
        break
      case 'link':
        signature.links.push(neutralTarget(node.url ?? ''))
        break
      case 'linkReference': {
        const href = definitions.get(node.identifier ?? '')
        signature.links.push(href === undefined ? `undefined-reference:${node.identifier ?? ''}` : neutralTarget(href))
        break
      }
      default:
        break
    }
    return true
  })

  return { signature, problems: errors }
}

/** Compares two signatures and reports the first divergence per field. */
export function compareSignatures(
  source: Signature,
  counterpart: Signature,
  sourcePath: string,
  counterpartPath: string,
): Violation[] {
  const violations: Violation[] = []
  for (const { key, label } of SIGNATURE_FIELDS) {
    const left = source[key]
    const right = counterpart[key]
    const length = Math.max(left.length, right.length)
    for (let index = 0; index < length; index += 1) {
      const a = left[index]
      const b = right[index]
      if (a === b) continue
      violations.push({
        path: counterpartPath,
        message: `${label} #${index + 1} diverges from ${sourcePath}: expected ${JSON.stringify(a ?? '<none>')}, found ${JSON.stringify(b ?? '<none>')}`,
        category: 'structural',
      })
      break
    }
    if (left.length !== right.length) {
      const [morePath, fewerPath, moreCount, fewerCount] =
        left.length > right.length
          ? [sourcePath, counterpartPath, left.length, right.length]
          : [counterpartPath, sourcePath, right.length, left.length]
      violations.push({
        path: counterpartPath,
        message: `${label} count differs: ${morePath} has ${moreCount}, ${fewerPath} has ${fewerCount}; ${morePath} has ${moreCount - fewerCount} more`,
        category: 'structural',
      })
    }
  }
  return violations
}
