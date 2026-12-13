package com.magic.firework.docs;

import static com.magic.firework.docs.GateAssertions.assertClean;
import static com.magic.firework.docs.GateAssertions.assertViolation;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class VerifyDocHomesTest {

	@Test
	void repositoryIndexesEveryFolder() {
		assertClean(VerifyDocHomes.check(DocRoot.resolve()));
	}

	@Test
	void anIndexThatListsItsPagesPasses(@TempDir Path root) {
		Fixtures.write(root, "docs/AGENTS.md", "# Docs", "", "- [a](a.md)");
		Fixtures.write(root, "docs/a.md", "# A", "", "Body.");
		assertClean(VerifyDocHomes.check(root));
	}

	@Test
	void aFolderWithoutAMapPageFails(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", "# A", "", "Body.");
		assertViolation(VerifyDocHomes.check(root), "docs/AGENTS.md  no map page: every folder holding documents "
				+ "has one, docs/AGENTS.md for docs/ and README.md below it");
	}

	@Test
	void aSubfolderWithoutAReadmeFails(@TempDir Path root) {
		Fixtures.write(root, "docs/AGENTS.md", "# Docs", "", "- [i18n](i18n/README.md)");
		Fixtures.write(root, "docs/i18n/terminology.md", "# Terms", "", "Body.");
		assertViolation(VerifyDocHomes.check(root), "docs/i18n/README.md  no map page");
	}

	@Test
	void aPageTheIndexNeverNamesFails(@TempDir Path root) {
		Fixtures.write(root, "docs/AGENTS.md", "# Docs", "", "- [a](a.md)");
		Fixtures.write(root, "docs/a.md", "# A", "", "Body.");
		Fixtures.write(root, "docs/b.md", "# B", "", "Body.");
		assertViolation(VerifyDocHomes.check(root), "docs/AGENTS.md  docs/b.md is not listed in this index; "
				+ "add a row, or move the page out of the folder");
	}

	@Test
	void theChineseIndexFallsBackToTheEnglishPage(@TempDir Path root) {
		Fixtures.write(root, "docs/i18n/README.md", "# I18n", "", "- [terms](terminology.md)");
		Fixtures.write(root, "docs/i18n/README.zh.md", "# 国际化", "", "- [术语](terminology.md)");
		Fixtures.write(root, "docs/i18n/terminology.md", "# Terms", "", "Body.");
		GateReport report = VerifyDocHomes.check(root);
		assertEquals(0, report.violations().size(), report.render());
	}

	@Test
	void theChineseIndexMustNameTheChinesePageWhereOneExists(@TempDir Path root) {
		Fixtures.write(root, "docs/i18n/README.md", "# I18n", "", "- [terms](terminology.md)");
		Fixtures.write(root, "docs/i18n/README.zh.md", "# 国际化", "", "- [术语](terminology.md)");
		Fixtures.write(root, "docs/i18n/terminology.md", "# Terms", "", "Body.");
		Fixtures.write(root, "docs/i18n/terminology.zh.md", "# 术语", "", "English | [中文](terminology.zh.md)");
		assertViolation(VerifyDocHomes.check(root), "docs/i18n/README.zh.md  docs/i18n/terminology.zh.md is not "
				+ "listed in this index; add a row, or move the page out of the folder");
	}

	@Test
	void aSkillFolderNeedsNoIndex(@TempDir Path root) {
		Fixtures.write(root, ".agents/skills/example/SKILL.md", "# Skill", "", "Body.");
		assertClean(VerifyDocHomes.check(root));
	}

	@Test
	void aRootPageNeedsNoIndex(@TempDir Path root) {
		Fixtures.write(root, "AGENTS.md", "# Agents", "", "Body.");
		assertClean(VerifyDocHomes.check(root));
	}

	@Test
	void anEntryPointIsNotRequiredToIndexItself(@TempDir Path root) {
		Fixtures.write(root, "docs/AGENTS.md", "# Docs", "", "Nothing links here.");
		assertClean(VerifyDocHomes.check(root));
	}
}
