package com.magic.firework.docs;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * G3: every in-scope document either forms a complete pair — {@code foo.md}, {@code foo.zh.md},
 * and {@code foo.i18n.yaml} — or is exempt in {@link PairManifest}. A pair must carry the language
 * switcher, mirror its structure, and hold a consistency record that matches both sides. Each side
 * is also judged on its own: a link into the corpus uses its own locale and resolves, and a
 * generated region says the same thing on both sides.
 */
public final class VerifyTranslationPairing {

	private static final Pattern SCHEME = Pattern.compile("^[a-zA-Z][a-zA-Z0-9+.-]*:");
	private static final Pattern BEGIN_REGION = Pattern.compile("^<!-- BEGIN GENERATED ([A-Za-z0-9._-]+) -->$");
	private static final Pattern END_REGION = Pattern.compile("^<!-- END GENERATED ([A-Za-z0-9._-]+) -->$");
	private static final Pattern REGION_LOOKALIKE = Pattern.compile("^<!--\\s*(?:begin|end)\\s+generated\\b",
			Pattern.CASE_INSENSITIVE);

	/** One generated region: its slug, the line of its BEGIN marker, and the lines between the markers. */
	private record Region(String slug, int beginLine, List<String> body) {
	}

	private VerifyTranslationPairing() {
	}

	/** Checks the whole pairing corpus under {@code root}. */
	public static GateReport check(Path root) {
		GateReport report = new GateReport();
		checkManifest(root, report);
		for (String source : PairScope.documents(root)) {
			checkDocument(root, source, report);
		}
		return report;
	}

	/** Checks one English source and its counterpart; fixture tests call this directly. */
	public static void checkDocument(Path root, String source, GateReport report) {
		String chinesePath = source.replaceAll("\\.md$", ".zh.md");
		String recordPath = source.replaceAll("\\.md$", ".i18n.yaml");
		if (PairManifest.isExcluded(source)) {
			if (Files.exists(DocSet.resolve(root, chinesePath)) || Files.exists(DocSet.resolve(root, recordPath))) {
				report.add(source, 0, "exempt from pairing, so it must carry no .zh.md and no .i18n.yaml");
			}
			return;
		}
		Markdown english = Markdown.read(root, source);
		if (!Files.isRegularFile(DocSet.resolve(root, chinesePath))) {
			report.add(chinesePath, 0, "missing Chinese counterpart of " + source
					+ "; every in-scope document pairs, unless docs/i18n/README.md exempts it");
			return;
		}
		Markdown chinese = Markdown.read(root, chinesePath);
		checkSwitcher(english, chinese, report);
		PairSignature.compare(english, chinese, report);
		checkRecord(root, source, recordPath, english, chinese, report);
		checkLinks(root, english, report);
		checkLinks(root, chinese, report);
		checkRegions(english, chinese, report);
	}

	private static void checkManifest(Path root, GateReport report) {
		for (Map.Entry<String, String> entry : PairManifest.excluded().entrySet()) {
			Path target = DocSet.resolve(root, entry.getKey());
			boolean exists = entry.getKey().endsWith("/") ? Files.isDirectory(target) : Files.isRegularFile(target);
			if (!exists) {
				report.add(entry.getKey(), 0, "the pairing exemption names nothing — renamed or removed? "
						+ "Update PairManifest in the same change");
			}
			if (entry.getKey().endsWith(".md") && entry.getValue().isBlank()) {
				report.add(entry.getKey(), 0, "the pairing exemption has no reason");
			}
		}
	}

	private static void checkSwitcher(Markdown english, Markdown chinese, GateReport report) {
		String englishName = fileName(english.path());
		String chineseName = fileName(chinese.path());
		checkSwitcherLine(chinese, "[English](" + englishName + ") | \u4e2d\u6587", report);
		checkSwitcherLine(english, "English | [\u4e2d\u6587](" + chineseName + ")", report);
	}

	private static void checkSwitcherLine(Markdown document, String expected, GateReport report) {
		int title = titleLine(document);
		if (title == 0) {
			report.add(document.path(), 1,
					"no level-one title; add \"# <title>\" and put the switcher on the next line");
			return;
		}
		int number = firstLineAfter(document, title);
		String actual = number == 0 ? "" : document.lines().get(number - 1).strip();
		if (!expected.equals(actual)) {
			report.add(document.path(), number == 0 ? title : number, "the switcher must be exactly: " + expected);
		}
	}

