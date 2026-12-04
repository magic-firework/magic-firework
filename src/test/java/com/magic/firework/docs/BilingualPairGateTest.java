package com.magic.firework.docs;

import static com.magic.firework.docs.GateAssertions.assertClean;
import static com.magic.firework.docs.GateAssertions.assertViolation;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BilingualPairGateTest {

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

	@Test
	void repositoryPairsAreConsistent() {
		assertClean(BilingualPairGate.check(DocRoot.resolve()));
	}

	@Test
	void completePairPasses(@TempDir Path root) {
		String source = Fixtures.writePair(root, "docs/a.md", ENGLISH, CHINESE);
		GateReport report = new GateReport();
		BilingualPairGate.checkDocument(root, source, report);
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
		BilingualPairGate.checkDocument(root, source, report);
		assertClean(report);
	}

	@Test
	void missingCounterpartFails(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md", ENGLISH.toArray(String[]::new));
		GateReport report = new GateReport();
		BilingualPairGate.checkDocument(root, "docs/a.md", report);
		assertViolation(report, "missing Chinese counterpart");
	}

	@Test
	void missingRecordFails(@TempDir Path root) {
		Fixtures.writePair(root, "docs/a.md", ENGLISH, CHINESE);
		Fixtures.writePair(root, "docs/a.md", ENGLISH, CHINESE);
		java.io.File record = DocSet.resolve(root, "docs/a.i18n.yaml").toFile();
		record.delete();
		GateReport report = new GateReport();
		BilingualPairGate.checkDocument(root, "docs/a.md", report);
		assertViolation(report, "missing consistency record");
	}

	@Test
	void staleRecordFails(@TempDir Path root) {
		Fixtures.writePair(root, "docs/a.md", ENGLISH, CHINESE);
		Fixtures.writeRaw(root, "docs/a.i18n.yaml", PairRecord.render("docs/a.md",
				Map.of("/example/usage", new PairRecord.Entry("0123456789abcdef", "0123456789abcdef"))));
		GateReport report = new GateReport();
		BilingualPairGate.checkDocument(root, "docs/a.md", report);
		assertViolation(report, "no longer matches the pair");
	}

	@Test
	void structureMismatchFails(@TempDir Path root) {
		Fixtures.write(root, "docs/a.md",
				"# Example", "", "English | [\u4e2d\u6587](a.zh.md)", "", "## Usage", "", "- one", "- two");
		Fixtures.write(root, "docs/a.zh.md",
				"# Example", "", "[English](a.md) | \u4e2d\u6587", "", "## Usage", "", "- one");
		GateReport report = new GateReport();
		BilingualPairGate.checkDocument(root, "docs/a.md", report);
		assertViolation(report, "structure token");
	}

	@Test
	void missingSwitcherFails(@TempDir Path root) {
		List<String> withoutSwitcher = List.of("# Example", "", "## Usage", "", "Run the thing.");
		String source = Fixtures.writePair(root, "docs/a.md", withoutSwitcher, CHINESE);
		GateReport report = new GateReport();
		BilingualPairGate.checkDocument(root, source, report);
		assertViolation(report, "links to its counterpart with exactly");
	}

	@Test
	void exemptDocumentWithCounterpartFails(@TempDir Path root) {
		Fixtures.exemptDocuments(root);
		Fixtures.write(root, "docs/AGENTS.zh.md", "# Agents", "");
		GateReport report = new GateReport();
		BilingualPairGate.checkDocument(root, "docs/AGENTS.md", report);
		assertViolation(report, "must carry no .zh.md");
	}
}
