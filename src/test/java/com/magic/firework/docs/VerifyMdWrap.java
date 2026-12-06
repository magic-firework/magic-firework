package com.magic.firework.docs;

import java.nio.file.Path;

/**
 * G5: one paragraph per physical line. A wrapped paragraph makes a bilingual pair drift, because
 * the Chinese side can no longer align one semantic unit against one line. A run of wrapped lines
 * is reported once, at the line the paragraph starts on. Only a real paragraph counts: a setext
 * heading and a multi-line HTML block are not paragraphs, while a lazy blockquote continuation is.
 */
public final class VerifyMdWrap {

	private VerifyMdWrap() {
	}

	/** Checks every Markdown document under {@code root}. */
	public static GateReport check(Path root) {
		GateReport report = new GateReport();
		for (String document : DocSet.markdown(root)) {
			Markdown markdown = Markdown.read(root, document);
			int index = 1;
			while (index < markdown.lines().size()) {
				if (!markdown.wrapContinues(index - 1, index)) {
					index++;
					continue;
				}
				int end = index;
				while (end + 1 < markdown.lines().size() && markdown.wrapContinues(end, end + 1)) {
					end++;
				}
				report.add(document, index, "hard-wrapped paragraph continues on "
						+ where(index + 1, end + 1) + "; keep one paragraph on one physical line and let the "
						+ "editor wrap");
				index = end + 1;
			}
		}
		return report;
	}

	private static String where(int first, int last) {
		return first == last ? "line " + first : "lines " + first + "-" + last;
	}
}
