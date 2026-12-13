package com.magic.firework.docs;

import static com.magic.firework.docs.GateAssertions.assertClean;
import static com.magic.firework.docs.GateAssertions.assertViolation;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class VerifyMdWrapTest {

	@Test
	void repositoryKeepsOneParagraphPerLine() {
		assertClean(VerifyMdWrap.check(DocRoot.resolve()));
	}

	@Test
	void oneParagraphPerLinePasses(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# Title", "",
				"A single paragraph on a single line.", "",
				"- first item", "- second item", "",
				"| cell | cell |", "| --- | --- |", "| cell | cell |", "",
				"```java", "first();", "second();", "```");
		assertClean(VerifyMdWrap.check(root));
	}

	@Test
	void hardWrappedParagraphFails(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# Title", "",
				"A paragraph that was wrapped", "with an editor at column eighty.");
		assertViolation(VerifyMdWrap.check(root),
				"docs/a.md:3  hard-wrapped paragraph continues on line 4; keep one paragraph on one physical line");
	}

	@Test
	void aRunOfWrappedLinesIsReportedOnce(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# Title", "", "one", "two", "three");
		GateReport report = VerifyMdWrap.check(root);
		assertViolation(report, "docs/a.md:3  hard-wrapped paragraph continues on lines 4-5");
		assertEquals(1, report.violations().size(), report.render());
	}

	@Test
	void quotedParagraphWrapFails(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# Title", "", "> a quoted paragraph", "> wrapped onto a second line");
		assertViolation(VerifyMdWrap.check(root), "docs/a.md:3  hard-wrapped paragraph continues on line 4");
	}

	@Test
	void listContinuationWrapFails(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# Title", "", "- an item that was wrapped", "  onto a second line");
		assertViolation(VerifyMdWrap.check(root), "docs/a.md:3  hard-wrapped paragraph continues on line 4");
	}

	@Test
	void deeperIndentedListContentPasses(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# Title", "", "- item", "    continued nested block");
		assertClean(VerifyMdWrap.check(root));
	}

	@Test
	void setextHeadingIsNotAParagraph(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "Title", "=====", "", "Prose.");
		assertClean(VerifyMdWrap.check(root));
	}

	@Test
	void twoLineHtmlBlockIsNotAParagraph(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# Title", "", "<div class=\"note\">",
				"  a note that occupies two lines", "</div>", "", "Prose.");
		assertClean(VerifyMdWrap.check(root));
	}

	@Test
	void lazyQuoteContinuationFails(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# Title", "", "> a quoted paragraph", "carried on without the marker");
		assertViolation(VerifyMdWrap.check(root), "docs/a.md:3  hard-wrapped paragraph continues on line 4");
	}

	@Test
	void indentedCodeBlockPasses(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# Title", "", "Sample:", "", "    first();", "    second();", "", "Done.");
		assertClean(VerifyMdWrap.check(root));
	}
}
