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
		TERSE.put("com.magic.firework.client", "A package split across the two source sets: the main-side half is the "
				+ "playback cursor and the layout helpers, the client-side half the entrypoint and the particle it "
				+ "registers. Both are glue over decisions the README's Semantics section states and the server halves "
				+ "own, so neither directory has agent context of its own.");
		TERSE.put("com.magic.firework.client.screen", "A package split across the two source sets: the main-side "
				+ "halves are the layout, the step table and the text builder, the client-side halves draw what they "
				+ "describe. The contract an agent needs is the layout constants and the translation-key rule, both "
				+ "stated in each README's Semantics section.");
		TERSE.put("com.magic.firework.client.particle", "One particle class and its nested provider; the "
				+ "particle type is declared on the common side by registry.ModParticles, which the README points at instead of "
				+ "repeating it.");
		TERSE.put("com.magic.firework.client.render", "One renderer whose registration lives in the client "
				+ "entrypoint, so the README states where a renderer is added rather than what a renderer is.");
		TERSE.put("com.magic.firework.block", "Minecraft-facing glue: the block's behaviour is a few overrides "
				+ "and its contract is the registration rule in the root AGENTS.md, which the README links.");
		TERSE.put("com.magic.firework.blockentity", "One block entity whose rules are the editor menu's; the README "
				+ "sends an agent to the package that owns them instead of restating them.");
		TERSE.put("com.magic.firework.command", "Static handlers behind a Brigadier tree; every message is a "
				+ "translation key, so the README states the one rule that changes how a new subcommand is written.");
		TERSE.put("com.magic.firework.entity", "The Minecraft adapter plus the brain that holds the program; the "
				+ "README states which of the two an agent may write a test against, and that is all it needs.");
		TERSE.put("com.magic.firework.gametest",
				"One test class that runs inside check against a real server; the README "
						+ "states the command and the client blind spot, which is the whole context.");
		TERSE.put("com.magic.firework.item", "Two items over two tag helpers, and the tag layout is owned by "
				+ "rocket.RocketSpec; the README points there rather than repeating the format.");
		TERSE.put("com.magic.firework.recipe", "Three classes over craft.BlueprintData; the bill arithmetic belongs to "
				+ "craft.FormulaCost, which the README names, so there is no second description to add.");
		TERSE.put("com.magic.firework.registry", "Static registration fields plus a pure loader; the permanent part "
				+ "is the registry id, and the README points at the rule in AGENTS.md that governs it.");
		TERSE.put("com.magic.firework.screen", "One container that is the authority on an edit; the drawing half is "
				+ "a different source set, which the README states.");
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
