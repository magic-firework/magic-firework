package com.magic.firework.docs;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * G4: every document has a registered ceiling and stays under it. The ceiling measures the English
 * side in words, so a document has exactly one budget: a Chinese counterpart inherits that number
 * and is not measured a second time.
 */
public final class VerifyDocBudgets {

	private VerifyDocBudgets() {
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
			if (document.endsWith(".zh.md")) {
				continue;
			}
			for (String violation : measure(document, Markdown.read(root, document).lines(), ceiling).violations()) {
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

	/**
	 * Measures one document against a ceiling, reporting the line where the count crosses it.
	 *
	 * @param document repo-relative path, used in the message
	 * @param lines the document's lines
	 * @param ceiling the English word ceiling
	 * @return the violations, at most one
	 */
	static GateReport measure(String document, List<String> lines, int ceiling) {
		GateReport report = new GateReport();
		int words = 0;
		int crossing = 0;
		for (int index = 0; index < lines.size(); index++) {
			words += Markdown.words(List.of(CjkTypography.scannable(lines.get(index))));
			if (crossing == 0 && words > ceiling) {
				crossing = index + 1;
			}
		}
		if (crossing > 0) {
			report.add(document, crossing, words + " words exceeds the ceiling of " + ceiling
					+ "; relocate detail to its owner, condense, and raise the ceiling only with a reason "
					+ "(docs/AGENTS.md, wordcount budgets)");
		}
		return report;
	}
}
