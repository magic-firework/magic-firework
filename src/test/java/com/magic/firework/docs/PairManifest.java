package com.magic.firework.docs;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Documents that never get a translated counterpart, each with the reason it is exempt. An entry
 * ending in {@code /} excludes every document under that directory.
 */
public final class PairManifest {

	private static final Map<String, String> EXCLUDED = new LinkedHashMap<>();

	static {
		EXCLUDED.put("AGENTS.md", "Agent instructions are authoritative in English; a translation would "
				+ "create a second rulebook that rots against this one.");
		EXCLUDED.put("docs/AGENTS.md", "Agent instructions are authoritative in English, like the root AGENTS.md.");
		EXCLUDED.put(".agents/notes/AGENTS.md",
				"Agent instructions are authoritative in English, like the root AGENTS.md.");
		EXCLUDED.put(".agents/skills/", "Skills are loaded by the agent, not read by a person, so an English-only "
				+ "copy is the same decision as AGENTS.md.");
		EXCLUDED.put("docs/i18n/terminology.md", "Bilingual by construction: the table carries every term in both "
				+ "languages, so a translated counterpart cannot exist.");
		EXCLUDED.put("docs/i18n/style-samples.md", "Bilingual by construction: each sample is the English and the "
				+ "Chinese text side by side, so a translated counterpart cannot exist.");
	}

	private PairManifest() {
	}

	/** The exempt documents, path to reason. */
	public static Map<String, String> excluded() {
		return Map.copyOf(EXCLUDED);
	}

	/**
	 * Whether a document is exempt from pairing.
	 *
	 * @param repoPath repo-relative path joined with {@code /}
	 * @return true when the document has an exact or directory-prefix exemption
	 */
	public static boolean isExcluded(String repoPath) {
		return reasonFor(repoPath) != null;
	}

	/** The recorded reason, or {@code null} when the document is not exempt. */
	public static String reasonFor(String repoPath) {
		String exact = EXCLUDED.get(repoPath);
		if (exact != null) {
			return exact;
		}
		for (Map.Entry<String, String> entry : EXCLUDED.entrySet()) {
			if (entry.getKey().endsWith("/") && repoPath.startsWith(entry.getKey())) {
				return entry.getValue();
			}
		}
		return null;
	}
}
