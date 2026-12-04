package com.magic.firework.docs;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * The documents that owe a Chinese counterpart: the project README, everything under {@code docs/},
 * active decision records, skill documents, and package READMEs. Agent instructions are listed in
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
			if (document.equals("README.md")
					|| document.startsWith("docs/")
					|| document.startsWith(".agents/skills/")
					|| (document.startsWith(".agents/notes/") && !document.endsWith("/AGENTS.md"))) {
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
}
