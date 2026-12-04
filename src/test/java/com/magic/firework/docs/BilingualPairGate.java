package com.magic.firework.docs;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * G3: every in-scope document either forms a complete pair — {@code foo.md}, {@code foo.zh.md},
 * and {@code foo.i18n.yaml} — or is exempt in {@link PairManifest}. A pair must carry the language
 * switcher, mirror its structure, and hold a consistency record that matches both sides.
 */
public final class BilingualPairGate {

	private BilingualPairGate() {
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
		String chineseSwitcher = "[English](" + englishName + ") | \u4e2d\u6587";
		String englishSwitcher = "English | [\u4e2d\u6587](" + chineseName + ")";
		if (!chineseSwitcher.equals(firstLineAfterTitle(chinese))) {
			report.add(chinese.path(), 0, "the Chinese file links back with exactly: " + chineseSwitcher);
		}
		if (!englishSwitcher.equals(firstLineAfterTitle(english))) {
			report.add(english.path(), 0, "the English file links to its counterpart with exactly: " + englishSwitcher);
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
		for (String problem : parsed.problems()) {
			report.add(recordPath, 0, problem);
		}
		if (parsed.problems().isEmpty() && !parsed.entries().equals(expected)) {
			report.add(recordPath, 0, "the record no longer matches the pair; replace the file with exactly:\n"
					+ PairRecord.render(source, expected));
		}
	}

	private static String firstLineAfterTitle(Markdown document) {
		boolean afterTitle = false;
		for (String line : document.lines()) {
			String stripped = line.strip();
			if (!afterTitle) {
				afterTitle = stripped.startsWith("# ");
				continue;
			}
			if (!stripped.isEmpty()) {
				return stripped;
			}
		}
		return "";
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
