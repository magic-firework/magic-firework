package com.magic.firework.docs;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * GitHub's heading-anchor algorithm: lowercase, keep letters, digits, underscores and hyphens,
 * turn spaces into hyphens, drop everything else. Repeated anchors get {@code -1}, {@code -2}, …
 */
public final class GithubSlug {

	private GithubSlug() {
	}

	/**
	 * The anchor GitHub assigns the first occurrence of a heading.
	 *
	 * @param headingText the heading text with Markdown syntax already removed
	 * @return the anchor slug
	 */
	public static String of(String headingText) {
		StringBuilder builder = new StringBuilder();
		for (int index = 0; index < headingText.length(); ) {
			int codePoint = headingText.codePointAt(index);
			index += Character.charCount(codePoint);
			if (codePoint == ' ') {
				builder.append('-');
			} else if (Character.isLetterOrDigit(codePoint) || codePoint == '_' || codePoint == '-') {
				builder.appendCodePoint(Character.toLowerCase(codePoint));
			}
		}
		return builder.toString();
	}

	/**
	 * Every anchor one document exposes: heading slugs with GitHub's collision suffixes, then any
	 * explicit {@code <a id="…">} that is not already claimed.
	 *
	 * @param headings the document's headings in order
	 * @param explicitAnchors ids declared by real HTML in the document flow
	 * @return anchor to 1-based line, in document order
	 */
	public static Map<String, Integer> anchors(List<Markdown.Heading> headings, Map<String, Integer> explicitAnchors) {
		Map<String, Integer> anchors = new LinkedHashMap<>();
		Map<String, Integer> seen = new LinkedHashMap<>();
		for (Markdown.Heading heading : headings) {
			int occurrences = seen.merge(heading.slug(), 1, Integer::sum);
			String anchor = occurrences == 1 ? heading.slug() : heading.slug() + "-" + (occurrences - 1);
			anchors.putIfAbsent(anchor, heading.line());
		}
		explicitAnchors.forEach(anchors::putIfAbsent);
		return anchors;
	}
}
