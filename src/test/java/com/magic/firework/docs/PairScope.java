package com.magic.firework.docs;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * The documents that owe a Chinese counterpart: everything under {@code docs/}, active decision
 * records, skill documents, and package READMEs. Agent instructions are listed in
 * {@link PairManifest} instead.
 */
public final class PairScope {

	private PairScope() {
	}

	/** Every English source in pairing scope, sorted. */
	public static List<String> documents(Path root) {
		List<String> documents = new ArrayList<>();
		for (String document : DocSet.markdown(root)) {
			if (document.endsWith(".zh.md")) {
				continue;
			}
			if (includes(document)) {
				documents.add(document);
			}
		}
		for (JavaPackages.JavaPackage javaPackage : JavaPackages.discover(root)) {
			String readme = javaPackage.directory() + "/README.md";
			if (!documents.contains(readme)) {
				documents.add(readme);
			}
		}
		documents.sort(String::compareTo);
		return documents;
	}

	/**
	 * Whether a path is in pairing scope, so a link into it owes its own locale on each side.
	 *
	 * @param repoPath repo-relative path joined with {@code /}, with any {@code .zh.md} end removed
	 * @return true when the document owes a Chinese counterpart
	 */
	public static boolean includes(String repoPath) {
		return repoPath.startsWith("docs/")
				|| repoPath.startsWith(".agents/skills/")
				|| (repoPath.startsWith(".agents/notes/") && !repoPath.endsWith("/AGENTS.md"))
				|| (repoPath.startsWith("src/") && repoPath.endsWith("/README.md"));
	}
}
