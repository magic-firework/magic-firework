package com.magic.firework.docs;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** G6: the mechanically checkable Chinese typography rules, applied to every {@code .zh.md}. */
public final class VerifyCjkTypography {

	private VerifyCjkTypography() {
	}

	/** Checks every Chinese document under {@code root}. */
	public static GateReport check(Path root) {
		GateReport report = new GateReport();
		for (String document : DocSet.markdown(root)) {
			if (!document.endsWith(".zh.md")) {
				continue;
			}
			Path file = DocSet.resolve(root, document);
			String text = read(file);
			Markdown markdown = Markdown.read(root, document);
			if (!text.endsWith("\n") || text.endsWith("\n\n")) {
				report.add(document, Math.max(1, markdown.lines().size()),
						"the file must end with exactly one newline");
			}
			CjkTypography.check(markdown, report);
		}
		return report;
	}

	private static String read(Path file) {
		try {
			return Files.readString(file, StandardCharsets.UTF_8);
		} catch (IOException exception) {
			throw new UncheckedIOException("cannot read " + file, exception);
		}
	}
}
