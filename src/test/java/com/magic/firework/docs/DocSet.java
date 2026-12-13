package com.magic.firework.docs;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/** Discovers the Markdown documents a gate checks, as sorted repo-relative paths. */
public final class DocSet {

	/**
	 * Directories that never hold an authored document: build output, the dev world, logs, the
	 * ignored Pi installation, and IDE metadata.
	 */
	private static final Set<String> SKIPPED_DIRECTORIES = Set.of(
			".git", ".gradle", ".idea", ".pi", ".settings", ".vscode",
			"build", "classes", "logs", "mods", "out", "run");

	private DocSet() {
	}

	/**
	 * Every {@code .md} file under {@code root}, sorted, excluding {@link #SKIPPED_DIRECTORIES}.
	 *
	 * @param root the repository root or a fixture directory
	 * @return repo-relative paths joined with {@code /}
	 */
	public static List<String> markdown(Path root) {
		List<String> documents = new ArrayList<>();
		try (Stream<Path> files = Files.walk(root)) {
			files.filter(Files::isRegularFile)
					.filter(file -> file.getFileName().toString().endsWith(".md"))
					.filter(file -> !isSkipped(root.relativize(file)))
					.forEach(file -> documents.add(toRepoPath(root.relativize(file))));
		} catch (IOException exception) {
			throw new UncheckedIOException("cannot list Markdown under " + root, exception);
		}
		documents.sort(String::compareTo);
		return documents;
	}

	private static boolean isSkipped(Path relative) {
		for (Path segment : relative) {
			if (SKIPPED_DIRECTORIES.contains(segment.toString())) {
				return true;
			}
		}
		return false;
	}

	static String toRepoPath(Path relative) {
		StringBuilder builder = new StringBuilder();
		for (Path segment : relative) {
			if (builder.length() > 0) {
				builder.append('/');
			}
			builder.append(segment);
		}
		return builder.toString();
	}

	static Path resolve(Path root, String repoPath) {
		return root.resolve(repoPath.replace('/', File.separatorChar));
	}
}
