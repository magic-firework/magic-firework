package com.magic.firework.docs;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Builds throwaway repositories so a gate can be proved to pass on good input and fail on bad. */
public final class Fixtures {

	private Fixtures() {
	}

	/**
	 * Writes one file, terminated by exactly one newline.
	 *
	 * @param root fixture root
	 * @param relative repo-relative path joined with {@code /}
	 * @param lines the file's lines
	 * @return the file written
	 */
	public static Path write(Path root, String relative, String... lines) {
		return writeRaw(root, relative, String.join("\n", lines) + "\n");
	}

	/**
	 * Writes one file exactly as given.
	 *
	 * @param root fixture root
	 * @param relative repo-relative path joined with {@code /}
	 * @param text the exact contents
	 * @return the file written
	 */
	public static Path writeRaw(Path root, String relative, String text) {
		Path file = DocSet.resolve(root, relative);
		try {
			Files.createDirectories(file.getParent());
			Files.writeString(file, text, StandardCharsets.UTF_8);
		} catch (IOException exception) {
			throw new UncheckedIOException("cannot write " + relative, exception);
		}
		return file;
	}

	/**
	 * Creates every document {@link PairManifest} exempts, so a fixture exercises pairing rules
	 * without tripping the manifest hygiene check.
	 *
	 * @param root fixture root
	 */
	public static void exemptDocuments(Path root) {
		List<String> exempt = List.of(
				"AGENTS.md",
				"docs/AGENTS.md",
				".agents/notes/AGENTS.md",
				"docs/i18n/terminology.md",
				"docs/i18n/style-samples.md",
				".agents/skills/example/SKILL.md");
		for (String document : exempt) {
			write(root, document, "# Exempt", "", "English only.");
		}
	}

	/**
	 * Writes a structurally identical English/Chinese pair plus its consistency record.
	 *
	 * @param root fixture root
	 * @param source the English document's repo-relative path
	 * @param englishLines the English lines
	 * @param chineseLines the Chinese lines, already carrying its switcher
	 * @return the English path
	 */
	public static String writePair(Path root, String source, List<String> englishLines, List<String> chineseLines) {
		write(root, source, englishLines.toArray(String[]::new));
		String chinese = source.replaceAll("\\.md$", ".zh.md");
		write(root, chinese, chineseLines.toArray(String[]::new));
		GateReport ignored = new GateReport();
		var entries = PairRecord.compute(Markdown.read(root, source), Markdown.read(root, chinese), ignored);
		writeRaw(root, source.replaceAll("\\.md$", ".i18n.yaml"), PairRecord.render(source, entries));
		return source;
	}
}
