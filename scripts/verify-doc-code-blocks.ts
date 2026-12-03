// Rule (docs/AGENTS.md, writing rule about verifiable examples): a fenced block
// in a maintained page must be checkable by a tool. The allowed languages are
// json, yaml, and bash; json and yaml must parse, and bash must pass `bash -n`
// (syntax only, nothing runs). Any other fence language is rejected, because an
// unverifiable example rots silently.
import { type DocFile, isMain, readDocs, report, resolveDocArgs } from './doc-scope.ts'
import { spawnSync } from 'node:child_process'
import { fromMarkdown } from 'mdast-util-from-markdown'
import { gfmFromMarkdown } from 'mdast-util-gfm'
import { gfm } from 'micromark-extension-gfm'
import { parse as parseYaml } from 'yaml'

const ALLOWED = new Set(['json', 'yaml', 'bash'])

interface Point {
  line: number
}

interface MdNode {
  type: string
  position?: { start: Point; end: Point }
  children?: MdNode[]
  lang?: string | null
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

function checkBash(value: string): string | null {
  const result = spawnSync('bash', ['-n'], { input: value, encoding: 'utf8' })
  if (result.error) return `bash -n could not run: ${result.error.message}`
  if (result.status === 0) return null
  const first = (result.stderr ?? '').trim().split('\n')[0] ?? 'syntax error'
  return `bash -n rejected the block: ${first}`
}

function checkBlock(node: MdNode): string | null {
  const lang = node.lang ?? ''
  const value = node.value ?? ''
  if (lang === '') return 'fenced block has no language; allowed: json, yaml, bash'
  if (!ALLOWED.has(lang)) return `fenced block language "${lang}" is not verifiable; allowed: json, yaml, bash`
  if (lang === 'json') {
    try {
      JSON.parse(value)
      return null
    } catch (error) {
      return `json does not parse: ${(error as Error).message}`
    }
  }
  if (lang === 'yaml') {
    try {
      parseYaml(value)
      return null
    } catch (error) {
      return `yaml does not parse: ${(error as Error).message}`
    }
  }
  return checkBash(value)
}

export function checkFiles(files: DocFile[]): string[] {
  const issues: string[] = []
  for (const file of files) {
    const visit = (node: MdNode): void => {
      if (node.type === 'code') {
        const problem = checkBlock(node)
        if (problem) issues.push(`${file.path}:${node.position?.start.line ?? 0}: ${problem}`)
      }
      for (const child of node.children ?? []) visit(child)
    }
    visit(parse(file.text))
  }
  return issues
}

if (isMain(import.meta.url, process.argv[1])) {
  const paths = resolveDocArgs(process.argv.slice(2))
  process.exit(report('documentation code blocks are verifiable', checkFiles(readDocs(paths))))
}
