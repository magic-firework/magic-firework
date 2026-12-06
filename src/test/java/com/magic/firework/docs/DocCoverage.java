package com.magic.firework.docs;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The pages a documentation gate reads, and the pages that stay unjudged on purpose. A page is
 * judged when it sits under a gate root; a page outside every root fails {@link VerifyDocCoverage}
 * until it is recorded here with the reason it carries no gate. An entry ending in {@code /}
 * excludes every page under that directory.
 */
public final class DocCoverage {

	/** One page or directory that stays unjudged, with the reason it carries no gate. */
	public record Exclusion(String path, String reason) {
	}

	/**
	 * The gate roots: a root is a page, or a directory whose pages some gate reads. {@code .agents/}
	 * is judged because the budget, link, wrap, and pairing gates read decision records and skills.
	 */
	private static final List<String> ROOTS = List.of(
			"AGENTS.md",
			".agents/",
			"docs/",
			"src/main/java/",
			"src/client/java/");

	private static final Map<String, String> EXCLUSIONS = new LinkedHashMap<>();

	private DocCoverage() {
	}

	/** The gate roots, each a page path or a directory ending in {@code /}. */
	public static List<String> roots() {
		return ROOTS;
	}

	/**
	 * The unjudged pages and directories, path to the reason the page carries no gate. An entry
	 * naming a directory covers every page under it, which is why the table is empty today: no page
	 * needs the exemption.
	 */
	public static Map<String, String> exclusions() {
		return Map.copyOf(EXCLUSIONS);
	}
}
