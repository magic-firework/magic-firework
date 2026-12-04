package com.magic.firework.docs;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * G1: every relative link, image, and reference definition resolves to a file, and a
 * {@code #fragment} names a real heading anchor or an explicit {@code <a id>} in that file.
 */
public final class MarkdownLinkGate {

	private static final Pattern SCHEME = Pattern.compile("^[a-zA-Z][a-zA-Z0-9+.-]*:");
	private static final Pattern QUERY = Pattern.compile("\\?.*$");

	private MarkdownLinkGate() {
	}

	/** Checks every Markdown document under {@code root}. */
	public static GateReport check(Path root) {
		GateReport report = new GateReport();
		Map<String, Markdown> cache = new HashMap<>();
		for (String document : DocSet.markdown(root)) {
			Markdown markdown = load(root, document, cache);
			for (Markdown.Link link : markdown.links()) {
				checkLink(root, document, link, cache, report);
			}
			for (Markdown.Link link : markdown.spacedLinks()) {
				report.add(document, link.line(), link.target()
						+ "  a link target may not contain a space; wrap it in <...> or write %20");
			}
		}
		return report;
	}

	private static void checkLink(Path root, String document, Markdown.Link link,
			Map<String, Markdown> cache, GateReport report) {
		String target = link.target();
		if (isExternal(target)) {
			return;
		}
		int hash = target.indexOf('#');
		String path = hash < 0 ? target : target.substring(0, hash);
		String fragment = hash < 0 ? null : QUERY.matcher(target.substring(hash + 1)).replaceAll("");
		path = decode(QUERY.matcher(path).replaceAll(""));
		if (path.isEmpty()) {
			checkAnchor(document, fragment, load(root, document, cache), link, report);
			return;
		}
		Path directory = DocSet.resolve(root, document).getParent();
		Path resolved = directory.resolve(path).normalize();
		if (!resolved.startsWith(root)) {
			report.add(document, link.line(), target + "  resolves outside the repository");
			return;
		}
		if (!Files.isRegularFile(resolved)) {
			report.add(document, link.line(), target + "  target file does not exist");
			return;
		}
		if (fragment == null || fragment.isEmpty() || !resolved.getFileName().toString().endsWith(".md")) {
			return;
		}
		checkAnchor(document, fragment, load(root, DocSet.toRepoPath(root.relativize(resolved)), cache), link, report);
	}

	private static void checkAnchor(String document, String fragment, Markdown target,
			Markdown.Link link, GateReport report) {
		if (fragment == null || fragment.isEmpty()) {
			return;
		}
		String anchor = decode(fragment);
		if (!target.anchors().containsKey(anchor)) {
			report.add(document, link.line(), "#" + anchor + "  no heading or <a id> in "
					+ target.path() + " declares that anchor");
		}
	}

	private static boolean isExternal(String target) {
		return target.startsWith("//") || target.startsWith("/") || SCHEME.matcher(target).find();
	}

	private static Markdown load(Path root, String repoPath, Map<String, Markdown> cache) {
		Markdown cached = cache.get(repoPath);
		if (cached == null) {
			cached = Markdown.read(root, repoPath);
			cache.put(repoPath, cached);
		}
		return cached;
	}

	/** Percent-decodes a target; a malformed escape stays raw so it fails as a missing file. */
	private static String decode(String value) {
		StringBuilder builder = new StringBuilder();
		for (int index = 0; index < value.length(); index++) {
			char character = value.charAt(index);
			if (character == '%' && index + 2 < value.length()) {
				int high = Character.digit(value.charAt(index + 1), 16);
				int low = Character.digit(value.charAt(index + 2), 16);
				if (high >= 0 && low >= 0) {
					builder.append((char) (high * 16 + low));
					index += 2;
					continue;
				}
			}
			builder.append(character);
		}
		return builder.toString();
	}
}
