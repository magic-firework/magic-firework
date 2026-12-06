package com.magic.firework.docs;

import static com.magic.firework.docs.GateAssertions.assertClean;
import static com.magic.firework.docs.GateAssertions.assertViolation;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class VerifyDocCodeBlocksTest {

	private static final String ALLOWED = "json, bash, sh, java, text, markdown";

	@Test
	void repositoryFencesAreVerifiable() {
		assertClean(VerifyDocCodeBlocks.check(DocRoot.resolve()));
	}

	@Test
	void everyAllowedLanguagePasses(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# T", "",
				"```json", "{\"a\": 1}", "```", "",
				"```bash", "ls -1", "```", "",
				"```sh", "cat a | wc -l", "```", "",
				"```java", "int a = 1;", "```", "",
				"```text", "shown, not run", "```", "",
				"```markdown", "# shown, not run", "```");
		assertClean(VerifyDocCodeBlocks.check(root));
	}

	@Test
	void aFenceWithNoLanguageFails(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# T", "", "```", "ls", "```");
		assertViolation(VerifyDocCodeBlocks.check(root),
				"docs/a.md:3  fenced block has no language; allowed: " + ALLOWED);
	}

	@Test
	void anUnknownLanguageFails(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# T", "", "```yaml", "a: 1", "```");
		assertViolation(VerifyDocCodeBlocks.check(root), "docs/a.md:3  fenced block language \"yaml\" is not "
				+ "verifiable; allowed: " + ALLOWED);
	}

	@Test
	void jsonThatDoesNotParseFails(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# T", "", "```json", "{\"a\": }", "```");
		assertViolation(VerifyDocCodeBlocks.check(root), "docs/a.md:3  json does not parse:");
	}

	@Test
	void aShellBlockThatDoesNotParseFails(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# T", "", "```bash", "if then", "```");
		assertViolation(VerifyDocCodeBlocks.check(root), "docs/a.md:3  bash -n rejected the block:");
	}

	@Test
	void aShellThatCannotStartIsReported(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# T", "", "```sh", "ls -1", "```");
		assertViolation(VerifyDocCodeBlocks.check(root, "/nonexistent/bash"),
				"docs/a.md:3  bash -n could not run:");
	}

	@Test
	void proseIsNotAFence(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# T", "", "A paragraph about ``` fences.");
		assertClean(VerifyDocCodeBlocks.check(root));
	}
}
