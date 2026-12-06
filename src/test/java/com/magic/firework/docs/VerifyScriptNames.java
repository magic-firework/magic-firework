package com.magic.firework.docs;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * G10: the command table and the build agree. {@code AGENTS.md} carries the {@code ## Commands}
 * section, every {@code ./gradlew <task>} any document names is a task this build has — declared in
 * {@code build.gradle} or provided by Gradle, a plugin, or Loom — and every task
 * {@code build.gradle} declares is named by some document. A flag such as {@code --stop} is not a
 * task and is left alone.
 */
public final class VerifyScriptNames {

	private static final Pattern DECLARED = Pattern.compile("tasks\\.(?:register|named)\\(\\s*['\"]([\\w.:-]+)['\"]");
	private static final Pattern COMMAND = Pattern.compile("\\./gradlew\\s+(?!-)([\\w:-]+)");
	private static final String COMMANDS = "Commands";

	private VerifyScriptNames() {
	}

	/** Checks every document and the build script under {@code root}. */
	public static GateReport check(Path root) {
		GateReport report = new GateReport();
		List<String> documents = DocSet.markdown(root);
		List<String> declared = declared(root);
		Set<String> known = new LinkedHashSet<>(declared);
		known.addAll(ScriptTasks.provided().keySet());
		Set<String> named = new LinkedHashSet<>();
		boolean commands = false;
		for (String document : documents) {
			Markdown markdown = Markdown.read(root, document);
			if (document.equals("AGENTS.md")) {
				commands = hasCommandsSection(markdown);
			}
			for (int index = 0; index < markdown.lines().size(); index++) {
				checkCommands(document, index + 1, markdown.lines().get(index), known, declared, report);
			}
			named.addAll(namedTasks(markdown, declared));
		}
		if (!commands) {
			report.add("AGENTS.md", 0, "the ## Commands section is missing; the command table is where every "
					+ "documented command lives");
		}
		for (String task : declared) {
			if (!named.contains(task)) {
				report.add("build.gradle", 0, "task \"" + task + "\" is declared but no document names it; "
						+ "document it, or delete the task");
			}
		}
		return report;
	}

	private static boolean hasCommandsSection(Markdown agents) {
		for (Markdown.Heading heading : agents.headings()) {
			if (heading.depth() == 2 && heading.text().equals(COMMANDS)) {
				return true;
			}
		}
		return false;
	}

	private static void checkCommands(String document, int line, String raw, Set<String> known,
			List<String> declared, GateReport report) {
		Matcher command = COMMAND.matcher(raw);
		while (command.find()) {
			String task = command.group(1);
			if (!known.contains(task)) {
				report.add(document, line, "./gradlew " + task + " names no task; build.gradle declares "
						+ declared + " and the build provides " + List.copyOf(ScriptTasks.provided().keySet()));
			}
		}
	}

	/** The declared tasks this document names anywhere, so a prose mention counts as documenting one. */
	private static Set<String> namedTasks(Markdown document, List<String> declared) {
		Set<String> named = new LinkedHashSet<>();
		for (String task : declared) {
			Pattern mention = Pattern.compile("(?<![\\w.:-])" + Pattern.quote(task) + "(?![\\w-])");
			for (String line : document.lines()) {
				if (mention.matcher(line).find()) {
					named.add(task);
					break;
				}
			}
		}
		return named;
	}

	/** The tasks {@code build.gradle} declares, in the order the file declares them. */
	private static List<String> declared(Path root) {
		Path build = root.resolve("build.gradle");
		try {
			String text = Files.readString(build, StandardCharsets.UTF_8);
			List<String> tasks = new ArrayList<>();
			Matcher declared = DECLARED.matcher(text);
			while (declared.find()) {
				if (!tasks.contains(declared.group(1))) {
					tasks.add(declared.group(1));
				}
			}
			return tasks;
		} catch (IOException exception) {
			throw new UncheckedIOException("cannot read " + build, exception);
		}
	}
}
