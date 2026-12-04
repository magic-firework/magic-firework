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
}
