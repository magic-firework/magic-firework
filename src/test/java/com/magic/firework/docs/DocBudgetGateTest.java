package com.magic.firework.docs;

import static com.magic.firework.docs.GateAssertions.assertClean;
import static com.magic.firework.docs.GateAssertions.assertViolation;

import java.nio.file.Path;
import java.util.Collections;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DocBudgetGateTest {

	@Test
	void repositoryDocumentsFitTheirBudget() {
		assertClean(DocBudgetGate.check(DocRoot.resolve()));
	}

	@Test
	void documentWithinCeilingPasses() {
		assertClean(DocBudgetGate.measure("docs/linting.md", "one two three", 700));
	}

	@Test
	void unregisteredDocumentFails(@TempDir Path root) {
		Fixtures.write(root, "docs/unknown.md", "# Unknown", "");
		assertViolation(DocBudgetGate.check(root), "no word budget is registered");
	}

	@Test
	void overCeilingFails() {
		String text = String.join(" ", Collections.nCopies(500, "word"));
		assertViolation(DocBudgetGate.measure("docs/failure-handling.md", text, 400), "exceeds the ceiling of 400");
	}

	@Test
	void chineseSideIsMeasuredInCharacters() {
		String text = "\u6587".repeat(100);
		assertViolation(DocBudgetGate.measure("docs/a.zh.md", text, 40), "exceeds the ceiling of 80");
	}

	@Test
	void registrationHygieneFails(@TempDir Path root) {
		assertViolation(DocBudgetGate.check(root), "names no document");
	}
}
