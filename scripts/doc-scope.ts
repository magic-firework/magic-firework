import { existsSync, readdirSync, readFileSync, statSync } from 'node:fs'
import { dirname, join, relative, resolve, sep } from 'node:path'
import { fileURLToPath, pathToFileURL } from 'node:url'

/** The repository root, derived from this file's location. */
export const repoRoot = resolve(dirname(fileURLToPath(import.meta.url)), '..')

/**
 * The roots the documentation gates judge: the root pages and every page under
 * `docs/`, both locales. This list and `SCOPE_EXCLUSIONS` are the only answers to
 * "which page does a documentation gate read"; no gate keeps its own page list.
 */
export const GATE_ROOTS = ['README.md', 'README.zh.md', 'AGENTS.md', 'docs']

/** Directory names no Markdown walk enters: build output, local state, vendored trees. */
export const SKIP_DIRS = new Set([
  '.git',
  '.gradle',
  '.pi',
  '.ruff_cache',
  '.settings',
  '.vscode',
  'bin',
  'build',
  'logs',
  'node_modules',
  'out',
  'run',
  'third_party',
  'vendor',
])

/** Repository-relative prefixes no walk enters: fixture corpora the gates read as data. */
export const SKIP_PREFIXES = ['scripts/fixtures']

export interface ScopeExclusion {
  /** One page, or a directory whose pages all stay unjudged, written with a trailing `/**`. */
  path: string
  /** Why no documentation gate judges it, so the next reader inherits the decision, not the mystery. */
  reason: string
}

/**
 * The Markdown pages no documentation gate judges. A page lands here only with a
 * reason; `verify-doc-coverage` decides that every page the walk finds is either
 * judged or recorded here, so a page cannot fall between the lists unnoticed.
 */
export const SCOPE_EXCLUSIONS: ScopeExclusion[] = [
  {
    path: 'docs/i18n/terminology.md',
    reason:
      'Imported glossary from another project: it fixes terms this repository does not use, and its table is a lookup, not this repository prose.',
  },
  {
    path: 'docs/i18n/style-samples.md',
    reason:
      'Imported sample set: the sample paragraphs quote illustrative paths that resolve nowhere here, so judging them would rewrite the samples themselves.',
  },
  {
    path: 'docs/i18n/translation-prompt.md',
    reason: 'Pipeline asset whose body enters a model request verbatim; a formatting gate must not reshape it.',
  },
  {
    path: '.agents/skills/**',
    reason: 'Process files a session loads, single-language by design and owned by their own folder.',
  },
  {
    path: 'CHANGELOG.md',
    reason: 'Release history: the current-state rules of docs/AGENTS.md do not apply to a record of what landed.',
  },
  {
    path: '.github/PULL_REQUEST_TEMPLATE.md',
    reason: 'A form filled per pull request rather than a page read in order; the PR review owns its wording.',
  },
]

/** True when `path` is the excluded page itself or sits below an excluded directory. */
export function matchesExclusion(path: string, entry: string): boolean {
  if (!entry.endsWith('/**')) return path === entry
  const prefix = entry.slice(0, -'/**'.length)
  return path === prefix || path.startsWith(`${prefix}/`)
}

/** True when a directory prefix keeps the walk out of `path`. */
function skippedPrefix(path: string): boolean {
  return SKIP_PREFIXES.some((prefix) => path === prefix || path.startsWith(`${prefix}/`))
}

/**
 * Every Markdown page the repository holds, repository-relative and ordered.
 * This is the one walk: the documentation gates, the pairing gate, and the
 * coverage gate all read its answer, so a new tree cannot be visible to one
 * check and invisible to the others.
 */
export function walkMarkdown(root: string = repoRoot, dir = ''): string[] {
  const out: string[] = []
  for (const entry of readdirSync(join(root, dir), { withFileTypes: true })) {
    const path = dir === '' ? entry.name : `${dir}/${entry.name}`
    if (entry.isDirectory()) {
      if (SKIP_DIRS.has(entry.name) || skippedPrefix(path)) continue
      out.push(...walkMarkdown(root, path))
      continue
    }
    if (entry.isFile() && entry.name.endsWith('.md')) out.push(path)
  }
  return out.sort((left, right) => left.localeCompare(right))
}

/** True when a page sits under a root a documentation gate reads. */
export function underGateRoots(path: string): boolean {
  return GATE_ROOTS.some((root) => path === root || path.startsWith(`${root}/`))
}

/** True when `SCOPE_EXCLUSIONS` records that no documentation gate judges `path`. */
export function excludedByScope(path: string): boolean {
  return SCOPE_EXCLUSIONS.some((entry) => matchesExclusion(path, entry.path))
}

/** Every page a documentation gate judges: under a gate root, and not excluded. */
export function inScopeDocs(root: string = repoRoot): string[] {
  return walkMarkdown(root).filter((path) => underGateRoots(path) && !excludedByScope(path))
}

/**
 * The paired corpus: a page under `docs/`, or a root-named README at any depth,
 * English side only. Both consumers share this predicate so "paired" and
 * "judged" can differ without either list guessing at the other.
 */
export function isScopeSource(path: string): boolean {
  if (!path.endsWith('.md') || path.endsWith('.zh.md')) return false
  if (path.startsWith('docs/')) return true
  const name = path.slice(path.lastIndexOf('/') + 1)
  return /^readme\.md$/i.test(name)
}

/**
 * Pairing exclusions from `scripts/i18n/manifest.json`: pages that are never
 * paired. Being excluded here says nothing about which gates judge a page.
 */
export function pairingExclusions(root: string = repoRoot): string[] {
  const path = join(root, 'scripts/i18n/manifest.json')
  if (!existsSync(path)) return []
  const parsed = JSON.parse(readFileSync(path, 'utf8')) as { excluded?: { path?: string }[] }
  return (parsed.excluded ?? []).flatMap((entry) => (entry.path ? [entry.path] : []))
}

/**
 * Turn command-line path arguments into repository-relative Markdown files.
 * No arguments means the default scope, so a gate run by CI needs no list.
 */
export function resolveDocArgs(args: string[], root: string = repoRoot): string[] {
  if (args.length === 0) return inScopeDocs(root)
  const out: string[] = []
  for (const arg of args) {
    const abs = resolve(root, arg)
    if (!existsSync(abs)) continue
    if (statSync(abs).isDirectory()) {
      const prefix = relative(root, abs).split(sep).join('/')
      out.push(...walkMarkdown(root).filter((path) => path === prefix || path.startsWith(`${prefix}/`)))
    } else {
      out.push(relative(root, abs).split(sep).join('/'))
    }
  }
  return [...new Set(out)].filter((path) => !excludedByScope(path)).sort((left, right) => left.localeCompare(right))
}

export interface DocFile {
  path: string
  text: string
}

export function readDocs(paths: string[], root: string = repoRoot): DocFile[] {
  return paths.map((path) => ({ path, text: readFileSync(join(root, path), 'utf8') }))
}

/** True when the module was started directly, so tests can import it without running the CLI. */
export function isMain(moduleUrl: string, argv1: string | undefined): boolean {
  return argv1 !== undefined && pathToFileURL(resolve(argv1)).href === moduleUrl
}

/** `path:line: message`, the one output shape every gate uses. */
export function report(title: string, issues: string[]): number {
  for (const issue of issues) console.log(issue)
  if (issues.length === 0) {
    console.log(`ok    ${title}`)
    return 0
  }
  console.error(`FAIL  ${title} (${issues.length} issue(s))`)
  return 1
}
