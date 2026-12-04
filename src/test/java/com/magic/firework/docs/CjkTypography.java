package com.magic.firework.docs;

import java.util.regex.Matcher;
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

	/** How many characters of context a violation quotes on each side. */
	private static final int SNIPPET_CONTEXT = 6;

	/** Checks one Chinese document, reporting every line that breaks a rule. */
	public static void check(Markdown document, GateReport report) {
		for (int index = 0; index < document.lines().size(); index++) {
			Markdown.LineKind kind = document.kindAt(index);
			if (kind == Markdown.LineKind.FENCE || kind == Markdown.LineKind.CODE) {
				continue;
			}
			String raw = document.lines().get(index);
			int line = index + 1;
			Matcher trailing = TRAILING_SPACE.matcher(raw);
			if (trailing.find()) {
				int column = raw.codePointCount(0, trailing.start()) + 1;
				report.add(document.path(), line, column, "trailing whitespace");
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
		int column = 1;
		for (int index = 0; index < line.length(); ) {
			int codePoint = line.codePointAt(index);
			int nextIndex = index + Character.charCount(codePoint);
			int next = nextIndex < line.length() ? line.codePointAt(nextIndex) : -1;
			int nextEnd = next < 0 ? nextIndex : nextIndex + Character.charCount(next);
			if (isFullWidthAscii(codePoint)) {
				report.add(path, number, column, "full-width ASCII (" + character(codePoint)
						+ "); write half-width letters and digits" + snippet(line, index, nextIndex));
			}
			if (codePoint == POLITE_YOU) {
				report.add(path, number, column,
						"use U+4F60 (ni) as the second person, not U+60A8" + snippet(line, index, nextIndex));
			}
			if (isHan(codePoint)) {
				if (isAsciiLetterOrDigit(next)) {
					report.add(path, number, column, "a Han character touches a Latin letter or digit; "
							+ "leave one half-width space" + snippet(line, index, nextEnd));
				}
				if (isAsciiSentenceMark(next)) {
					report.add(path, number, column,
							"use the full-width mark after Chinese prose" + snippet(line, index, nextEnd));
				}
			}
			if (isAsciiLetterOrDigit(codePoint) && isHan(next)) {
				report.add(path, number, column, "a Latin letter or digit touches a Han character; "
						+ "leave one half-width space" + snippet(line, index, nextEnd));
			}
			index = nextIndex;
			column++;
		}
	}

	/**
	 * The characters around a violation, so a reader finds it in a paragraph that occupies one long
	 * line. Truncation is marked with an ellipsis.
	 */
	private static String snippet(String line, int start, int end) {
		int from = start;
		int before = 0;
		while (from > 0 && before < SNIPPET_CONTEXT) {
			from -= Character.charCount(line.codePointBefore(from));
			before++;
		}
		int to = end;
		int after = 0;
		while (to < line.length() && after < SNIPPET_CONTEXT) {
			to += Character.charCount(line.codePointAt(to));
			after++;
		}
		String text = line.substring(from, to);
		if (from > 0) {
			text = "\u2026" + text;
		}
		if (to < line.length()) {
			text = text + "\u2026";
		}
		return " (\"" + text + "\")";
	}

	private static String character(int codePoint) {
		return new String(Character.toChars(codePoint));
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
