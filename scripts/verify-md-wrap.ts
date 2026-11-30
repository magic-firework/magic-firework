// Rule (docs/AGENTS.md, writing rule 2): one paragraph per line.
// Every paragraph node must sit on a single source line. Tables, headings,
// fenced blocks, and the language switcher are not paragraphs and are not
// judged here; the limits of the rule are the limits of a CommonMark paragraph.
import { fromMarkdown } from 'mdast-util-from-markdown'
import { gfmFromMarkdown } from 'mdast-util-gfm'
import { gfm } from 'micromark-extension-gfm'
import { type DocFile, isMain, readDocs, report, resolveDocArgs } from './doc-scope.ts'

interface Point {
  line: number
}

interface MdNode {
  type: string
  position?: { start: Point; end: Point }
  children?: MdNode[]
}

function parse(text: string): MdNode {
  // SAFETY: from-markdown returns an mdast Root; MdNode is the subset of that tree this gate
  // reads, and no field outside the subset is accessed.
  return fromMarkdown(text, {
    extensions: [gfm()],
    mdastExtensions: [gfmFromMarkdown()],
  }) as unknown as MdNode
}

function visit(node: MdNode, path: string, issues: string[]): void {
  if (node.type === 'paragraph' && node.position) {
    const lines = node.position.end.line - node.position.start.line + 1
    if (lines > 1) {
      issues.push(`${path}:${node.position.start.line}: paragraph spans ${lines} lines; keep one paragraph on one line`)
    }
  }
  for (const child of node.children ?? []) visit(child, path, issues)
}

export function checkFiles(files: DocFile[]): string[] {
  const issues: string[] = []
  for (const file of files) visit(parse(file.text), file.path, issues)
  return issues
}

if (isMain(import.meta.url, process.argv[1])) {
  const paths = resolveDocArgs(process.argv.slice(2))
  process.exit(report('documentation paragraphs are one line each', checkFiles(readDocs(paths))))
}
