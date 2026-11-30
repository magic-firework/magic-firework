import { createHash } from 'node:crypto'
import {
  locateSwitcher,
  parseMarkdown,
  parseRegions,
  sliceOf,
  slugify,
  textOf,
  type MdNode,
  type Range,
  type RegionError,
} from './translation-pairing.ts'

export interface SectionHashes {
  en: string
  zh: string
}

export type RecordMap = ReadonlyMap<string, SectionHashes>

export interface Section {
  key: string
  blocks: string[]
}

export function sectionHash(blocks: string[]): string {
  return createHash('sha256').update(blocks.join('\n')).digest('hex').slice(0, 16)
}

/**
 * Splits one side at its headings. Section `i` of one side pairs with section `i` of the other,
 * so only the source side's keys reach the record; the counterpart is matched by index.
 */
export function splitSections(markdown: string): { sections: Section[]; problems: RegionError[] } {
  const tree = parseMarkdown(markdown)
  const { regions, errors } = parseRegions(markdown)
  const regionRanges: Range[] = regions.map(region => ({
    start: region.startOffset,
    end: region.endOffset,
  }))

  const sections: Section[] = []
  const counts = new Map<string, number>()
  const stack: (string | undefined)[] = []
  let current: Section | null = null

  const switcher = locateSwitcher(tree, markdown)
  if (switcher) regionRanges.push(switcher.range)

  for (const node of tree.children ?? []) {
    if (overlaps(node, regionRanges)) continue
    if (node.type === 'code') continue
    if (node.type === 'yaml') continue

    if (node.type === 'heading') {
      const depth = node.depth ?? 1
      stack.length = Math.min(stack.length, depth - 1)
      stack[depth - 1] = slugify(textOf(node))
      const base = `/${stack.filter(Boolean).join('/')}`
      const seen = (counts.get(base) ?? 0) + 1
      counts.set(base, seen)
      current = { key: seen === 1 ? base : `${base}~${seen}`, blocks: [] }
      sections.push(current)
    }

    if (!current) {
      current = { key: '/', blocks: [] }
      sections.push(current)
    }
    current.blocks.push(sliceOf(markdown, node))
  }

  return { sections, problems: errors }
}

function overlaps(node: MdNode, ranges: Range[]): boolean {
  const position = node.position
  if (!position) return false
  return ranges.some(range => position.start.offset < range.end && position.end.offset > range.start)
}

export interface RecordMismatch {
  en: number
  zh: number
}

export function computeRecord(
  sourceMarkdown: string,
  zhMarkdown: string,
): { record: Map<string, SectionHashes>; mismatch?: RecordMismatch } {
  const source = splitSections(sourceMarkdown).sections
  const counterpart = splitSections(zhMarkdown).sections
  if (source.length !== counterpart.length) {
    return { record: new Map(), mismatch: { en: source.length, zh: counterpart.length } }
  }

  const record = new Map<string, SectionHashes>()
  for (let index = 0; index < source.length; index += 1) {
    const en = source[index] as Section
    const zh = counterpart[index] as Section
    if (en.blocks.length === 0 && zh.blocks.length === 0) continue
    record.set(en.key, { en: sectionHash(en.blocks), zh: sectionHash(zh.blocks) })
  }
  return { record }
}

export function recordHeader(path: string): string[] {
  return [
    `# Bilingual-pair record for ${path}.`,
    '# Canonical form; do not hand-edit.',
    "# One entry per heading section holds the sha256 (16 hex) of each side's blocks",
    '# outside fenced code and generated regions.',
    '# Re-record (from the repository root):',
    `#   npm run i18n:write -- ${path}`,
  ]
}

export function renderRecord(path: string, record: RecordMap): string {
  const lines = [...recordHeader(path)]
  for (const [key, hashes] of record) {
    lines.push(`${key}:`, `  en: ${hashes.en}`, `  zh: ${hashes.zh}`)
  }
  return `${lines.join('\n')}\n`
}

export interface RecordParseError {
  line: number
  message: string
}

const KEY_LINE = /^\/[A-Za-z0-9._~/-]*:$/
const EN_LINE = /^ {2}en: ([0-9a-f]{16})$/
const ZH_LINE = /^ {2}zh: ([0-9a-f]{16})$/

export function parseRecord(
  text: string,
  path: string,
): { record?: Map<string, SectionHashes>; error?: RecordParseError } {
  const lines = text.split('\n')
  if (lines.at(-1) === '') lines.pop()
  else {
    return { error: { line: lines.length, message: 'record must end with exactly one newline' } }
  }

  const header = recordHeader(path)
  for (let index = 0; index < header.length; index += 1) {
    if (lines[index] !== header[index]) {
      return {
        error: {
          line: index + 1,
          message: `non-canonical record header; expected ${JSON.stringify(header[index])}`,
        },
      }
    }
  }

  const record = new Map<string, SectionHashes>()
  let index = header.length
  while (index < lines.length) {
    const keyLine = lines[index] ?? ''
    if (!KEY_LINE.test(keyLine)) {
      return {
        error: {
          line: index + 1,
          message: 'non-canonical record (expected "/<heading-path>:")',
        },
      }
    }
    const key = keyLine.slice(0, -1)
    if (record.has(key)) {
      return { error: { line: index + 1, message: `duplicate section key ${key}` } }
    }
    const en = EN_LINE.exec(lines[index + 1] ?? '')
    if (!en) {
      return {
        error: { line: index + 2, message: 'non-canonical record (expected "  en: <16 hex>")' },
      }
    }
    const zh = ZH_LINE.exec(lines[index + 2] ?? '')
    if (!zh) {
      return {
        error: { line: index + 3, message: 'non-canonical record (expected "  zh: <16 hex>")' },
      }
    }
    record.set(key, { en: en[1] as string, zh: zh[1] as string })
    index += 3
  }

  return { record }
}

export interface SectionDelta {
  key: string
  side: 'en' | 'zh' | 'both'
  kind: 'changed' | 'added' | 'removed'
}

export function diffRecords(current: RecordMap, recorded: RecordMap): SectionDelta[] {
  const deltas: SectionDelta[] = []
  for (const [key, hashes] of current) {
    const previous = recorded.get(key)
    if (!previous) {
      deltas.push({ key, side: 'both', kind: 'added' })
      continue
    }
    const en = previous.en !== hashes.en
    const zh = previous.zh !== hashes.zh
    if (!en && !zh) continue
    const side: SectionDelta['side'] = en && zh ? 'both' : en ? 'en' : 'zh'
    deltas.push({ key, side, kind: 'changed' })
  }
  for (const key of recorded.keys()) {
    if (!current.has(key)) deltas.push({ key, side: 'both', kind: 'removed' })
  }
  return deltas
}
