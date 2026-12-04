package com.magic.firework.docs;

import java.util.regex.Pattern;

/**
 * The mechanically checkable half of the Chinese typography rules: no full-width ASCII, one
 * half-width space between Chinese and Latin or digits, full-width sentence marks in Chinese
 * prose, and 你 rather than 您. Dashes, 顿号 choice, and proper-noun casing need a reader and stay
 * with review.
 */
public final class CjkTypography {

	private static final Pattern HTML_TAG = Pattern.compile("<[^>]*>");
	private static final Pattern LINK_TARGET = Pattern.compile("\\]\\([^)]*\\)");
	private static final Pattern TRAILING_SPACE = Pattern.compile("[ \t]+$");

	/** U+60A8, the polite second person the repository does not use. */
	private static final int POLITE_YOU = 0x60A8;

	private CjkTypography() {
	}

	/** Checks one Chinese document, reporting every line that breaks a rule. */
	public static void check(Markdown document, GateReport report) {
		for (int index = 0; index < document.lines().size(); index++) {
			if (document.kindAt(index) == Markdown.LineKind.FENCE) {
				continue;
			}
			String raw = document.lines().get(index);
			int line = index + 1;
			if (TRAILING_SPACE.matcher(raw).find()) {
				report.add(document.path(), line, "trailing whitespace");
			}
			checkLine(scannable(raw), document.path(), line, report);
		}
	}

	/**
	 * The prose of one line: inline code spans, link targets, and HTML tags are removed, because a
	 * command, a path, or an attribute is not prose. Both this gate and the budget gate measure it.
	 */
	public static String scannable(String line) {
		String withoutCode = Markdown.stripInlineCode(line);
		String withoutTargets = LINK_TARGET.matcher(withoutCode).replaceAll(")");
		return HTML_TAG.matcher(withoutTargets).replaceAll(" ");
	}

	private static void checkLine(String line, String path, int number, GateReport report) {
		for (int index = 0; index < line.length(); ) {
			int codePoint = line.codePointAt(index);
			int nextIndex = index + Character.charCount(codePoint);
			int next = nextIndex < line.length() ? line.codePointAt(nextIndex) : -1;
			if (isFullWidthAscii(codePoint)) {
				report.add(path, number, "full-width ASCII (" + new String(Character.toChars(codePoint))
						+ "); write half-width letters and digits");
			}
			if (codePoint == POLITE_YOU) {
				report.add(path, number, "use U+4F60 (ni) as the second person, not U+60A8");
			}
			if (isHan(codePoint)) {
				if (isAsciiLetterOrDigit(next)) {
					report.add(path, number,
							"a Han character touches a Latin letter or digit; leave one half-width space");
				}
				if (isAsciiSentenceMark(next)) {
					report.add(path, number, "use the full-width mark after Chinese prose");
				}
			}
			if (isAsciiLetterOrDigit(codePoint) && isHan(next)) {
				report.add(path, number, "a Latin letter or digit touches a Han character; leave one half-width space");
			}
			index = nextIndex;
		}
	}

	private static boolean isFullWidthAscii(int codePoint) {
		return (codePoint >= 0xFF10 && codePoint <= 0xFF19)
				|| (codePoint >= 0xFF21 && codePoint <= 0xFF3A)
				|| (codePoint >= 0xFF41 && codePoint <= 0xFF5A);
	}

	private static boolean isHan(int codePoint) {
		return codePoint >= 0 && Character.UnicodeScript.of(codePoint) == Character.UnicodeScript.HAN;
	}

	private static boolean isAsciiLetterOrDigit(int codePoint) {
		return codePoint > 0 && codePoint < 0x80 && Character.isLetterOrDigit(codePoint);
	}

	private static boolean isAsciiSentenceMark(int codePoint) {
		return codePoint == ',' || codePoint == '.' || codePoint == ';'
				|| codePoint == ':' || codePoint == '?' || codePoint == '!';
	}
}
