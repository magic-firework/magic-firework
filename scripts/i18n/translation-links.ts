import { posix } from 'node:path'
import {
  isScopeSource,
  locateSwitcher,
  parseMarkdown,
  type MdNode,
  type Violation,
} from './translation-pairing.ts'

export interface LinkContext {
  side: 'en' | 'zh'
  /** Repository-relative path of the file whose links are examined. */
  file: string
  sourcePath: string
  zhPath: string
  isExcluded: (path: string) => boolean
  exists: (path: string) => boolean
}

export interface LinkSite {
  line: number
  start: number
  end: number
  /** The authored destination, query and fragment included. */
  raw: string
  /** Authored destination without query and fragment. */
  path: string
  /** Query and fragment, exactly as authored. */
  suffix: string
  /** Repository-relative target of `path`. */
  target: string
}

export interface LinkProblem {
  line: number
  message: string
}

const INLINE_DESTINATION = /\]\(\s*([^()]*?)\s*\)$/d
const DEFINITION_DESTINATION = /^\[[^\]]*\]:[ \t]*(\S+)[ \t]*$/d
const SAFE_DESTINATION = /^[A-Za-z0-9._/:#%-]+$/

export function splitTarget(raw: string): { path: string; suffix: string } {
  const hash = raw.indexOf('#')
  const query = raw.indexOf('?')
  const cutoffs = [hash, query].filter(index => index >= 0)
  if (cutoffs.length === 0) return { path: raw, suffix: '' }
  const cutoff = Math.min(...cutoffs)
  return { path: raw.slice(0, cutoff), suffix: raw.slice(cutoff) }
}

export function resolveTarget(file: string, rawPath: string): string {
  const base = posix.dirname(file)
  return posix.normalize(base === '.' ? rawPath : `${base}/${rawPath}`)
}

/** Only relative document links carry a locale; external URLs, anchors and assets do not. */
export function isRelativeDocumentLink(raw: string): boolean {
  if (raw.length === 0 || raw.startsWith('#') || raw.startsWith('/')) return false
  if (/^[A-Za-z][A-Za-z0-9+.-]*:/.test(raw)) return false
  return splitTarget(raw).path.endsWith('.md')
}

function destinationSpan(
  node: MdNode,
  markdown: string,
): { start: number; end: number; raw: string } | { problem: string } {
  const position = node.position
  if (!position) return { problem: 'link has no source position; write it as [text](path.md)' }

  const full = markdown.slice(position.start.offset, position.end.offset)
  if (node.type === 'definition') {
    const match = DEFINITION_DESTINATION.exec(full)
    const span = match?.indices?.[1]
    if (!match || !span) {
      return { problem: 'reference definition must hold a single destination on one line' }
    }
    return {
      start: position.start.offset + span[0],
      end: position.start.offset + span[1],
      raw: match[1] as string,
    }
  }

  if (full.startsWith('<') && full.endsWith('>') && !full.includes('](')) {
    return { start: position.start.offset + 1, end: position.end.offset - 1, raw: full.slice(1, -1) }
  }

  const match = INLINE_DESTINATION.exec(full)
  const span = match?.indices?.[1]
  if (!match || !span) {
    return { problem: 'inline link destination cannot be located; write it as [text](path.md)' }
  }
  if (match[1]?.startsWith('<') === true) {
    return { problem: 'angle-bracket link destination is not rewrite-safe; write it as [text](path.md)' }
  }
  if (/\s/.test(match[1] ?? '')) {
    return { problem: 'link destination carries a title; drop the title so the locale can be rewritten' }
  }
  return {
    start: position.start.offset + span[0],
    end: position.start.offset + span[1],
    raw: match[1] as string,
  }
}

export function collectLinkSites(
  markdown: string,
  context: LinkContext,
): { sites: LinkSite[]; problems: LinkProblem[] } {
  const tree = parseMarkdown(markdown)
  const switcher = locateSwitcher(tree, markdown)
  const sites: LinkSite[] = []
  const problems: LinkProblem[] = []

  const inSwitcher = (node: MdNode): boolean => {
    const position = node.position
    if (!switcher || !position) return false
    return position.start.offset < switcher.range.end && position.end.offset > switcher.range.start
  }

  const visit = (node: MdNode): void => {
    if (inSwitcher(node)) return
    if (node.type === 'link' || node.type === 'definition') {
      const span = destinationSpan(node, markdown)
      if ('problem' in span) {
        const { path } = splitTarget(node.url ?? '')
        if (isRelativeDocumentLink(node.url ?? '') || path.endsWith('.md')) {
          problems.push({ line: node.position?.start.line ?? 1, message: span.problem })
        }
      } else if (isRelativeDocumentLink(span.raw)) {
        const { path, suffix } = splitTarget(span.raw)
        sites.push({
          line: node.position?.start.line ?? 1,
          start: span.start,
          end: span.end,
          raw: span.raw,
          path,
          suffix,
          target: resolveTarget(context.file, path),
        })
      }
    }
    for (const child of node.children ?? []) visit(child)
  }

  for (const child of tree.children ?? []) visit(child)
  return { sites, problems }
}

export function sourceOfTarget(target: string): string {
  return target.endsWith('.zh.md') ? `${target.slice(0, -'.zh.md'.length)}.md` : target
}

export function localizedTarget(path: string, side: 'en' | 'zh'): string {
  const source = sourceOfTarget(path)
  return side === 'en' ? source : `${source.slice(0, -'.md'.length)}.zh.md`
}

function inCorpus(target: string, context: LinkContext): boolean {
  const source = sourceOfTarget(target)
  return isScopeSource(source) && context.exists(source) && !context.isExcluded(source)
}

/** The authored path a link must use on this side, or null when the target is outside the corpus. */
export function expectedPath(site: LinkSite, context: LinkContext): string | null {
  if (!inCorpus(site.target, context)) return null
  return localizedTarget(site.path, context.side)
}

/**
 * A relative document link must resolve to a file. A pair is checked as two sides, so each
 * side's own targets are judged: the source exists check never reaches a counterpart that a
 * documentation gate does not scan, and a link normalized to the same source target can still
 * be dead on the side that authored it.
 */
export function checkLinkTargets(
  sites: LinkSite[],
  context: LinkContext,
): { line: number; message: string }[] {
  const problems: { line: number; message: string }[] = []
  for (const site of sites) {
    if (context.exists(site.target)) continue
    problems.push({
      line: site.line,
      message: `link target "${site.raw}" does not exist; point it at a file on disk or delete the link`,
    })
  }
  return problems
}

export function checkLinkLocales(
  sites: LinkSite[],
  context: LinkContext,
): { line: number; message: string }[] {
  const problems: { line: number; message: string }[] = []
  for (const site of sites) {
    const expected = expectedPath(site, context)
    if (expected === null || expected === site.path) continue
    problems.push({
      line: site.line,
      message: `link target "${site.raw}" uses the wrong locale; expected "${expected}${site.suffix}"`,
    })
  }
  return problems
}

export interface Normalization {
  content: string
  problems: LinkProblem[]
}

/**
 * Rewrites every in-corpus link to the source-side path so both sides hash and sign identically.
 * An edit is accepted only when it cannot change how the destination parses; the result is
 * re-parsed and checked, so offsets are never shifted by guesswork.
 */
export function normalizeDocument(markdown: string, context: LinkContext): Normalization {
  const { sites, problems } = collectLinkSites(markdown, context)
  const edits: { start: number; end: number; text: string }[] = []

  for (const site of sites) {
    if (!inCorpus(site.target, context)) continue
    const neutral = sourceOfTarget(site.path)
    if (neutral === site.path) continue
    if (!SAFE_DESTINATION.test(site.path) || !SAFE_DESTINATION.test(neutral)) {
      problems.push({
        line: site.line,
        message: `link destination "${site.raw}" is not a plain path; rewrite it by hand as "${neutral}${site.suffix}"`,
      })
      continue
    }
    edits.push({ start: site.start, end: site.start + site.path.length, text: neutral })
  }

  if (edits.length === 0) return { content: markdown, problems }

  let content = markdown
  for (const edit of [...edits].sort((left, right) => right.start - left.start)) {
    content = `${content.slice(0, edit.start)}${edit.text}${content.slice(edit.end)}`
  }

  const reparsed = collectLinkSites(content, context)
  const wanted = sites.map(site =>
    inCorpus(site.target, context) ? sourceOfTarget(site.path) : site.path,
  )
  const found = reparsed.sites.map(site => site.path)
  if (wanted.length !== found.length || wanted.some((path, index) => path !== found[index])) {
    return {
      content: markdown,
      problems: [
        ...problems,
        {
          line: 1,
          message:
            'rewriting link locales changed how the document parses; fix the links by hand and re-record',
        },
      ],
    }
  }
  return { content, problems: [...problems, ...reparsed.problems] }
}

export function linkViolations(
  path: string,
  problems: { line: number; message: string }[],
): Violation[] {
  return problems.map(problem => ({ path, line: problem.line, message: problem.message }))
}
