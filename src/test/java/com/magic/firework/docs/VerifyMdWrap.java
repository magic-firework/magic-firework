package com.magic.firework.docs;

import java.nio.file.Path;

/**
 * G5: one paragraph per physical line. A wrapped paragraph makes a bilingual pair drift, because
 * the Chinese side can no longer align one semantic unit against one line. A run of wrapped lines
 * is reported once, at the line the paragraph starts on.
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
				if (!wrapped(markdown, index - 1, index)) {
					index++;
					continue;
				}
				int end = index;
				while (end + 1 < markdown.lines().size() && wrapped(markdown, end, end + 1)) {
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

	/**
	 * Whether {@code current} continues the text of {@code previous} instead of starting something
	 * new: prose after prose, a quote line after a quote line, or a list continuation line.
	 */
	private static boolean wrapped(Markdown markdown, int previous, int current) {
		Markdown.LineKind left = markdown.kindAt(previous);
		if (left != markdown.kindAt(current)) {
			return false;
		}
		if (left == Markdown.LineKind.PROSE || left == Markdown.LineKind.QUOTE) {
			return true;
		}
		if (left != Markdown.LineKind.LIST) {
			return false;
		}
		String line = markdown.lines().get(current);
		if (Markdown.startsListItem(line)) {
			return false;
		}
		int indent = Markdown.leadingSpaces(line) - Markdown.leadingSpaces(markdown.lines().get(previous));
		return indent < 4;
	}

	private static String where(int first, int last) {
		return first == last ? "line " + first : "lines " + first + "-" + last;
	}
}
