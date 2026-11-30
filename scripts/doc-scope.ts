import { existsSync, readdirSync, readFileSync, statSync } from 'node:fs'
import { dirname, join, relative, resolve, sep } from 'node:path'
import { fileURLToPath, pathToFileURL } from 'node:url'

/** The repository root, derived from this file's location. */
export const repoRoot = resolve(dirname(fileURLToPath(import.meta.url)), '..')

/** Files and directories every documentation gate reads by default. */
export const INCLUDE = ['README.md', 'AGENTS.md', 'comments.md', 'docs']

/** Frozen snapshots and imported reference pages: never rewritten, never judged. */
export const FROZEN_OR_IMPORTED = [
  'docs/engineering-review.md',
  'docs/i18n/terminology.md',
  'docs/i18n/style-samples.md',
  'docs/i18n/translation-prompt.md',
]

const SKIP_DIRS = new Set([
  '.git',
  '.gradle',
  '.pi',
  '.agents',
  'build',
  'bin',
  'logs',
  'node_modules',
  'out',
  'run',
  'scripts',
  'src',
  'third_party',
  'vendor',
])

/** Paths the pairing gate excludes stay out of the documentation gates too. */
export function manifestExcluded(root: string = repoRoot): string[] {
  const path = join(root, 'scripts/i18n/manifest.json')
  if (!existsSync(path)) return []
  const parsed = JSON.parse(readFileSync(path, 'utf8')) as { excluded?: { path?: string }[] }
  return (parsed.excluded ?? []).flatMap((entry) => (entry.path ? [entry.path] : []))
}

export function excludedDocs(root: string = repoRoot): Set<string> {
  return new Set([...FROZEN_OR_IMPORTED, ...manifestExcluded(root)])
}

function walk(dir: string, root: string, out: string[]): void {
  for (const name of readdirSync(dir).sort((left, right) => left.localeCompare(right))) {
    if (SKIP_DIRS.has(name)) continue
    const abs = join(dir, name)
    if (statSync(abs).isDirectory()) {
      walk(abs, root, out)
    } else if (name.endsWith('.md')) {
      out.push(relative(root, abs).split(sep).join('/'))
    }
  }
}

/** Every documentation page a gate may judge, relative to the repository root. */
export function inScopeDocs(root: string = repoRoot): string[] {
  const excluded = excludedDocs(root)
  const found: string[] = []
  for (const entry of INCLUDE) {
    const abs = join(root, entry)
    if (!existsSync(abs)) continue
    if (statSync(abs).isDirectory()) walk(abs, root, found)
    else found.push(entry)
  }
  return [...new Set(found)].filter((path) => !excluded.has(path)).sort((left, right) => left.localeCompare(right))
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
    if (statSync(abs).isDirectory()) walk(abs, root, out)
    else out.push(relative(root, abs).split(sep).join('/'))
  }
  return [...new Set(out)].filter((path) => !excludedDocs(root).has(path)).sort((left, right) => left.localeCompare(right))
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
