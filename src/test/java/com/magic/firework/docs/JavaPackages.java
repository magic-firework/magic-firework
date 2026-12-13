package com.magic.firework.docs;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/** Discovers the Java packages that owe a contract README. */
public final class JavaPackages {

	/** One package directory that contains at least one {@code .java} file. */
	public record JavaPackage(String name, String directory) {
	}

	private static final List<String> SOURCE_ROOTS = List.of("src/main/java", "src/client/java");

	private JavaPackages() {
	}

	/**
	 * Every package under the two production source sets. Test packages are not contracts and are
	 * deliberately absent.
	 *
	 * @param root repository root or fixture directory
	 * @return packages sorted by directory
	 */
	public static List<JavaPackage> discover(Path root) {
		List<JavaPackage> packages = new ArrayList<>();
		for (String sourceRoot : SOURCE_ROOTS) {
			Path sourceDirectory = DocSet.resolve(root, sourceRoot);
			if (!Files.isDirectory(sourceDirectory)) {
				continue;
			}
			try (Stream<Path> files = Files.walk(sourceDirectory)) {
				for (Path file : files.filter(Files::isRegularFile).toList()) {
					if (!file.getFileName().toString().endsWith(".java")) {
						continue;
					}
					Path parent = file.getParent();
					if (parent == null) {
						continue;
					}
					String directory = DocSet.toRepoPath(root.relativize(parent));
					if (packages.stream().noneMatch(entry -> entry.directory().equals(directory))) {
						packages.add(new JavaPackage(packageName(directory, sourceRoot), directory));
					}
				}
			} catch (IOException exception) {
				throw new UncheckedIOException("cannot list Java sources under " + sourceDirectory, exception);
			}
		}
		packages.sort((left, right) -> left.directory().compareTo(right.directory()));
		return packages;
	}

	private static String packageName(String directory, String sourceRoot) {
		String relative = directory.substring(sourceRoot.length());
		if (relative.startsWith("/")) {
			relative = relative.substring(1);
		}
		return relative.replace('/', '.');
	}
}
