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
	 * Reports the first structural difference between the two sides, if any.
	 *
	 * @param english the English document
	 * @param chinese the Chinese counterpart
	 * @param report collects the violation
	 */
	public static void compare(Markdown english, Markdown chinese, GateReport report) {
		List<String> left = english.signature();
		List<String> right = chinese.signature();
		int limit = Math.min(left.size(), right.size());
		for (int index = 0; index < limit; index++) {
			if (!left.get(index).equals(right.get(index))) {
				report.add(chinese.path(), 0, "structure token " + (index + 1) + " does not mirror "
						+ english.path() + ": English has " + left.get(index) + ", Chinese has " + right.get(index));
				return;
			}
		}
		if (left.size() != right.size()) {
			report.add(chinese.path(), 0, "structure does not mirror " + english.path() + ": "
					+ left.size() + " English tokens against " + right.size() + " Chinese tokens");
		}
	}
}
