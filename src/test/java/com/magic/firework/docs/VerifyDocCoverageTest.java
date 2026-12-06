package com.magic.firework.docs;

import static com.magic.firework.docs.GateAssertions.assertClean;
import static com.magic.firework.docs.GateAssertions.assertViolation;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class VerifyDocCoverageTest {

	@Test
	void repositoryJudgesEveryPage() {
		assertClean(VerifyDocCoverage.check(DocRoot.resolve()));
	}

	@Test
	void aPageUnderAGateRootPasses(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# A", "", "Body.");
		assertClean(VerifyDocCoverage.check(world(root, List.of("docs/"), List.of(), List.of(), List.of())));
	}

	@Test
	void aRootThatNamesOnePageLeavesTheOthersUnjudged(@TempDir Path root) {
		Fixtures.write(root, "AGENTS.md", "# A", "", "Body.");
		Fixtures.write(root, "docs/a.md", "# A", "", "Body.");
		assertViolation(VerifyDocCoverage.check(world(root, List.of("AGENTS.md"), List.of(), List.of(), List.of())),
				"docs/a.md  no documentation gate reads this page");
	}

	@Test
	void anUnjudgedPageFails(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# A", "", "Body.");
		Fixtures.write(root, "CHANGELOG.md", "# Changes", "", "Nothing.");
		assertViolation(VerifyDocCoverage.check(world(root, List.of("docs/"), List.of(), List.of(), List.of())),
				"CHANGELOG.md  no documentation gate reads this page; move it under a gate root, "
						+ "or record it in DocCoverage with the reason it stays unjudged");
	}

	@Test
	void aRecordedPageWithoutAReasonFails(@TempDir Path root) {
		Fixtures.write(root, "CHANGELOG.md", "# Changes", "", "Nothing.");
		List<DocCoverage.Exclusion> exclusions = List.of(new DocCoverage.Exclusion("CHANGELOG.md", " "));
		assertViolation(VerifyDocCoverage.check(world(root, List.of(), exclusions, List.of(), List.of())),
				"CHANGELOG.md  the DocCoverage entry has no reason; a page stays unjudged only with the "
						+ "reason it does");
	}

	@Test
	void aRecordedExclusionThatCoversNothingFails(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# A", "", "Body.");
		List<DocCoverage.Exclusion> exclusions = List.of(new DocCoverage.Exclusion("CHANGELOG.md", "No release yet."));
		assertViolation(VerifyDocCoverage.check(world(root, List.of("docs/"), exclusions, List.of(), List.of())),
				"CHANGELOG.md  DocCoverage records a page no walk finds; delete the entry, "
						+ "or restore the page it describes");
	}

	@Test
	void aRecordedDirectoryExclusionCoversItsPages(@TempDir Path root) {
		Fixtures.write(root, "legacy/a.md", "# A", "", "Body.");
		List<DocCoverage.Exclusion> exclusions = List.of(new DocCoverage.Exclusion("legacy/", "Archived."));
		assertClean(VerifyDocCoverage.check(world(root, List.of(), exclusions, List.of(), List.of())));
	}

	@Test
	void aBudgetForAPageNoGateReadsFails(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# A", "", "Body.");
		assertViolation(
				VerifyDocCoverage.check(world(root, List.of("docs/"), List.of(), List.of("CHANGELOG.md"), List.of())),
				"CHANGELOG.md  DocBudgets records a ceiling for a page no gate reads; judge the page, "
						+ "or record the exclusion");
	}

	@Test
	void aBudgetForAJudgedPagePasses(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# A", "", "Body.");
		assertClean(VerifyDocCoverage.check(
				world(root, List.of("docs/"), List.of(), List.of("docs/a.md"), List.of())));
	}

	@Test
	void aPairingExclusionNoGateReadsFails(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# A", "", "Body.");
		assertViolation(
				VerifyDocCoverage.check(world(root, List.of("docs/"), List.of(), List.of(), List.of("CHANGELOG.md"))),
				"CHANGELOG.md  excluded from pairing and read by no other gate; judge it, or record the "
						+ "reason in DocCoverage");
	}

	@Test
	void aPairingExclusionRecordedInDocCoveragePasses(@TempDir Path root) {
		Fixtures.write(root, "CHANGELOG.md", "# Changes", "", "Nothing.");
		List<DocCoverage.Exclusion> exclusions = List.of(new DocCoverage.Exclusion("CHANGELOG.md",
				"Pre-1.0 with no release, so no entry exists yet."));
		assertClean(VerifyDocCoverage.check(
				world(root, List.of(), exclusions, List.of(), List.of("CHANGELOG.md"))));
	}

	private static VerifyDocCoverage.World world(Path root, List<String> roots,
			List<DocCoverage.Exclusion> exclusions, List<String> budgets, List<String> pairingExcluded) {
		return new VerifyDocCoverage.World(DocSet.markdown(root), roots, exclusions, budgets, pairingExcluded);
	}
}
