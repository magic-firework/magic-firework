package com.magic.firework.docs;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * G4: every document has a registered ceiling and stays under it. The Chinese side is measured in
 * characters against twice its English word ceiling, so a translation cannot quietly grow.
 */
public final class DocBudgetGate {

	private DocBudgetGate() {
	}

	/** Checks every Markdown document under {@code root}. */
	public static GateReport check(Path root) {
		GateReport report = new GateReport();
		List<String> documents = DocSet.markdown(root);
		for (String document : documents) {
			Integer ceiling = DocBudgets.ceilingFor(document);
			if (ceiling == null) {
				report.add(document, 0, "no word budget is registered for this document; add a ceiling to "
						+ "DocBudgets, or relocate the content into a document that owns it");
				continue;
			}
			Markdown markdown = Markdown.read(root, document);
			StringBuilder prose = new StringBuilder();
			for (String line : markdown.lines()) {
				prose.append(CjkTypography.scannable(line)).append('\n');
			}
			String text = prose.toString();
			for (String violation : measure(document, text, ceiling).violations()) {
				report.add(violation);
			}
		}
		for (Map.Entry<String, Integer> registration : DocBudgets.registrations().entrySet()) {
			if (!documents.contains(registration.getKey())) {
				report.add(registration.getKey(), 0, "the budget entry names no document — renamed or removed? "
						+ "Update DocBudgets in the same change");
			}
		}
		return report;
	}

	/** Measures one document against a ceiling; fixture tests call this directly. */
	public static GateReport measure(String document, String text, int ceiling) {
		GateReport report = new GateReport();
		if (document.endsWith(".zh.md")) {
			checkCharacters(document, text, ceiling, report);
		} else {
			checkWords(document, text, ceiling, report);
		}
		return report;
	}

	private static void checkWords(String document, String text, int ceiling, GateReport report) {
		String stripped = text.strip();
		int words = stripped.isEmpty() ? 0 : stripped.split("\\s+").length;
		if (words > ceiling) {
			exceeded(document, words, ceiling, "words", report);
		}
	}

	private static void checkCharacters(String document, String text, int ceiling, GateReport report) {
		String compact = text.replaceAll("\\s", "");
		int characters = compact.isEmpty() ? 0 : compact.codePointCount(0, compact.length());
		int limit = ceiling * 2;
		if (characters > limit) {
			exceeded(document, characters, limit, "characters", report);
		}
	}

	private static void exceeded(String document, int measured, int limit, String unit, GateReport report) {
		report.add(document, 0, measured + " " + unit + " exceeds the ceiling of " + limit
				+ "; relocate detail to its owner, condense, and raise the ceiling only with a reason "
				+ "(docs/AGENTS.md, wordcount budgets)");
	}
}
