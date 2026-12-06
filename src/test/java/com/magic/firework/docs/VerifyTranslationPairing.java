package com.magic.firework.docs;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * G3: every in-scope document either forms a complete pair — {@code foo.md}, {@code foo.zh.md},
 * and {@code foo.i18n.yaml} — or is exempt in {@link PairManifest}. A pair must carry the language
 * switcher, mirror its structure, and hold a consistency record that matches both sides.
 */
public final class VerifyTranslationPairing {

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
		return englishChanged && chineseChanged ? "both sides changed"
				: englishChanged ? "the English side changed" : "the Chinese side changed";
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
