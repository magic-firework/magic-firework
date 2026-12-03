// Rule (docs/AGENTS.md, writing rule 3): one fact, one home. This gate decides the
// folder half: a folder is a home only through its index page, the ownership table
// names that page as a link rather than a directory, and the index lists every page
// the folder holds, each locale side in its own index. It cannot tell whether a fact
// is also written down elsewhere, whether a page matches the folder's naming
// pattern, or whether an indexed page belongs in that folder; review owns those.
import { existsSync, readFileSync, statSync } from 'node:fs'
import { join, posix } from 'node:path'
import { fromMarkdown } from 'mdast-util-from-markdown'
import { gfmFromMarkdown } from 'mdast-util-gfm'
import { gfm } from 'micromark-extension-gfm'
import { isMain, repoRoot, report, resolveDocArgs } from './doc-scope.ts'

const OWNERSHIP_PAGE = 'docs/AGENTS.md'
const OWNERSHIP_DIR = posix.dirname(OWNERSHIP_PAGE)

interface Point {
  line: number
}

interface MdNode {
  type: string
  depth?: number
  position?: { start: Point; end: Point }
  children?: MdNode[]
  url?: string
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

function collect(node: MdNode, type: string, out: MdNode[]): void {
  if (node.type === type) out.push(node)
  for (const child of node.children ?? []) collect(child, type, out)
}

/** The file and directory answers the gate needs, injectable so tests need no fixtures. */
export interface HomeTree {
  /** File contents, or null when the path is absent or is a directory. */
  text(path: string): string | null
  /** Where the path lands, or null when nothing is there. */
  kind(path: string): 'file' | 'dir' | null
}

/** The real tree under a repository root. */
export function fileTree(root: string = repoRoot): HomeTree {
  const kind = (path: string): 'file' | 'dir' | null => {
    const abs = join(root, path)
    if (!existsSync(abs)) return null
    return statSync(abs).isDirectory() ? 'dir' : 'file'
  }
  return {
    kind,
    text: (path) => (kind(path) === 'file' ? readFileSync(join(root, path), 'utf8') : null),
  }
}

/** The body rows of `docs/AGENTS.md`'s ownership table, header row dropped. */
function ownershipRows(markdown: string): MdNode[] {
  let inOwnership = false
  for (const node of parse(markdown).children ?? []) {
    if (node.type === 'heading') {
      inOwnership = node.depth === 2 && textOf(node).trim() === 'Ownership'
      continue
    }
    if (inOwnership && node.type === 'table') return (node.children ?? []).slice(1)
  }
  return []
}

/** Resolve a link target against its page's directory, or null for an unfollowable URL. */
function linkPath(url: string, fromDir: string): string | null {
  if (/^[a-z][a-z0-9+.-]*:/i.test(url) || url.startsWith('//') || url.startsWith('/')) return null
  const cut = url.search(/[?#]/)
  const target = cut < 0 ? url : url.slice(0, cut)
  if (target === '') return null
  const resolved = posix.normalize(posix.join(fromDir, decodeURIComponent(target)))
  return resolved.endsWith('/') ? resolved.slice(0, -1) : resolved
}

/** Every repository-relative page one index page links. */
function linkedPages(markdown: string, fromDir: string): Set<string> {
  const links: MdNode[] = []
  collect(parse(markdown), 'link', links)
  const pages = new Set<string>()
  for (const link of links) {
    const path = linkPath(link.url ?? '', fromDir)
    if (path !== null) pages.add(path)
  }
  return pages
}

/** The directory a Home cell's naming pattern fixes, before any placeholder. */
function patternDir(pattern: string): string | null {
  const placeholder = pattern.indexOf('<')
  if (placeholder < 0) return null
  const literal = pattern.slice(0, placeholder)
  return literal.endsWith('/') ? literal.slice(0, -1) : posix.dirname(literal)
}

/** Judge every Home cell of the ownership table against the tree. */
function ownershipIssues(rows: MdNode[], docs: string[], tree: HomeTree): string[] {
  const issues: string[] = []
  for (const row of rows) {
    const home = (row.children ?? [])[1]
    if (home === undefined) continue
    const links: MdNode[] = []
    collect(home, 'link', links)

    for (const link of links) {
      const target = linkPath(link.url ?? '', OWNERSHIP_DIR)
      if (target === null) continue
      const line = link.position?.start.line ?? home.position?.start.line ?? 0
      if (tree.kind(target) === 'dir') {
        issues.push(`${OWNERSHIP_PAGE}:${line}: Home names a directory; link its ${target}/README.md`)
        continue
      }
      const label = textOf(link).trim()
      if (!label.endsWith('/')) continue
      const index = posix.join(posix.dirname(target), 'README.md')
      if (posix.basename(target) !== 'README.md' || posix.basename(posix.dirname(target)) !== label.slice(0, -1)) {
        issues.push(`${OWNERSHIP_PAGE}:${line}: Home links ${label} but its index page is ${index}`)
      } else if (tree.kind(index) !== 'file') {
        issues.push(`${OWNERSHIP_PAGE}:${line}: index page ${index} does not exist`)
      }
    }

    if (links.length > 0) continue
    const codes: MdNode[] = []
    collect(home, 'inlineCode', codes)
    for (const code of codes) {
      const pattern = (code.value ?? '').trim()
      if (!pattern.startsWith(`${OWNERSHIP_DIR}/`)) continue
      const line = code.position?.start.line ?? home.position?.start.line ?? 0
      const dir = patternDir(pattern)
      if (dir === null || !pattern.endsWith('.md')) {
        issues.push(
          `${OWNERSHIP_PAGE}:${line}: a ${OWNERSHIP_DIR}/ path in the Home column is a link, or a naming pattern carrying a <...> placeholder and a .md end`,
        )
        continue
      }
      if (docs.some((page) => posix.dirname(page) === dir)) {
        issues.push(`${OWNERSHIP_PAGE}:${line}: ${dir} now holds pages; link its index page ${dir}/README.md instead of the pattern`)
      }
    }
  }
  return issues
}

/** Judge every index page against the pages its folder holds, on both locale sides. */
function indexIssues(docs: string[], tree: HomeTree): string[] {
  const issues: string[] = []
  const known = new Set(docs)
  const dirs = [...new Set(docs.map((page) => posix.dirname(page)))].sort((left, right) => left.localeCompare(right))
  for (const dir of dirs) {
    if (dir === '.') continue
    const index = posix.join(dir, 'README.md')
    if (!known.has(index)) continue
    const englishText = tree.text(index)
    if (englishText === null) continue
    const englishLinked = linkedPages(englishText, dir)
    const zhIndex = posix.join(dir, 'README.zh.md')
    const zhText = known.has(zhIndex) ? tree.text(zhIndex) : null
    const zhLinked = zhText === null ? null : linkedPages(zhText, dir)
    for (const child of docs) {
      if (posix.dirname(child) !== dir || posix.basename(child) === 'README.md' || posix.basename(child).endsWith('.zh.md')) {
        continue
      }
      if (!englishLinked.has(child)) {
        issues.push(`${index}: ${child} is not listed in this index; add a row, or move the page out of the folder`)
      }
      if (zhLinked === null) continue
      const counterpart = child.replace(/\.md$/, '.zh.md')
      const expected = known.has(counterpart) ? counterpart : child
      if (!zhLinked.has(expected)) {
        issues.push(`${zhIndex}: ${expected} is not listed in this index; add a row, or move the page out of the folder`)
      }
    }
  }
  return issues
}

/**
 * Judge the ownership table's folder homes and every index page the corpus holds.
 * `docs` is the in-scope page list; `tree` answers what exists.
 */
export function checkHomes(docs: string[], tree: HomeTree): string[] {
  const ownership = tree.text(OWNERSHIP_PAGE)
  if (ownership === null) return [`${OWNERSHIP_PAGE}: the ownership page is missing`]
  const rows = ownershipRows(ownership)
  if (rows.length === 0) return [`${OWNERSHIP_PAGE}: the Ownership table is missing`]
  return [...ownershipIssues(rows, docs, tree), ...indexIssues(docs, tree)]
}

if (isMain(import.meta.url, process.argv[1])) {
  const docs = resolveDocArgs(process.argv.slice(2))
  process.exit(report('folder homes are reachable through their index pages', checkHomes(docs, fileTree())))
}
