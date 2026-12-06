package com.magic.firework.docs;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * G8: a folder is reachable through its map page. Every folder holding documents has one —
 * {@code docs/AGENTS.md} for {@code docs/} and a {@code README.md} below it — and that index names
 * every page the folder holds, each locale side in its own index. The Chinese index names the
 * Chinese page where one exists and the English page where it does not. {@code .agents/} is exempt:
 * a skill folder's entry point is its {@code SKILL.md}, not an index page.
 */
public final class VerifyDocHomes {

	/** Folders whose entry point is not an index page: a skill is entered through its SKILL.md. */
	private static final List<String> UNINDEXED = List.of(".agents/");

	private static final Pattern SCHEME = Pattern.compile("^[a-zA-Z][a-zA-Z0-9+.-]*:");

	private VerifyDocHomes() {
	}

	/** Checks every folder holding a document under {@code root}. */
	public static GateReport check(Path root) {
		GateReport report = new GateReport();
		List<String> documents = DocSet.markdown(root);
		Set<String> known = new LinkedHashSet<>(documents);
		for (String directory : directories(documents)) {
			String index = indexOf(directory);
			if (!known.contains(index)) {
				report.add(index, 0, "no map page: every folder holding documents has one, docs/AGENTS.md "
						+ "for docs/ and README.md below it");
				continue;
			}
			checkIndex(root, directory, index, known, report);
			String chinese = localized(index);
			if (known.contains(chinese)) {
				checkIndex(root, directory, chinese, known, report);
			}
		}
		return report;
	}

	/** The folders that hold at least one document, sorted, minus the repository root and the exempt ones. */
	private static List<String> directories(List<String> documents) {
		Set<String> directories = new LinkedHashSet<>();
		for (String document : documents) {
			int slash = document.lastIndexOf('/');
			if (slash < 0) {
				continue;
			}
			String directory = document.substring(0, slash);
			String prefix = directory + "/";
			if (UNINDEXED.stream().anyMatch(prefix::startsWith)) {
				continue;
			}
			directories.add(directory);
		}
		List<String> sorted = new ArrayList<>(directories);
		sorted.sort(String::compareTo);
		return sorted;
	}

	private static String indexOf(String directory) {
		return directory.equals("docs") ? "docs/AGENTS.md" : directory + "/README.md";
	}

	private static String localized(String path) {
		return path.replaceAll("\\.md$", ".zh.md");
	}

	private static void checkIndex(Path root, String directory, String index, Set<String> known, GateReport report) {
		Set<String> linked = linkedPages(Markdown.read(root, index), directory);
		String english = indexOf(directory);
		for (String document : known) {
			if (!inFolder(document, directory) || document.equals(index) || document.equals(english)
					|| document.endsWith(".zh.md")) {
				continue;
			}
			String expected = index.endsWith(".zh.md") && known.contains(localized(document))
					? localized(document)
					: document;
			if (!linked.contains(expected)) {
				report.add(index, 0, expected + " is not listed in this index; add a row, or move the page out "
						+ "of the folder");
			}
		}
	}

	private static boolean inFolder(String document, String directory) {
		int slash = document.lastIndexOf('/');
		return slash >= 0 && document.substring(0, slash).equals(directory);
	}

	/** Every page one index links, as a repo-relative path; external and in-page targets are dropped. */
	private static Set<String> linkedPages(Markdown index, String directory) {
		Set<String> pages = new LinkedHashSet<>();
		for (Markdown.Link link : index.links()) {
			String target = link.target();
			if (target.isEmpty() || target.startsWith("#") || target.startsWith("/")
					|| SCHEME.matcher(target).find()) {
				continue;
			}
			int cut = target.indexOf('#');
			String path = cut < 0 ? target : target.substring(0, cut);
			cut = path.indexOf('?');
			if (cut >= 0) {
				path = path.substring(0, cut);
			}
			if (!path.isEmpty()) {
				pages.add(Path.of(directory, path).normalize().toString().replace(File.separatorChar, '/'));
			}
		}
		return pages;
	}
}
