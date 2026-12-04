package com.magic.firework.docs;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The section contract every Java package README carries, plus the audited exemptions. */
public final class PackageContracts {

	/** The six level-two sections, in this order, with these exact names. */
	public static final List<String> SECTIONS = List.of(
			"Summary", "Configuration", "Semantics", "Extension Points", "Limitations", "Model Experience");

	/** The three level-four blocks of a full Model Experience section. */
	public static final List<String> AGENT_BLOCKS = List.of(
			"What an agent reads", "What an agent must be told", "What the code already states");

	/** Upper bound on the Summary, which is the only part of a README most readers open. */
	public static final int SUMMARY_WORDS = 100;

	/**
	 * Packages whose Model Experience is one audited sentence instead of the three blocks, each with
	 * the reason. A README may not choose the terse form for itself: the entry here is the evidence.
	 */
	private static final Map<String, String> TERSE = new LinkedHashMap<>();

	static {
		TERSE.put("com.magic.firework.client", "The client entrypoint only forwards to registration points; "
				+ "the constraints an agent needs are stated by the renderer and key code it registers.");
		TERSE.put("com.magic.firework.mixin", "The mixin contract is already stated in this README's Semantics "
				+ "section and in the root AGENTS.md Mixins section, so there is no extra agent context to add.");
		TERSE.put("com.magic.firework.client.mixin", "Same as the common mixin package: the contract is in Semantics "
				+ "and the root AGENTS.md, and the injection is only proven under runClient.");
	}

	private PackageContracts() {
	}

	/** The recorded reason a package uses the terse form, or {@code null} when it does not. */
	public static String terseReason(String packageName) {
		return TERSE.get(packageName);
	}

	/** Every terse registration, for the hygiene check that no entry outlives its package. */
	public static Map<String, String> terse() {
		return Map.copyOf(TERSE);
	}
}
