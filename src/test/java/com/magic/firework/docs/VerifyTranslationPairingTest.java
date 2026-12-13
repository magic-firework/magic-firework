package com.magic.firework.docs;

import static com.magic.firework.docs.GateAssertions.assertClean;
import static com.magic.firework.docs.GateAssertions.assertViolation;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class VerifyTranslationPairingTest {

	private static final List<String> ENGLISH = List.of(
			"# Example",
			"",
			"English | [\u4e2d\u6587](a.zh.md)",
			"",
			"## Usage",
			"",
			"Run the thing.");

	private static final List<String> CHINESE = List.of(
			"# Example",
			"",
			"[English](a.md) | \u4e2d\u6587",
			"",
			"## Usage",
			"",
			"\u8fd0\u884c\u5b83\u3002");

	private static final String HEADER = String.join("\n",
			"# Bilingual-pair consistency record.",
			"# Source: docs/a.md",
			"# After editing either side, keep both sides saying the same thing and paste",
			"# the canonical record the bilingual gate prints.") + "\n";

	@Test
	void repositoryPairsAreConsistent() {
		assertClean(VerifyTranslationPairing.check(DocRoot.resolve()));
	}

	@Test
	void completePairPasses(@TempDir Path root) {
		String source = Fixtures.writePair(root, "docs/a.md", ENGLISH, CHINESE);
		GateReport report = new GateReport();
		VerifyTranslationPairing.checkDocument(root, source, report);
		assertClean(report);
	}

	@Test
	void paragraphCountMayDiffer(@TempDir Path root) {
		List<String> split = List.of(
				"# Example",
				"",
				"English | [\u4e2d\u6587](a.zh.md)",
				"",
				"## Usage",
				"",
				"Run the thing.",
				"",
				"Then stop.");
		String source = Fixtures.writePair(root, "docs/a.md", split, CHINESE);
		GateReport report = new GateReport();
		VerifyTranslationPairing.checkDocument(root, source, report);
		assertClean(report);
	}

	@Test
	void missingCounterpartFails(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", ENGLISH.toArray(String[]::new));
		GateReport report = new GateReport();
		VerifyTranslationPairing.checkDocument(root, "docs/a.md", report);
		assertViolation(report, "missing Chinese counterpart");
	}

	@Test
	void missingRecordFails(@TempDir Path root) {
		Fixtures.writePair(root, "docs/a.md", ENGLISH, CHINESE);
		java.io.File record = DocSet.resolve(root, "docs/a.i18n.yaml").toFile();
		record.delete();
		GateReport report = new GateReport();
		VerifyTranslationPairing.checkDocument(root, "docs/a.md", report);
		assertViolation(report, "missing consistency record");
	}

	@Test
	void missingTitleFailsOnItsOwnLine(@TempDir Path root) {
		List<String> untitled = List.of("\u4e2d\u6587", "", "\u8fd0\u884c\u5b83\u3002");
		String source = Fixtures.writePair(root, "docs/a.md", ENGLISH, untitled);
		GateReport report = new GateReport();
		VerifyTranslationPairing.checkDocument(root, source, report);
		assertViolation(report, "docs/a.zh.md:1  no level-one title");
	}

	@Test
	void switcherMismatchNamesTheLine(@TempDir Path root) {
		List<String> wrong = List.of(
				"# Example",
				"",
				"English | \u4e2d\u6587",
				"",
				"## Usage",
				"",
				"\u8fd0\u884c\u5b83\u3002");
		String source = Fixtures.writePair(root, "docs/a.md", ENGLISH, wrong);
		GateReport report = new GateReport();
		VerifyTranslationPairing.checkDocument(root, source, report);
		assertViolation(report, "docs/a.zh.md:3  the switcher must be exactly: [English](a.md) | \u4e2d\u6587");
	}

	@Test
	void missingSwitcherFails(@TempDir Path root) {
		List<String> withoutSwitcher = List.of("# Example", "", "## Usage", "", "Run the thing.");
		String source = Fixtures.writePair(root, "docs/a.md", withoutSwitcher, CHINESE);
		GateReport report = new GateReport();
		VerifyTranslationPairing.checkDocument(root, source, report);
		assertViolation(report, "docs/a.md:3  the switcher must be exactly: English | [\u4e2d\u6587](a.zh.md)");
	}

	@Test
	void switcherWithNothingAfterTheTitleFailsAtTheTitle(@TempDir Path root) {
		String source = Fixtures.writePair(root, "docs/a.md", ENGLISH, List.of("# Example"));
		GateReport report = new GateReport();
		VerifyTranslationPairing.checkDocument(root, source, report);
		assertViolation(report, "docs/a.zh.md:1  the switcher must be exactly: [English](a.md) | \u4e2d\u6587");
	}

	@Test
	void structureMismatchReportsTheChineseLine(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md",
				"# Example", "", "English | [\u4e2d\u6587](a.zh.md)", "", "## Usage", "", "- one", "- two");
		Fixtures.write(root, "docs/a.zh.md",
				"# Example", "", "[English](a.md) | \u4e2d\u6587", "", "## Usage", "", "- \u4e00");
		GateReport report = new GateReport();
		VerifyTranslationPairing.checkDocument(root, "docs/a.md", report);
		assertViolation(report, "docs/a.zh.md:7  structure token 4 does not mirror docs/a.md:7: "
				+ "English has list bullet 1 2, Chinese has list bullet 1 1");
	}

	@Test
	void extraChineseTokenNamesItsLine(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md",
				"# Example", "", "English | [\u4e2d\u6587](a.zh.md)", "", "## Usage", "", "- one");
		Fixtures.write(root, "docs/a.zh.md",
				"# Example", "", "[English](a.md) | \u4e2d\u6587", "", "## Usage", "", "- \u4e00", "",
				"| a | b |", "| --- | --- |");
		GateReport report = new GateReport();
		VerifyTranslationPairing.checkDocument(root, "docs/a.md", report);
		assertViolation(report, "docs/a.zh.md:9  structure token 5 (table 2x2) has no English counterpart "
				+ "in docs/a.md");
	}

	@Test
	void missingChineseTokenIsReported(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md",
				"# Example", "", "English | [\u4e2d\u6587](a.zh.md)", "", "## Usage", "", "- one", "- two");
		Fixtures.write(root, "docs/a.zh.md",
				"# Example", "", "[English](a.md) | \u4e2d\u6587", "", "## Usage", "", "\u8fd0\u884c\u5b83\u3002");
		GateReport report = new GateReport();
		VerifyTranslationPairing.checkDocument(root, "docs/a.md", report);
		assertViolation(report, "docs/a.zh.md:7  docs/a.md:7 has structure token 4 (list bullet 1 2) "
				+ "with no Chinese counterpart");
	}

	@Test
	void englishChangeIsNamed(@TempDir Path root) {
		Fixtures.writePair(root, "docs/a.md", ENGLISH, CHINESE);
		Fixtures.write(root, "docs/a.md",
				"# Example", "", "English | [\u4e2d\u6587](a.zh.md)", "", "## Usage", "", "Run the thing twice.");
		assertViolation(recordReport(root), "docs/a.i18n.yaml:8  section \"/example/usage\" no longer matches "
				+ "the pair (the English side changed)");
	}

	@Test
	void chineseChangeIsNamed(@TempDir Path root) {
		Fixtures.writePair(root, "docs/a.md", ENGLISH, CHINESE);
		Fixtures.write(root, "docs/a.zh.md",
				"# Example", "", "[English](a.md) | \u4e2d\u6587", "", "## Usage", "",
				"\u8fd0\u884c\u5b83\u4e24\u6b21\u3002");
		assertViolation(recordReport(root), "(the Chinese side changed)");
	}

	@Test
	void changeOnBothSidesIsNamed(@TempDir Path root) {
		Fixtures.writePair(root, "docs/a.md", ENGLISH, CHINESE);
		Fixtures.write(root, "docs/a.md",
				"# Example", "", "English | [\u4e2d\u6587](a.zh.md)", "", "## Usage", "", "Run the thing twice.");
		Fixtures.write(root, "docs/a.zh.md",
				"# Example", "", "[English](a.md) | \u4e2d\u6587", "", "## Usage", "",
				"\u8fd0\u884c\u5b83\u4e24\u6b21\u3002");
		assertViolation(recordReport(root), "(both sides changed)");
	}

	@Test
	void sectionMissingFromTheRecordNamesTheDocumentLine(@TempDir Path root) {
		Fixtures.writePair(root, "docs/a.md", ENGLISH, CHINESE);
		Map<String, PairRecord.Entry> entries = new LinkedHashMap<>(entries(root));
		entries.remove("/example/usage");
		Fixtures.writeRaw(root, "docs/a.i18n.yaml", PairRecord.render("docs/a.md", entries));
		assertViolation(recordReport(root), "docs/a.zh.md:5  section \"/example/usage\" is in the pair but "
				+ "missing from docs/a.i18n.yaml");
	}

	@Test
	void sectionMissingFromThePairNamesTheRecordLine(@TempDir Path root) {
		Fixtures.writePair(root, "docs/a.md", ENGLISH, CHINESE);
		Map<String, PairRecord.Entry> entries = new LinkedHashMap<>(entries(root));
		entries.put("/example/extra", new PairRecord.Entry("0000000000000000", "0000000000000000"));
		Fixtures.writeRaw(root, "docs/a.i18n.yaml", PairRecord.render("docs/a.md", entries));
		assertViolation(recordReport(root), "docs/a.i18n.yaml:8  section \"/example/extra\" is in the record but "
				+ "the pair no longer has it");
	}

	@Test
	void brokenRecordLineIsLocated(@TempDir Path root) {
		Fixtures.writePair(root, "docs/a.md", ENGLISH, CHINESE);
		Fixtures.writeRaw(root, "docs/a.i18n.yaml", HEADER + "/example/usage:\n  en: not-a-hash\n  zh: x\n");
		assertViolation(recordReport(root), "docs/a.i18n.yaml:5  section \"/example/usage\" needs "
				+ "'  en: <16 hex>' and '  zh: <16 hex>' on the next two lines");
	}

	@Test
	void duplicatedSectionIsLocated(@TempDir Path root) {
		Fixtures.writePair(root, "docs/a.md", ENGLISH, CHINESE);
		String record = PairRecord.render("docs/a.md", entries(root));
		Fixtures.writeRaw(root, "docs/a.i18n.yaml", record + "/example/usage:\n  en: 0000000000000000\n"
				+ "  zh: 0000000000000000\n");
		assertViolation(recordReport(root), "docs/a.i18n.yaml:11  section \"/example/usage\" appears twice");
	}

	@Test
	void unsortedSectionsAreLocated(@TempDir Path root) {
		List<String> english = List.of("# Example", "", "English | [\u4e2d\u6587](a.zh.md)", "",
				"## Usage", "", "Run it.", "", "## Notes", "", "Nothing.");
		List<String> chinese = List.of("# Example", "", "[English](a.md) | \u4e2d\u6587", "",
				"## Usage", "", "\u8fd0\u884c\u5b83\u3002", "", "## Notes", "", "\u6ca1\u4ec0\u4e48\u3002");
		Fixtures.writePair(root, "docs/a.md", english, chinese);
		Map<String, PairRecord.Entry> entries = entries(root);
		StringBuilder record = new StringBuilder(HEADER);
		for (String key : List.of("/example/usage", "/example/notes")) {
			PairRecord.Entry entry = entries.get(key);
			record.append(key).append(":\n  en: ").append(entry.english()).append("\n  zh: ")
					.append(entry.chinese()).append('\n');
		}
		Fixtures.writeRaw(root, "docs/a.i18n.yaml", record.toString());
		assertViolation(recordReport(root), "docs/a.i18n.yaml:5  sections must be sorted by key");
	}

	@Test
	void emptyRecordIsLocated(@TempDir Path root) {
		Fixtures.writePair(root, "docs/a.md", ENGLISH, CHINESE);
		Fixtures.writeRaw(root, "docs/a.i18n.yaml", "");
		assertViolation(recordReport(root), "docs/a.i18n.yaml:1  the record must end with exactly one newline");
	}

	@Test
	void exemptDocumentWithCounterpartFails(@TempDir Path root) {
		Fixtures.exemptDocuments(root);
		Fixtures.write(root, "docs/AGENTS.zh.md", "# Agents", "");
		GateReport report = new GateReport();
		VerifyTranslationPairing.checkDocument(root, "docs/AGENTS.md", report);
		assertViolation(report, "must carry no .zh.md");
	}

	@Test
	void theChineseSideMustLinkTheChinesePage(@TempDir Path root) {
		Fixtures.writePair(root, "docs/a.md", List.of("# A", "", "English | [\u4e2d\u6587](a.zh.md)", "",
				"See [b](b.zh.md)."),
				List.of("# A", "", "[English](a.md) | \u4e2d\u6587", "",
						"\u89c1 [b](b.md)\u3002"));
		Fixtures.writePair(root, "docs/b.md", List.of("# B", "", "English | [\u4e2d\u6587](b.zh.md)", "", "Body."),
				List.of("# B", "", "[English](b.md) | \u4e2d\u6587", "", "\u6b63\u6587\u3002"));
		assertViolation(recordReport(root), "docs/a.zh.md:5  link target \"b.md\" uses the wrong locale; "
				+ "expected \"b.zh.md\"");
	}

	@Test
	void theEnglishSideMustLinkTheEnglishPage(@TempDir Path root) {
		Fixtures.writePair(root, "docs/a.md", List.of("# A", "", "English | [\u4e2d\u6587](a.zh.md)", "",
				"See [b](b.zh.md)."),
				List.of("# A", "", "[English](a.md) | \u4e2d\u6587", "",
						"\u89c1 [b](b.zh.md)\u3002"));
		Fixtures.writePair(root, "docs/b.md", List.of("# B", "", "English | [\u4e2d\u6587](b.zh.md)", "", "Body."),
				List.of("# B", "", "[English](b.md) | \u4e2d\u6587", "", "\u6b63\u6587\u3002"));
		assertViolation(recordReport(root), "docs/a.md:5  link target \"b.zh.md\" uses the wrong locale; "
				+ "expected \"b.md\"");
	}

	@Test
	void eachSideKeepsItsOwnLocaleLink(@TempDir Path root) {
		Fixtures.writePair(root, "docs/a.md", List.of("# A", "", "English | [\u4e2d\u6587](a.zh.md)", "",
				"See [b](b.md)."),
				List.of("# A", "", "[English](a.md) | \u4e2d\u6587", "",
						"\u89c1 [b](b.zh.md)\u3002"));
		Fixtures.writePair(root, "docs/b.md", List.of("# B", "", "English | [\u4e2d\u6587](b.zh.md)", "", "Body."),
				List.of("# B", "", "[English](b.md) | \u4e2d\u6587", "", "\u6b63\u6587\u3002"));
		assertClean(recordReport(root));
	}

	@Test
	void aDeadTargetIsReportedOnTheSideThatAuthoredIt(@TempDir Path root) {
		Fixtures.write(root, "docs/b.md", "# B", "", "English | [\u4e2d\u6587](b.zh.md)", "", "Body.");
		Fixtures.writePair(root, "docs/a.md", List.of("# A", "", "English | [\u4e2d\u6587](a.zh.md)", "",
				"See [b](b.md)."),
				List.of("# A", "", "[English](a.md) | \u4e2d\u6587", "",
						"\u89c1 [b](b.zh.md)\u3002"));
		assertViolation(recordReport(root), "docs/a.zh.md:5  link target \"b.zh.md\" does not exist; "
				+ "point it at a file on disk or delete the link");
	}

	@Test
	void anExemptTargetCarriesNoLocale(@TempDir Path root) {
		Fixtures.exemptDocuments(root);
		Fixtures.writePair(root, "docs/a.md", List.of("# A", "", "English | [\u4e2d\u6587](a.zh.md)", "",
				"See [terms](i18n/terminology.md)."),
				List.of("# A", "", "[English](a.md) | \u4e2d\u6587", "",
						"\u89c1 [\u672f\u8bed](i18n/terminology.md)\u3002"));
		assertClean(recordReport(root));
	}

	@Test
	void generatedRegionsMustMatch(@TempDir Path root) {
		Fixtures.writePair(root, "docs/a.md", List.of("# A", "", "English | [\u4e2d\u6587](a.zh.md)", "",
				"<!-- BEGIN GENERATED table -->", "| a |", "<!-- END GENERATED table -->"),
				List.of("# A", "", "[English](a.md) | \u4e2d\u6587", "",
						"<!-- BEGIN GENERATED table -->", "| b |", "<!-- END GENERATED table -->"));
		assertViolation(recordReport(root), "docs/a.md:5  generated region \"table\" differs from "
				+ "docs/a.zh.md:5; regenerate it on both sides");
	}

	@Test
	void identicalGeneratedRegionsPass(@TempDir Path root) {
		List<String> english = List.of("# A", "", "English | [\u4e2d\u6587](a.zh.md)", "",
				"<!-- BEGIN GENERATED table -->", "| a |", "<!-- END GENERATED table -->");
		List<String> chinese = List.of("# A", "", "[English](a.md) | \u4e2d\u6587", "",
				"<!-- BEGIN GENERATED table -->", "| a |", "<!-- END GENERATED table -->");
		Fixtures.writePair(root, "docs/a.md", english, chinese);
		assertClean(recordReport(root));
	}

	@Test
	void aRegionMissingOnTheChineseSideFails(@TempDir Path root) {
		Fixtures.writePair(root, "docs/a.md", List.of("# A", "", "English | [\u4e2d\u6587](a.zh.md)", "",
				"<!-- BEGIN GENERATED table -->", "| a |", "<!-- END GENERATED table -->"),
				List.of("# A", "", "[English](a.md) | \u4e2d\u6587", ""));
		assertViolation(recordReport(root), "docs/a.zh.md  generated region \"table\" from docs/a.md is "
				+ "missing; write the same region on both sides");
	}

	@Test
	void aRegionOnlyOnTheChineseSideFails(@TempDir Path root) {
		Fixtures.writePair(root, "docs/a.md", List.of("# A", "", "English | [\u4e2d\u6587](a.zh.md)"),
				List.of("# A", "", "[English](a.md) | \u4e2d\u6587", "",
						"<!-- BEGIN GENERATED table -->", "| b |", "<!-- END GENERATED table -->"));
		assertViolation(recordReport(root), "docs/a.zh.md:5  generated region \"table\" has no counterpart "
				+ "in docs/a.md");
	}

	@Test
	void aLookalikeMarkerIsMalformed(@TempDir Path root) {
		Fixtures.writePair(root, "docs/a.md", List.of("# A", "", "English | [\u4e2d\u6587](a.zh.md)"),
				List.of("# A", "", "[English](a.md) | \u4e2d\u6587", "", "<!-- begin generated table -->"));
		assertViolation(recordReport(root), "docs/a.zh.md:5  malformed generated-region marker; expected "
				+ "\"<!-- BEGIN GENERATED <slug> -->\" or \"<!-- END GENERATED <slug> -->\"");
	}

	@Test
	void aRegionThatEndsWithoutBeginningIsMalformed(@TempDir Path root) {
		Fixtures.writePair(root, "docs/a.md", List.of("# A", "", "English | [\u4e2d\u6587](a.zh.md)"),
				List.of("# A", "", "[English](a.md) | \u4e2d\u6587", "", "<!-- END GENERATED table -->"));
		assertViolation(recordReport(root), "docs/a.zh.md:5  generated region \"table\" ends without a "
				+ "BEGIN marker; add it or delete this line");
	}

	@Test
	void aRegionWhoseSlugsDifferIsMalformed(@TempDir Path root) {
		Fixtures.writePair(root, "docs/a.md", List.of("# A", "", "English | [\u4e2d\u6587](a.zh.md)"),
				List.of("# A", "", "[English](a.md) | \u4e2d\u6587", "",
						"<!-- BEGIN GENERATED table -->", "<!-- END GENERATED other -->"));
		assertViolation(recordReport(root), "docs/a.zh.md:6  generated region ends as \"other\" but began as "
				+ "\"table\"; make the slugs match");
	}

	@Test
	void aRegionWithoutAnEndIsMalformed(@TempDir Path root) {
		Fixtures.writePair(root, "docs/a.md", List.of("# A", "", "English | [\u4e2d\u6587](a.zh.md)"),
				List.of("# A", "", "[English](a.md) | \u4e2d\u6587", "", "<!-- BEGIN GENERATED table -->"));
		assertViolation(recordReport(root), "docs/a.zh.md:5  generated region \"table\" has no END marker; "
				+ "close it or delete the BEGIN marker");
	}

	@Test
	void aNestedRegionIsMalformed(@TempDir Path root) {
		Fixtures.writePair(root, "docs/a.md", List.of("# A", "", "English | [\u4e2d\u6587](a.zh.md)"),
				List.of("# A", "", "[English](a.md) | \u4e2d\u6587", "",
						"<!-- BEGIN GENERATED table -->", "<!-- BEGIN GENERATED inner -->",
						"<!-- END GENERATED inner -->", "<!-- END GENERATED table -->"));
		assertViolation(recordReport(root), "docs/a.zh.md:6  generated region \"inner\" opens inside \"table\", "
				+ "opened at line 5; close it first");
	}

	private static GateReport recordReport(Path root) {
		GateReport report = new GateReport();
		VerifyTranslationPairing.checkDocument(root, "docs/a.md", report);
		return report;
	}

	private static Map<String, PairRecord.Entry> entries(Path root) {
		return PairRecord.compute(Markdown.read(root, "docs/a.md"), Markdown.read(root, "docs/a.zh.md"),
				new GateReport());
	}
}
