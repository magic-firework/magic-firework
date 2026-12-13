package com.magic.firework.docs;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Word ceilings for every authored document. A document with no entry fails the budget gate, so
 * adding a page forces the decision instead of letting a default win by silence.
 */
public final class DocBudgets {

	private static final Map<String, Integer> CEILINGS = new LinkedHashMap<>();

	/** Skill prose: one workflow entry point. */
	private static final int SKILL = 900;
	/** Skill templates: a skeleton plus its writing rules. */
	private static final int TEMPLATE = 400;
	/** Skill references: a table or a checklist a reader loads on demand. */
	private static final int REFERENCE = 900;

	static {
		CEILINGS.put("AGENTS.md", 2500);
		CEILINGS.put(".agents/notes/AGENTS.md", 400);
		CEILINGS.put("docs/AGENTS.md", 900);
		CEILINGS.put("docs/doc-gates.md", 1400);
		CEILINGS.put("docs/failure-handling.md", 400);
		CEILINGS.put("docs/linting.md", 900);
		CEILINGS.put("docs/testing.md", 1000);
		CEILINGS.put("docs/architecture.md", 700);
		CEILINGS.put("docs/content-format.md", 700);
		CEILINGS.put("docs/i18n/README.md", 900);
		CEILINGS.put("docs/i18n/translation-rules.md", 1200);
		CEILINGS.put("docs/i18n/terminology.md", 1500);
		CEILINGS.put("docs/i18n/style-samples.md", 900);
		CEILINGS.put(".agents/notes/docs/2026-12-06-doc-gate-family-verdicts.md", 1600);
		CEILINGS.put(".agents/notes/docs/2026-12-06-surplus-documents.md", 1200);
		CEILINGS.put(".agents/notes/2026-12-06-merge-the-pr-branch.md", 1200);
		CEILINGS.put(".agents/skills/magic-firework-docs/references/gate-failures.md", 1400);
	}

	private DocBudgets() {
	}

	/** Ceiling for a package contract README. */
	private static final int PACKAGE_CONTRACT = 600;

	/**
	 * The English word ceiling for one document.
	 *
	 * @param repoPath repo-relative path joined with {@code /}
	 * @return the ceiling, or {@code null} when the document is unregistered
	 */
	public static Integer ceilingFor(String repoPath) {
		Integer exact = CEILINGS.get(repoPath);
		if (exact != null) {
			return exact;
		}
		if (repoPath.endsWith(".zh.md")) {
			return ceilingFor(repoPath.substring(0, repoPath.length() - ".zh.md".length()) + ".md");
		}
		if (repoPath.startsWith("src/") && repoPath.endsWith("/README.md")) {
			return PACKAGE_CONTRACT;
		}
		if (repoPath.startsWith(".agents/skills/")) {
			if (repoPath.endsWith("/SKILL.md")) {
				return SKILL;
			}
			if (repoPath.endsWith(".md")) {
				return repoPath.contains("/templates/") ? TEMPLATE : REFERENCE;
			}
		}
		return null;
	}

	/** The exact-path registrations, for the hygiene check that no entry outlives its document. */
	public static Map<String, Integer> registrations() {
		return Map.copyOf(CEILINGS);
	}
}
