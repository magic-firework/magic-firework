// Rule (docs/AGENTS.md, "Gate limits"): the pages a documentation gate reads come
// from scripts/doc-scope.ts, and every page the repository holds is either judged
// by a documentation gate or recorded there as excluded with a reason. This gate
// decides membership only: it cannot tell whether a recorded reason is honest,
// whether an excluded page belongs in that list, whether a budgeted page is the
// right page to budget, or whether any gate judges a page well.
import { SCOPE_EXCLUSIONS, type ScopeExclusion, inScopeDocs, matchesExclusion, pairingExclusions, repoRoot, report, walkMarkdown } from './doc-scope.ts'
import { isMain } from './doc-scope.ts'
import { MANIFEST_PATH, readManifest } from './verify-doc-budgets.ts'
import { PAGE as CONTENT_PAGE } from './verify-content-tokens.ts'

export interface CoverageWorld {
  /** Every Markdown page the one walk finds. */
  pages: string[]
  /** The pages a documentation gate judges. */
  judged: string[]
  /** The exclusions recorded in scripts/doc-scope.ts. */
  exclusions: ScopeExclusion[]
  /** The pages scripts/doc-budgets.json records a ceiling for. */
  budgets: string[]
  /** The one page verify-content-tokens reads. */
  contentPage: string
  /** The pages scripts/i18n/manifest.json excludes from pairing. */
  pairingExcluded: string[]
}

function inList(path: string, pages: string[]): boolean {
  return pages.includes(path)
}

function covered(path: string, world: CoverageWorld): boolean {
  return inList(path, world.judged) || world.exclusions.some((entry) => matchesExclusion(path, entry.path))
}

/** One repair instruction per page that falls between the lists; empty means every page is owned. */
export function checkCoverage(world: CoverageWorld): string[] {
  const issues: string[] = []

  for (const page of world.pages) {
    if (!covered(page, world)) {
      issues.push(
        `${page}: no check reads this page; judge it by adding it under GATE_ROOTS, or record it in SCOPE_EXCLUSIONS with a reason, in scripts/doc-scope.ts`,
      )
    }
  }

  for (const exclusion of world.exclusions) {
    if (exclusion.reason.trim() === '') {
      issues.push(`${exclusion.path}: SCOPE_EXCLUSIONS records no reason; a page stays unjudged only with the reason it does`)
      continue
    }
    if (!world.pages.some((page) => matchesExclusion(page, exclusion.path))) {
      issues.push(
        `${exclusion.path}: SCOPE_EXCLUSIONS records a page no walk finds; delete the entry, or restore the page it describes (scripts/doc-scope.ts)`,
      )
    }
  }

  for (const page of world.budgets) {
    if (!inList(page, world.judged)) {
      issues.push(
        `${page}: ${MANIFEST_PATH} records a ceiling for a page no documentation gate reads; budget a judged page, or add this one under GATE_ROOTS in scripts/doc-scope.ts`,
      )
    }
  }

  if (!inList(world.contentPage, world.judged)) {
    issues.push(
      `${world.contentPage}: verify-content-tokens reads a page no documentation gate judges; add it under GATE_ROOTS in scripts/doc-scope.ts`,
    )
  }

  for (const page of world.pairingExcluded) {
    if (covered(page, world)) continue
    issues.push(
      `${page}: excluded from pairing, and no documentation gate reads it either; judge it, or record the reason in SCOPE_EXCLUSIONS (scripts/doc-scope.ts)`,
    )
  }

  return issues
}

/** The repository as the gate sees it, so the CLI and its tests share one shape. */
export function repositoryWorld(root: string = repoRoot): CoverageWorld {
  const manifest = readManifest(root)
  return {
    pages: walkMarkdown(root),
    judged: inScopeDocs(root),
    exclusions: SCOPE_EXCLUSIONS,
    budgets: 'error' in manifest ? [] : Object.keys(manifest.ceilings),
    contentPage: CONTENT_PAGE,
    pairingExcluded: pairingExclusions(root),
  }
}

if (isMain(import.meta.url, process.argv[1])) {
  process.exit(report('every page is read by a check that owns it', checkCoverage(repositoryWorld())))
}
