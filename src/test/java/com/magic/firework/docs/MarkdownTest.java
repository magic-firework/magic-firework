package com.magic.firework.docs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MarkdownTest {

	@Test
	void indentedBlockAfterABlankLineIsCode(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# T", "", "Sample:", "", "    one", "    two", "", "Done.");
		Markdown markdown = Markdown.read(root, "docs/a.md");
		assertEquals(Markdown.LineKind.CODE, markdown.kindAt(4));
		assertEquals(Markdown.LineKind.CODE, markdown.kindAt(5));
		assertEquals(Markdown.LineKind.BLANK, markdown.kindAt(6));
		assertEquals(Markdown.LineKind.PROSE, markdown.kindAt(7));
	}

	@Test
	void tabIndentedBlockIsCode(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# T", "", "\tls");
		assertEquals(Markdown.LineKind.CODE, Markdown.read(root, "docs/a.md").kindAt(2));
	}

	@Test
	void indentedFirstLineIsCode(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "    ls", "", "Done.");
		assertEquals(Markdown.LineKind.CODE, Markdown.read(root, "docs/a.md").kindAt(0));
	}

	@Test
	void indentedParagraphContinuationIsStillProse(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# T", "", "Some prose", "    indented continuation");
		assertEquals(Markdown.LineKind.PROSE, Markdown.read(root, "docs/a.md").kindAt(3));
	}

	@Test
	void blankLineEndsACodeBlock(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# T", "", "    one", "", "Prose.");
		Markdown markdown = Markdown.read(root, "docs/a.md");
		assertEquals(Markdown.LineKind.CODE, markdown.kindAt(2));
		assertEquals(Markdown.LineKind.BLANK, markdown.kindAt(3));
		assertEquals(Markdown.LineKind.PROSE, markdown.kindAt(4));
	}

	@Test
	void blankLineInsideACodeBlockKeepsItTogether(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# T", "", "    one", "", "    two", "", "Prose.");
		Markdown markdown = Markdown.read(root, "docs/a.md");
		assertEquals(Markdown.LineKind.CODE, markdown.kindAt(2));
		assertEquals(Markdown.LineKind.CODE, markdown.kindAt(3));
		assertEquals(Markdown.LineKind.CODE, markdown.kindAt(4));
		assertEquals(Markdown.LineKind.PROSE, markdown.kindAt(6));
	}

	@Test
	void signatureCarriesLines(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# T", "", "## Usage", "", "- one", "", "| a | b |", "| --- | --- |",
				"", "```sh", "ls", "```");
		List<Markdown.Token> tokens = Markdown.read(root, "docs/a.md").signature();
		assertEquals("h1", tokens.get(0).text());
		assertEquals(1, tokens.get(0).line());
		assertEquals("h2", tokens.get(1).text());
		assertEquals(3, tokens.get(1).line());
		assertEquals("list bullet 1 1", tokens.get(2).text());
		assertEquals(5, tokens.get(2).line());
		assertEquals("table 2x2", tokens.get(3).text());
		assertEquals(7, tokens.get(3).line());
		assertTrue(tokens.get(4).text().startsWith("fence sh "));
		assertEquals(10, tokens.get(4).line());
	}

	@Test
	void angleTargetIsALinkAndBareSpaceIsNot(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# T", "", "[ok](<a b.md>) [bad](c d.md)");
		Markdown markdown = Markdown.read(root, "docs/a.md");
		assertEquals(1, markdown.links().size());
		assertEquals("a b.md", markdown.links().get(0).target());
		assertEquals(1, markdown.spacedLinks().size());
		assertEquals("c d.md", markdown.spacedLinks().get(0).target());
		assertEquals(3, markdown.spacedLinks().get(0).line());
	}

	@Test
	void referenceDefinitionUnwrapsAnAngleTarget(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# T", "", "[ref]: <a b.md>", "[plain]: c.md");
		List<String> targets = Markdown.read(root, "docs/a.md").links().stream()
				.map(Markdown.Link::target).toList();
		assertEquals(List.of("a b.md", "c.md"), targets);
	}

	@Test
	void sectionCarriesItsHeadingLine(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# T", "", "## Usage", "", "Body.");
		List<Markdown.Section> sections = Markdown.read(root, "docs/a.md").sections();
		assertEquals("/t/usage", sections.get(0).key());
		assertEquals(3, sections.get(0).line());
	}

	@Test
	void codeIsNotSectionContent(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# T", "", "## Usage", "", "    ls");
		assertTrue(Markdown.read(root, "docs/a.md").sections().isEmpty());
	}

	@Test
	void setextUnderlineMakesABothLineHeading(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "Title", "=====", "", "Section", "---", "", "Body.");
		Markdown markdown = Markdown.read(root, "docs/a.md");
		assertEquals(Markdown.LineKind.HEADING, markdown.kindAt(0));
		assertEquals(Markdown.LineKind.HEADING, markdown.kindAt(1));
		assertEquals(1, markdown.headings().get(0).depth());
		assertEquals("Title", markdown.headings().get(0).text());
		assertEquals(2, markdown.headings().get(1).depth());
		assertEquals(4, markdown.headings().get(1).line());
		assertEquals(List.of("/title/section"),
				markdown.sections().stream().map(Markdown.Section::key).toList());
	}

	@Test
	void aRuleLineThatStandsAloneIsStillARule(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# T", "", "---", "", "Body.");
		Markdown markdown = Markdown.read(root, "docs/a.md");
		assertEquals(Markdown.LineKind.RULE, markdown.kindAt(2));
		assertEquals(1, markdown.headings().size());
	}

	@Test
	void htmlBlockRunsToTheNextBlankLine(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# T", "", "<div>", "  a line inside the block", "</div>", "",
				"Prose.");
		Markdown markdown = Markdown.read(root, "docs/a.md");
		assertEquals(Markdown.LineKind.HTML, markdown.kindAt(2));
		assertEquals(Markdown.LineKind.HTML, markdown.kindAt(3));
		assertEquals(Markdown.LineKind.HTML, markdown.kindAt(4));
		assertEquals(Markdown.LineKind.BLANK, markdown.kindAt(5));
		assertEquals(Markdown.LineKind.PROSE, markdown.kindAt(6));
	}

	@Test
	void autolinksAreLinks(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# T", "", "See <https://example.invalid/x> or <mailto:a@b.invalid>.");
		Markdown markdown = Markdown.read(root, "docs/a.md");
		assertEquals(List.of("https://example.invalid/x", "mailto:a@b.invalid"),
				markdown.links().stream().map(Markdown.Link::target).toList());
		assertEquals(3, markdown.links().get(0).line());
	}

	@Test
	void aFenceCarriesItsInfoAndBody(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# T", "", "```sh", "ls -1", "cat a", "```", "", "Prose.");
		List<Markdown.Fence> fences = Markdown.read(root, "docs/a.md").fences();
		assertEquals(1, fences.size());
		assertEquals("sh", fences.get(0).info());
		assertEquals(3, fences.get(0).openLine());
		assertEquals(List.of("ls -1", "cat a"), fences.get(0).body());
	}

	@Test
	void aLazyQuoteContinuationIsWrapped(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# T", "", "> a quote", "carried on without the marker");
		Markdown markdown = Markdown.read(root, "docs/a.md");
		assertTrue(markdown.wrapContinues(2, 3));
		assertEquals(4, markdown.lines().size());
	}
}
