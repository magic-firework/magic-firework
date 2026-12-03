// Rule (docs/AGENTS.md, writing rule 12): the first heading of a maintained page
// is its file name, including the locale suffix. The rule fixes what a reader sees
// at the top of every file and what a search result shows, and it is mechanical:
// this gate compares the first heading's text with the path's basename. Frozen and
// imported pages are excluded by doc-scope, not by a list here.
import { basename } from 'node:path'
import { fromMarkdown } from 'mdast-util-from-markdown'
import { gfmFromMarkdown } from 'mdast-util-gfm'
import { gfm } from 'micromark-extension-gfm'
import { type DocFile, isMain, readDocs, report, resolveDocArgs } from './doc-scope.ts'

interface Point {
  line: number
}

interface MdNode {
  type: string
  depth?: number
  position?: { start: Point; end: Point }
  children?: MdNode[]
  value?: string
}

function parse(text: string): MdNode {
  // SAFETY: from-markdown returns an mdast Root; MdNode is the subset of that tree this gate
  // reads, and no field outside the subset is accessed.
  return fromMarkdown(text, {
    extensions: [gfm()],
    mdastExtensions: [gfmFromMarkdown()],
  }) as unknown as MdNode
}

function textOf(node: MdNode): string {
  if (typeof node.value === 'string') return node.value
  return (node.children ?? []).map(textOf).join('')
}

function firstHeading(node: MdNode): MdNode | undefined {
  if (node.type === 'heading') return node
  for (const child of node.children ?? []) {
    const found = firstHeading(child)
    if (found) return found
  }
  return undefined
}

export function checkTitles(files: DocFile[]): string[] {
  const issues: string[] = []
  for (const file of files) {
    const heading = firstHeading(parse(file.text))
    const expected = basename(file.path)
    const line = heading?.position?.start.line ?? 1
    if (!heading) {
      issues.push(`${file.path}:${line}: page has no heading; expected # ${expected}`)
      continue
    }
    const actual = textOf(heading).trim()
    if (actual !== expected) {
      issues.push(`${file.path}:${line}: first heading is "${actual}"; expected "${expected}"`)
    }
  }
  return issues
}

if (isMain(import.meta.url, process.argv[1])) {
  const paths = resolveDocArgs(process.argv.slice(2))
  process.exit(report('the first heading names the file', checkTitles(readDocs(paths))))
}
