package com.magic.firework.docs;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * G11: an empty {@code catch} explains itself. A clause with no statement must name the discarded
 * error {@code ignored} and carry a comment saying why nothing is required; a clause holding any
 * statement is out of scope, even when it only logs, because logging is the failure-handling rule's
 * business. {@code docs/linting.md} states the rule and the shape that satisfies it.
 */
public final class VerifyEmptyCatch {

	private static final Pattern CATCH = Pattern.compile("\\bcatch\\s*\\(([^)]*)\\)\\s*\\{");
	private static final Pattern PARAMETER = Pattern.compile("([A-Za-z_$][\\w$]*)\\s*$");
	private static final Pattern STATEMENT = Pattern.compile("[^\\s;]");
	private static final Pattern COMMENT = Pattern.compile("//|/\\*");

	private VerifyEmptyCatch() {
	}

	/** Checks every Java source under {@code src} in the repository at {@code root}. */
	public static GateReport check(Path root) {
		GateReport report = new GateReport();
		Path sources = root.resolve("src");
		if (!Files.isDirectory(sources)) {
			return report;
		}
		try (Stream<Path> files = Files.walk(sources)) {
			for (Path file : files.filter(Files::isRegularFile).toList()) {
				if (file.getFileName().toString().endsWith(".java")) {
					checkSource(DocSet.toRepoPath(root.relativize(file)), read(file), report);
				}
			}
		} catch (IOException exception) {
			throw new UncheckedIOException("cannot list Java sources under " + sources, exception);
		}
		return report;
	}

	/** Checks one source text, reporting each empty clause that does not explain itself. */
	private static void checkSource(String path, String text, GateReport report) {
		String code = mask(text, false);
		String withComments = mask(text, true);
		Matcher clause = CATCH.matcher(code);
		while (clause.find()) {
			int open = clause.end() - 1;
			int close = closing(code, open);
			if (close < 0 || STATEMENT.matcher(code.substring(open + 1, close)).find()) {
				continue;
			}
			Matcher parameter = PARAMETER.matcher(clause.group(1));
			String name = parameter.find() ? parameter.group(1) : "";
			boolean explained = COMMENT.matcher(withComments.substring(open + 1, close)).find();
			if (!name.equals("ignored") || !explained) {
				report.add(path, line(text, clause.start()),
						"empty catch must name the error `ignored` and say why nothing is required");
			}
		}
	}

	/** The offset of the brace closing the one at {@code open}, or {@code -1} when the body never closes. */
	private static int closing(String code, int open) {
		int depth = 0;
		for (int index = open; index < code.length(); index++) {
			char character = code.charAt(index);
			if (character == '{') {
				depth++;
			} else if (character == '}') {
				depth--;
				if (depth == 0) {
					return index;
				}
			}
		}
		return -1;
	}

	private static int line(String text, int offset) {
		int line = 1;
		for (int index = 0; index < offset; index++) {
			if (text.charAt(index) == '\n') {
				line++;
			}
		}
		return line;
	}

	/**
	 * Blanks comments and string, char, and text-block literals, keeping every offset so a match still
	 * maps to its line. Comments survive when {@code comments} is true, which is how a body is judged
	 * for the comment that explains it; a literal is blanked either way, so a {@code //} inside a
	 * string is never mistaken for one and a fixture that quotes a catch is not a catch.
	 */
	private static String mask(String text, boolean comments) {
		char[] masked = text.toCharArray();
		int index = 0;
		while (index < masked.length) {
			char here = masked[index];
			char next = index + 1 < masked.length ? masked[index + 1] : '\0';
			if (here == '"' && next == '"' && index + 2 < masked.length && masked[index + 2] == '"') {
				index = blankTextBlock(masked, index);
			} else if (here == '"' || here == '\'') {
				index = blankLiteral(masked, index);
			} else if (comments) {
				index++;
			} else if (here == '/' && next == '/') {
				index = blankLineComment(masked, index);
			} else if (here == '/' && next == '*') {
				index = blankBlockComment(masked, index);
			} else {
				index++;
			}
		}
		return new String(masked);
	}

	/** Blanks a text block, which ends at the next {@code """} that no backslash escapes. */
	private static int blankTextBlock(char[] masked, int start) {
		int index = start;
		for (int quotes = 0; quotes < 3; quotes++) {
			masked[index++] = ' ';
		}
		while (index < masked.length) {
			if (masked[index] == '\\' && index + 1 < masked.length) {
				masked[index++] = ' ';
				masked[index++] = ' ';
				continue;
			}
			if (masked[index] == '"' && index + 2 < masked.length && masked[index + 1] == '"'
					&& masked[index + 2] == '"') {
				masked[index] = ' ';
				masked[index + 1] = ' ';
				masked[index + 2] = ' ';
				return index + 3;
			}
			if (masked[index] != '\n') {
				masked[index] = ' ';
			}
			index++;
		}
		return index;
	}

	private static int blankLiteral(char[] masked, int start) {
		char quote = masked[start];
		masked[start] = ' ';
		int index = start + 1;
		while (index < masked.length && masked[index] != quote && masked[index] != '\n') {
			if (masked[index] == '\\' && index + 1 < masked.length) {
				masked[index++] = ' ';
				masked[index++] = ' ';
				continue;
			}
			masked[index++] = ' ';
		}
		if (index < masked.length && masked[index] == quote) {
			masked[index++] = ' ';
		}
		return index;
	}

	private static int blankLineComment(char[] masked, int start) {
		int index = start;
		while (index < masked.length && masked[index] != '\n') {
			masked[index++] = ' ';
		}
		return index;
	}

	private static int blankBlockComment(char[] masked, int start) {
		int index = start;
		masked[index++] = ' ';
		masked[index++] = ' ';
		while (index + 1 < masked.length && !(masked[index] == '*' && masked[index + 1] == '/')) {
			if (masked[index] != '\n') {
				masked[index] = ' ';
			}
			index++;
		}
		if (index + 1 < masked.length) {
			masked[index++] = ' ';
			masked[index++] = ' ';
		}
		return index;
	}

	private static String read(Path file) {
		try {
			return Files.readString(file, StandardCharsets.UTF_8);
		} catch (IOException exception) {
			throw new UncheckedIOException("cannot read " + file, exception);
		}
	}
}
