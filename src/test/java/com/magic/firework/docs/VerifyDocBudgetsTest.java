package com.magic.firework.docs;

import static com.magic.firework.docs.GateAssertions.assertClean;
import static com.magic.firework.docs.GateAssertions.assertViolation;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.nio.file.Path;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class VerifyDocBudgetsTest {

	@Test
	void repositoryDocumentsFitTheirBudget() {
		assertClean(VerifyDocBudgets.check(DocRoot.resolve()));
	}

	@Test
	void documentWithinCeilingPasses() {
		assertClean(VerifyDocBudgets.measure("docs/linting.md", List.of("one two three"), 700));
	}

	@Test
	void overCeilingNamesTheCrossingLine() {
		List<String> lines = List.of("first line here", "second line here", "third line here");
		assertViolation(VerifyDocBudgets.measure("docs/failure-handling.md", lines, 5),
				"docs/failure-handling.md:2  9 words exceeds the ceiling of 5");
	}

	@Test
	void unregisteredDocumentFails(@TempDir Path root) {
		Fixtures.write(root, "docs/unknown.md", "# Unknown", "");
		assertViolation(VerifyDocBudgets.check(root), "no word budget is registered");
	}

	@Test
	void unregisteredChineseDocumentFails(@TempDir Path root) {
		Fixtures.write(root, "docs/unknown.zh.md", "# \u6807\u9898", "");
		assertViolation(VerifyDocBudgets.check(root), "docs/unknown.zh.md  no word budget is registered");
	}

	@Test
	void chineseSideIsNotMeasured(@TempDir Path root) {
		String sentence = String.join(" ", Collections.nCopies(4000, "\u6587\u5b57"));
		Fixtures.write(root, "docs/testing.zh.md", "# \u6807\u9898", "", sentence);
		assertFalse(VerifyDocBudgets.check(root).render().contains("docs/testing.zh.md:"));
	}

	@Test
	void registrationHygieneFails(@TempDir Path root) {
		assertViolation(VerifyDocBudgets.check(root), "names no document");
	}
}
