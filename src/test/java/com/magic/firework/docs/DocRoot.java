package com.magic.firework.docs;

import java.nio.file.Files;
import java.nio.file.Path;

/** Locates the repository root the documentation gates check. */
public final class DocRoot {

	private DocRoot() {
	}

	/**
	 * The repository root: the {@code magicfirework.projectDir} system property that
	 * {@code build.gradle} sets for the test task, otherwise the JVM working directory.
	 *
	 * @return an absolute, normalized path that contains {@code build.gradle}
	 */
	public static Path resolve() {
		String configured = System.getProperty("magicfirework.projectDir");
		Path root = configured == null || configured.isBlank()
				? Path.of(System.getProperty("user.dir"))
				: Path.of(configured);
		Path absolute = root.toAbsolutePath().normalize();
		if (!Files.isRegularFile(absolute.resolve("build.gradle"))) {
			throw new IllegalStateException("documentation gates: " + absolute
					+ " is not the project root (no build.gradle). Run the gates through ./gradlew test.");
		}
		return absolute;
	}
}