	private static void checkRecord(Path root, String source, String recordPath, Markdown english,
			Markdown chinese, GateReport report) {
		Map<String, PairRecord.Entry> expected = PairRecord.compute(english, chinese, report);
		Path file = DocSet.resolve(root, recordPath);
		if (!Files.isRegularFile(file)) {
			report.add(recordPath, 0, "missing consistency record; create it with exactly:\n"
					+ PairRecord.render(source, expected));
			return;
		}
		PairRecord.Parsed parsed = PairRecord.parse(read(file));
		for (PairRecord.Problem problem : parsed.problems()) {
			report.add(recordPath, problem.line(), problem.message());
		}
		if (!parsed.problems().isEmpty()) {
			return;
		}
		String canonical = PairRecord.render(source, expected);
		Map<String, Integer> sectionLines = new HashMap<>();
		for (Markdown.Section section : chinese.sections()) {
			sectionLines.put(section.key(), section.line());
		}
		boolean printed = false;
		for (Map.Entry<String, PairRecord.Entry> entry : expected.entrySet()) {
			PairRecord.Entry recorded = parsed.entries().get(entry.getKey());
			if (recorded == null) {
				report.add(chinese.path(), sectionLines.getOrDefault(entry.getKey(), 0), "section "
						+ PairRecord.quote(entry.getKey()) + " is in the pair but missing from " + recordPath
						+ repair(printed, canonical));
				printed = true;
				continue;
			}
			if (!recorded.equals(entry.getValue())) {
				report.add(recordPath, parsed.lines().get(entry.getKey()), "section "
						+ PairRecord.quote(entry.getKey()) + " no longer matches the pair ("
						+ changedSide(recorded, entry.getValue()) + ")" + repair(printed, canonical));
				printed = true;
			}
		}
		for (String key : parsed.entries().keySet()) {
			if (!expected.containsKey(key)) {
				report.add(recordPath, parsed.lines().get(key), "section " + PairRecord.quote(key)
						+ " is in the record but the pair no longer has it" + repair(printed, canonical));
				printed = true;
			}
		}
	}

	/** The canonical record is printed once per pair; every later violation names only its section. */
	private static String repair(boolean printed, String canonical) {
		return printed ? "; the canonical record is printed above" : "; replace the file with exactly:\n" + canonical;
	}

	private static String changedSide(PairRecord.Entry recorded, PairRecord.Entry expected) {
		boolean englishChanged = !recorded.english().equals(expected.english());
		boolean chineseChanged = !recorded.chinese().equals(expected.chinese());
		return englishChanged && chineseChanged
				? "both sides changed"
				: englishChanged ? "the English side changed" : "the Chinese side changed";
	}

	/**
	 * Judges one side's own links: a relative link into the pairing corpus names the file of this
	 * side, and it resolves on disk. The language switcher is the one legal cross-locale link, so it
	 * is skipped.
	 */
	private static void checkLinks(Path root, Markdown document, GateReport report) {
		boolean chinese = document.path().endsWith(".zh.md");
		int switcher = switcherLine(document);
		for (Markdown.Link link : document.links()) {
			String target = link.target();
			if (link.line() == switcher || !isRelativeDocument(target)) {
				continue;
			}
			int cut = Math.min(indexOrEnd(target, '#'), indexOrEnd(target, '?'));
			String path = target.substring(0, cut);
			String suffix = target.substring(cut);
			String resolved = resolve(document.path(), path);
			if (resolved == null || !inCorpus(root, resolved)) {
				continue;
			}
			String expected = localized(path, chinese);
			if (!expected.equals(path)) {
				report.add(document.path(), link.line(), "link target \"" + target
						+ "\" uses the wrong locale; expected \"" + expected + suffix + "\"");
			}
			if (!Files.isRegularFile(DocSet.resolve(root, resolved))) {
				report.add(document.path(), link.line(), "link target \"" + target
						+ "\" does not exist; point it at a file on disk or delete the link");
			}
		}
	}

	/** Whether a target is a relative document link, the only kind that carries a locale. */
	private static boolean isRelativeDocument(String target) {
		if (target.isEmpty() || target.startsWith("#") || target.startsWith("/") || SCHEME.matcher(target).find()) {
			return false;
		}
		return target.substring(0, Math.min(indexOrEnd(target, '#'), indexOrEnd(target, '?'))).endsWith(".md");
	}

	private static int indexOrEnd(String value, char character) {
		int index = value.indexOf(character);
		return index < 0 ? value.length() : index;
	}

	/** The repo-relative path a target names, or {@code null} when it leaves the repository. */
	private static String resolve(String document, String path) {
		int slash = document.lastIndexOf('/');
		String directory = slash < 0 ? "" : document.substring(0, slash);
		String joined = Path.of(directory, path).normalize().toString().replace(File.separatorChar, '/');
		return joined.startsWith("..") ? null : joined;
	}

	/** Whether a resolved path is a pairing-scope document that exists and owes a counterpart. */
	private static boolean inCorpus(Path root, String resolved) {
		String source = resolved.endsWith(".zh.md")
				? resolved.substring(0, resolved.length() - ".zh.md".length()) + ".md"
				: resolved;
		return PairScope.includes(source) && !PairManifest.isExcluded(source)
				&& Files.isRegularFile(DocSet.resolve(root, source));
	}

