// Rule (docs/AGENTS.md, writing rule 7): cite a symbol, a heading, or a path,
// never a line number. This gate decides the part a machine can: every relative
// Markdown link in scope resolves on disk, and every `#fragment` names a heading
// in its target. Absolute URLs are not fetched, and paths that appear only as
// inline code are left to verify-script-names and review.
import { existsSync, readFileSync } from 'node:fs'
import { dirname, resolve } from 'node:path'
import { fromMarkdown } from 'mdast-util-from-markdown'
import { gfmFromMarkdown } from 'mdast-util-gfm'
import { gfm } from 'micromark-extension-gfm'
import GithubSlugger from 'github-slugger'
import { type DocFile, isMain, readDocs, repoRoot, report, resolveDocArgs } from './doc-scope.ts'

interface Point {
  line: number
}

interface MdNode {
  type: string
  position?: { start: Point; end: Point }
  children?: MdNode[]
  url?: string
  value?: string
  depth?: number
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

function headingSlugs(markdown: string): Set<string> {
  const slugger = new GithubSlugger()
  const slugs = new Set<string>()
  const collect = (node: MdNode): void => {
    if (node.type === 'heading') slugs.add(slugger.slug(textOf(node)))
    for (const child of node.children ?? []) collect(child)
  }
  collect(parse(markdown))
  return slugs
}

function splitTarget(url: string): { path: string; fragment: string } {
  const hash = url.indexOf('#')
  if (hash < 0) return { path: url, fragment: '' }
  return { path: url.slice(0, hash), fragment: url.slice(hash + 1) }
}

export function checkRefs(files: DocFile[], root: string = repoRoot): string[] {
  const issues: string[] = []
  const slugCache = new Map<string, Set<string>>()
  for (const file of files) {
    const visit = (node: MdNode): void => {
      if (node.type === 'link' && typeof node.url === 'string') {
        const line = node.position?.start.line ?? 0
        const url = node.url
        if (/^[a-z][a-z0-9+.-]*:/i.test(url) || url.startsWith('//')) {
          // External targets are never fetched; a dead URL is a review question.
        } else {
          const { path: target, fragment } = splitTarget(url)
          if (target === '') {
            if (fragment && !headingSlugs(file.text).has(fragment)) {
              issues.push(`${file.path}:${line}: #${fragment} names no heading in this page`)
            }
          } else {
            const abs = resolve(root, dirname(file.path), decodeURIComponent(target))
            if (!existsSync(abs)) {
              issues.push(`${file.path}:${line}: link target ${target} does not exist`)
              for (const child of node.children ?? []) visit(child)
              return
            }
            if (fragment && target.endsWith('.md') && !slugCache.has(abs)) {
              slugCache.set(abs, headingSlugs(readFileSync(abs, 'utf8')))
            }
            if (fragment && target.endsWith('.md')) {
              const slugs = slugCache.get(abs)
              if (slugs && !slugs.has(fragment)) {
                issues.push(`${file.path}:${line}: #${fragment} names no heading in ${target}`)
              }
            }
          }
        }
      }
      for (const child of node.children ?? []) visit(child)
    }
    visit(parse(file.text))
  }
  return issues
}

if (isMain(import.meta.url, process.argv[1])) {
  const paths = resolveDocArgs(process.argv.slice(2))
  process.exit(report('documentation links and anchors resolve', checkRefs(readDocs(paths))))
}
