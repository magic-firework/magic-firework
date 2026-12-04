package com.magic.firework.docs;

import static com.magic.firework.docs.GateAssertions.assertClean;
import static com.magic.firework.docs.GateAssertions.assertViolation;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MdWrapGateTest {

	@Test
	void repositoryKeepsOneParagraphPerLine() {
		assertClean(MdWrapGate.check(DocRoot.resolve()));
	}

	@Test
	void oneParagraphPerLinePasses(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# Title", "",
				"A single paragraph on a single line.", "",
				"- first item", "- second item", "",
				"| cell | cell |", "| --- | --- |", "| cell | cell |", "",
				"```java", "first();", "second();", "```");
		assertClean(MdWrapGate.check(root));
	}

	@Test
	void hardWrappedParagraphFails(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# Title", "",
				"A paragraph that was wrapped", "with an editor at column eighty.");
		assertViolation(MdWrapGate.check(root), "hard-wrapped paragraph");
	}
}