	/** The authored path this side's link must use: the English file on one side, the Chinese on the other. */
	private static String localized(String path, boolean chinese) {
		String source = path.endsWith(".zh.md")
				? path.substring(0, path.length() - ".zh.md".length()) + ".md"
				: path;
		return chinese ? source.replaceAll("\\.md$", ".zh.md") : source;
	}

	/** Judges every generated region: balanced, slug-matched, and identical on both sides. */
	private static void checkRegions(Markdown english, Markdown chinese, GateReport report) {
		Map<String, Region> left = bySlug(regions(english, report));
		Map<String, Region> right = bySlug(regions(chinese, report));
		for (Region region : left.values()) {
			Region counterpart = right.get(region.slug());
			if (counterpart == null) {
				report.add(chinese.path(), 0, "generated region \"" + region.slug() + "\" from " + english.path()
						+ " is missing; write the same region on both sides");
				continue;
			}
			if (!counterpart.body().equals(region.body())) {
				report.add(english.path(), region.beginLine(), "generated region \"" + region.slug()
						+ "\" differs from " + chinese.path() + ":" + counterpart.beginLine()
						+ "; regenerate it on both sides");
			}
		}
		for (Region region : right.values()) {
			if (!left.containsKey(region.slug())) {
				report.add(chinese.path(), region.beginLine(), "generated region \"" + region.slug()
						+ "\" has no counterpart in " + english.path());
			}
		}
	}

	private static Map<String, Region> bySlug(List<Region> regions) {
		Map<String, Region> bySlug = new LinkedHashMap<>();
		for (Region region : regions) {
			bySlug.putIfAbsent(region.slug(), region);
		}
		return bySlug;
	}

	/**
	 * The regions one document declares. A marker that is not exactly the canonical form, and a
	 * region that never closes or closes against another slug, are reported at the line that carries
	 * the break — never repaired, because a generator owns the region.
	 */
	private static List<Region> regions(Markdown document, GateReport report) {
		List<Region> regions = new ArrayList<>();
		String open = null;
		int openLine = 0;
		List<String> body = new ArrayList<>();
		for (int index = 0; index < document.lines().size(); index++) {
			String line = document.lines().get(index).strip();
			int number = index + 1;
			Matcher begin = BEGIN_REGION.matcher(line);
			Matcher end = END_REGION.matcher(line);
			if (begin.matches()) {
				if (open != null) {
					report.add(document.path(), number, "generated region \"" + begin.group(1) + "\" opens inside \""
							+ open + "\", opened at line " + openLine + "; close it first");
					continue;
				}
				open = begin.group(1);
				openLine = number;
				body = new ArrayList<>();
				continue;
			}
			if (end.matches()) {
				if (open == null) {
					report.add(document.path(), number, "generated region \"" + end.group(1)
							+ "\" ends without a BEGIN marker; add it or delete this line");
				} else if (!end.group(1).equals(open)) {
					report.add(document.path(), number, "generated region ends as \"" + end.group(1)
							+ "\" but began as \"" + open + "\"; make the slugs match");
					open = null;
				} else {
					regions.add(new Region(open, openLine, List.copyOf(body)));
					open = null;
				}
				continue;
			}
			if (REGION_LOOKALIKE.matcher(line).find()) {
				report.add(document.path(), number, "malformed generated-region marker; expected "
						+ "\"<!-- BEGIN GENERATED <slug> -->\" or \"<!-- END GENERATED <slug> -->\"");
				continue;
			}
			if (open != null) {
				body.add(document.lines().get(index));
			}
		}
		if (open != null) {
			report.add(document.path(), openLine, "generated region \"" + open
					+ "\" has no END marker; close it or delete the BEGIN marker");
		}
		return regions;
	}

	/** The line of the level-one title, or 0 when the document has none. */
	private static int titleLine(Markdown document) {
		for (Markdown.Heading heading : document.headings()) {
			if (heading.depth() == 1) {
				return heading.line();
			}
		}
		return 0;
	}

	/** The line of the first non-blank line after {@code title}, or 0 when nothing follows it. */
	private static int firstLineAfter(Markdown document, int title) {
		for (int index = title; index < document.lines().size(); index++) {
			if (!document.lines().get(index).strip().isEmpty()) {
				return index + 1;
			}
		}
		return 0;
	}

	/** The line holding the language switcher, or 0 when the document has no line to skip. */
	private static int switcherLine(Markdown document) {
		int title = titleLine(document);
		return title == 0 ? 0 : firstLineAfter(document, title);
	}

	private static String fileName(String path) {
		int slash = path.lastIndexOf('/');
		return slash < 0 ? path : path.substring(slash + 1);
	}

	private static String read(Path file) {
		try {
			return Files.readString(file, StandardCharsets.UTF_8);
		} catch (IOException exception) {
			throw new UncheckedIOException("cannot read " + file, exception);
		}
	}
}
