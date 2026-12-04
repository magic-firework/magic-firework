package com.magic.firework.docs;

import java.nio.file.Path;

/**
 * G5: one paragraph per physical line. A wrapped paragraph makes a bilingual pair drift, because
 * the Chinese side can no longer align one semantic unit against one line.
 */
public final class MdWrapGate {

	private MdWrapGate() {
	}

	/** Checks every Markdown document under {@code root}. */
	public static GateReport check(Path root) {
		GateReport report = new GateReport();
		for (String document : DocSet.markdown(root)) {
			Markdown markdown = Markdown.read(root, document);
			for (int index = 1; index < markdown.lines().size(); index++) {
				if (markdown.kindAt(index) == Markdown.LineKind.PROSE
						&& markdown.kindAt(index - 1) == Markdown.LineKind.PROSE) {
					report.add(document, index + 1, "hard-wrapped paragraph; keep one paragraph on one "
							+ "physical line and let the editor wrap");
				}
			}
		}
		return report;
	}
}
