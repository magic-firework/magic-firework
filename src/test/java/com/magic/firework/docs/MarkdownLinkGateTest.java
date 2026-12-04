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
		assertViolation(MarkdownLinkGate.check(root), "target file does not exist");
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
}
