package com.magic.firework.docs;

import java.util.List;

/** Compares the structural signature of a bilingual pair. */
public final class PairSignature {

	private PairSignature() {
	}

	/**
	 * Normalizes a link target for comparison: a Chinese-side document link and its English
	 * counterpart name the same semantic target, so {@code foo.zh.md} compares as {@code foo.md}.
	 *
	 * @param target the link target as written
	 * @return the comparable target
	 */
	public static String normalizeTarget(String target) {
		String trimmed = target.startsWith("./") ? target.substring(2) : target;
		if (trimmed.endsWith(".zh.md")) {
			return trimmed.substring(0, trimmed.length() - ".zh.md".length()) + ".md";
		}
		return trimmed;
	}

	/**
	 * Reports the first structural difference between the two sides, if any, at the line that carries
	 * the element on the Chinese side.
	 *
	 * @param english the English document
	 * @param chinese the Chinese counterpart
	 * @param report collects the violation
	 */
	public static void compare(Markdown english, Markdown chinese, GateReport report) {
		List<Markdown.Token> left = english.signature();
		List<Markdown.Token> right = chinese.signature();
		int limit = Math.min(left.size(), right.size());
		for (int index = 0; index < limit; index++) {
			Markdown.Token source = left.get(index);
			Markdown.Token target = right.get(index);
			if (!source.text().equals(target.text())) {
				report.add(chinese.path(), target.line(), "structure token " + (index + 1) + " does not mirror "
						+ english.path() + ":" + source.line() + ": English has " + source.text() + ", Chinese has "
						+ target.text());
				return;
			}
		}
		if (left.size() > right.size()) {
			Markdown.Token extra = left.get(limit);
			report.add(chinese.path(), Math.max(1, chinese.lines().size()), english.path() + ":"
					+ extra.line() + " has structure token " + (limit + 1) + " (" + extra.text()
					+ ") with no Chinese counterpart");
		} else if (right.size() > left.size()) {
			report.add(chinese.path(), right.get(limit).line(), "structure token " + (limit + 1) + " ("
					+ right.get(limit).text() + ") has no English counterpart in " + english.path());
		}
	}
}
