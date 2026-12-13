package com.magic.firework.docs;

import java.nio.file.Path;
import java.util.List;

/**
 * G7: every page the one walk finds is either read by a documentation gate or recorded in
 * {@link DocCoverage} with the reason it stays unjudged, and the registries that decide what a gate
 * reads — a word ceiling, a pairing exemption — may only name a page a gate reads. The gate decides
 * membership only; whether a recorded reason is honest is review's half.
 */
public final class VerifyDocCoverage {

	/**
	 * The repository as this gate sees it: the pages one walk finds, the gate roots, the recorded
	 * exclusions, the pages carrying a word ceiling, and the pages exempt from pairing.
	 */
	public record World(List<String> pages, List<String> roots, List<DocCoverage.Exclusion> exclusions,
			List<String> budgets, List<String> pairingExcluded) {

		/** The real corpus: the one walk against the registries this build carries. */
		public static World of(Path root) {
			return new World(
					DocSet.markdown(root),
					DocCoverage.roots(),
					DocCoverage.exclusions().entrySet().stream()
							.map(entry -> new DocCoverage.Exclusion(entry.getKey(), entry.getValue()))
							.toList(),
					List.copyOf(DocBudgets.registrations().keySet()),
					List.copyOf(PairManifest.excluded().keySet()));
		}
	}

	private VerifyDocCoverage() {
	}

	/** Checks the whole corpus under {@code root}. */
	public static GateReport check(Path root) {
		return check(World.of(root));
	}

	/** Checks one world; fixture tests call this directly. */
	public static GateReport check(World world) {
		GateReport report = new GateReport();
		for (String page : world.pages()) {
			if (!covered(page, world)) {
				report.add(page, 0, "no documentation gate reads this page; move it under a gate root, "
						+ "or record it in DocCoverage with the reason it stays unjudged");
			}
		}
		for (DocCoverage.Exclusion exclusion : world.exclusions()) {
			if (exclusion.reason().isBlank()) {
				report.add(exclusion.path(), 0, "the DocCoverage entry has no reason; a page stays unjudged "
						+ "only with the reason it does");
				continue;
			}
			if (world.pages().stream().noneMatch(page -> matches(page, exclusion.path()))) {
				report.add(exclusion.path(), 0, "DocCoverage records a page no walk finds; delete the entry, "
						+ "or restore the page it describes");
			}
		}
		for (String page : world.budgets()) {
			if (!underRoot(page, world.roots())) {
				report.add(page, 0, "DocBudgets records a ceiling for a page no gate reads; judge the page, "
						+ "or record the exclusion");
			}
		}
		for (String page : world.pairingExcluded()) {
			if (!covered(page, world)) {
				report.add(page, 0, "excluded from pairing and read by no other gate; judge it, or record the "
						+ "reason in DocCoverage");
			}
		}
		return report;
	}

	private static boolean covered(String page, World world) {
		return underRoot(page, world.roots()) || world.exclusions().stream()
				.anyMatch(exclusion -> matches(page, exclusion.path()));
	}

	private static boolean underRoot(String page, List<String> roots) {
		for (String root : roots) {
			if (matches(page, root)) {
				return true;
			}
		}
		return false;
	}

	/** A root ending in {@code /} covers the directory; anything else covers one page. */
	private static boolean matches(String page, String root) {
		return root.endsWith("/") ? page.startsWith(root) : page.equals(root);
	}
}
