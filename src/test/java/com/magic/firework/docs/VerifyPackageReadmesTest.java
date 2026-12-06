package com.magic.firework.docs;

import static com.magic.firework.docs.GateAssertions.assertClean;
import static com.magic.firework.docs.GateAssertions.assertViolation;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class VerifyPackageReadmesTest {

	private static final String[] CONTRACT = {
			"# com.example.pkg",
			"",
			"## Summary",
			"",
			"Registers the example entries this package owns.",
			"",
			"## Configuration",
			"",
			"No configuration fields.",
			"",
			"## Semantics",
			"",
			"The entries are created on first use.",
			"",
			"## Extension Points",
			"",
			"Add a new registration here.",
			"",
			"## Limitations",
			"",
			"- Nothing is registered yet.",
			"",
			"## Model Experience",
			"",
			"#### What an agent reads",
			"",
			"The registry call and its id literal.",
			"",
			"#### What an agent must be told",
			"",
			"Registry ids are permanent.",
			"",
			"#### What the code already states",
			"",
			"The entry's own type and defaults.",
	};

	@Test
	void repositoryPackagesCarryTheirContract() {
		assertClean(VerifyPackageReadmes.check(DocRoot.resolve()));
	}

	@Test
	void canonicalContractPasses(@TempDir Path root) {
		Fixtures.write(root, "pkg/README.md", CONTRACT);
		GateReport report = new GateReport();
		VerifyPackageReadmes.checkReadme(Markdown.read(root, "pkg/README.md"), "com.example.pkg", report);
		assertClean(report);
	}

	@Test
	void missingSectionFails(@TempDir Path root) {
		Fixtures.write(root, "pkg/README.md", "# com.example.pkg", "", "## Summary", "", "Only a summary.");
		assertViolation(checks(root), "pkg/README.md:3  the contract's six sections are");
	}

	@Test
	void reorderedSectionIsLocated(@TempDir Path root) {
		Fixtures.write(root, "pkg/README.md", "# com.example.pkg", "", "## Configuration", "", "None.",
				"", "## Summary", "", "Swapped.");
		assertViolation(checks(root), "pkg/README.md:3  section 1 is \"Configuration\"");
	}

	@Test
	void extraSectionIsLocated(@TempDir Path root) {
		Fixtures.write(root, "pkg/README.md", "# com.example.pkg", "",
				"## Summary", "", "One.", "", "## Configuration", "", "Two.", "", "## Semantics", "", "Three.", "",
				"## Extension Points", "", "Four.", "", "## Limitations", "", "Five.", "",
				"## Model Experience", "", "Six.", "", "## Appendix", "", "Seven.");
		assertViolation(checks(root), "pkg/README.md:27  section 7 is \"Appendix\", which the contract does not have");
	}

	@Test
	void readmeWithoutSectionsFailsAtLineOne(@TempDir Path root) {
		Fixtures.write(root, "pkg/README.md", "# com.example.pkg", "", "Prose only.");
		assertViolation(checks(root), "pkg/README.md:1  the contract's six sections are");
	}

	@Test
	void variantLimitationsHeadingFails(@TempDir Path root) {
		Fixtures.write(root, "pkg/README.md", CONTRACT);
		Fixtures.write(root, "pkg/README.md", "# com.example.pkg", "", "## Known Limitations", "", "- None.");
		assertViolation(checks(root), "canonical name is");
	}

	@Test
	void longSummaryFails(@TempDir Path root) {
		String summary = String.join(" ", java.util.Collections.nCopies(120, "word"));
		Fixtures.write(root, "pkg/README.md", "# com.example.pkg", "", "## Summary", "", summary);
		assertViolation(checks(root), "the limit is 100");
	}

	@Test
	void incompleteAgentBlocksFail(@TempDir Path root) {
		Fixtures.write(root, "pkg/README.md", "# com.example.pkg", "",
				"## Model Experience", "", "#### What an agent reads", "", "Only one block.");
		assertViolation(checks(root), "Model Experience blocks are [What an agent reads]; a canonical "
				+ "Model Experience is [What an agent reads, What an agent must be told, "
				+ "What the code already states]");
	}

	@Test
	void tersePackageWithoutRegistrationFails(@TempDir Path root) {
		Fixtures.write(root, "pkg/README.md", "# com.example.pkg", "",
				"## Model Experience", "", "One sentence.");
		assertViolation(checks(root), "a canonical Model Experience is");
	}

	private static GateReport checks(Path root) {
		GateReport report = new GateReport();
		VerifyPackageReadmes.checkReadme(Markdown.read(root, "pkg/README.md"), "com.example.pkg", report);
		return report;
	}
}
