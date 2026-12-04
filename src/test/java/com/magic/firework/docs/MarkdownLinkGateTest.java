package com.magic.firework.docs;

import static com.magic.firework.docs.GateAssertions.assertClean;
import static com.magic.firework.docs.GateAssertions.assertViolation;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MarkdownLinkGateTest {

	@Test
	void repositoryLinksResolve() {
		assertClean(MarkdownLinkGate.check(DocRoot.resolve()));
	}

	@Test
	void resolvingLinksAndAnchorsPass(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# A", "",
				"See [b](b.md#usage), [root](../README.md), [same](#a), and [web](https://example.com/x).");
		Fixtures.write(root, "docs/b.md", "# B", "", "## Usage", "", "<a id=\"explicit\"></a>");
		Fixtures.write(root, "README.md", "# Root", "");
		assertClean(MarkdownLinkGate.check(root));
	}

	@Test
	void missingTargetFails(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# A", "", "See [b](missing.md).");
		assertViolation(MarkdownLinkGate.check(root), "docs/a.md:3  missing.md  target file does not exist");
	}

	@Test
	void missingAnchorFails(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# A", "", "See [b](b.md#absent).");
		Fixtures.write(root, "docs/b.md", "# B", "");
		assertViolation(MarkdownLinkGate.check(root), "declares that anchor");
	}

	@Test
	void malformedEscapeFails(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# A", "", "See [b](b%zz.md).");
		assertViolation(MarkdownLinkGate.check(root), "target file does not exist");
	}

	@Test
	void escapingTheRepositoryFails(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# A", "", "See [b](../../outside.md).");
		assertViolation(MarkdownLinkGate.check(root), "resolves outside the repository");
	}

	@Test
	void linksOnHtmlAndQuoteLinesAreChecked(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# A", "",
				"<div>[b](missing.md)</div>", "",
				"> [b](quoted.md)");
		GateReport report = MarkdownLinkGate.check(root);
		assertViolation(report, "docs/a.md:3  missing.md  target file does not exist");
		assertViolation(report, "docs/a.md:5  quoted.md  target file does not exist");
	}

	@Test
	void angleBracketTargetIsChecked(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# A", "", "See [b](<my file.md>).");
		assertViolation(MarkdownLinkGate.check(root), "my file.md  target file does not exist");
	}

	@Test
	void spaceInTargetIsReported(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# A", "", "See [b](my file.md).");
		assertViolation(MarkdownLinkGate.check(root), "docs/a.md:3  my file.md  a link target may not contain a space");
	}

	@Test
	void unresolvedReferenceDefinitionIsChecked(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# A", "", "See [b][ref].", "",
				"[ref]: missing.md");
		assertViolation(MarkdownLinkGate.check(root), "docs/a.md:5  missing.md  target file does not exist");
	}

	@Test
	void indentedCodeSampleIsNotALink(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# A", "", "The syntax:", "", "    [b](missing.md)", "", "Done.");
		assertClean(MarkdownLinkGate.check(root));
	}
}
