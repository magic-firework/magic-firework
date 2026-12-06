package com.magic.firework.docs;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * G2: every Java package carries a README whose six sections are present, named exactly, and in
 * order, whose Summary stays inside its word limit, and whose Model Experience matches the form
 * {@link PackageContracts} registers for that package.
 */
public final class VerifyPackageReadmes {

	private static final Pattern LIMITATIONS_LIKE = Pattern.compile(
			"(?i)(limitation|deferred work|non-goals?|what is not here)");

	private VerifyPackageReadmes() {
	}

	/** Checks every package under the production source sets. */
	public static GateReport check(Path root) {
		GateReport report = new GateReport();
		List<JavaPackages.JavaPackage> packages = JavaPackages.discover(root);
		List<String> names = new ArrayList<>();
		for (JavaPackages.JavaPackage javaPackage : packages) {
			names.add(javaPackage.name());
			String readme = javaPackage.directory() + "/README.md";
			if (!Files.isRegularFile(DocSet.resolve(root, readme))) {
				report.add(readme, 0, "every Java package needs a contract README; see docs/AGENTS.md");
				continue;
			}
			checkReadme(Markdown.read(root, readme), javaPackage.name(), report);
		}
		checkRegistry(names, report);
		return report;
	}

	/** Checks one README against the contract; fixture tests call this directly. */
	public static void checkReadme(Markdown document, String packageName, GateReport report) {
		List<Markdown.Heading> sections = new ArrayList<>();
		for (Markdown.Heading heading : document.headings()) {
			if (heading.depth() == 2) {
				sections.add(heading);
			}
		}
		List<String> actual = sections.stream().map(Markdown.Heading::text).toList();
		if (!actual.equals(PackageContracts.SECTIONS)) {
			report.add(document.path(), sectionLine(sections, actual), sectionMessage(actual));
		}
		for (Markdown.Heading heading : document.headings()) {
			if (!heading.text().equals("Limitations") && LIMITATIONS_LIKE.matcher(heading.text()).find()) {
				report.add(document.path(), heading.line(), '"' + heading.text()
						+ "\" reads as a limitations section; the canonical name is \"Limitations\"");
			}
		}
		checkSummary(document, sections, report);
		checkModelExperience(document, sections, packageName, report);
	}

	private static int sectionLine(List<Markdown.Heading> sections, List<String> actual) {
		for (int index = 0; index < actual.size(); index++) {
			if (index >= PackageContracts.SECTIONS.size()
					|| !actual.get(index).equals(PackageContracts.SECTIONS.get(index))) {
				return sections.get(index).line();
			}
		}
		return sections.isEmpty() ? 1 : sections.get(sections.size() - 1).line();
	}

	private static String sectionMessage(List<String> actual) {
		String contract = "the contract's six sections are " + PackageContracts.SECTIONS + ", in that order";
		for (int index = 0; index < actual.size(); index++) {
			if (index >= PackageContracts.SECTIONS.size()) {
				return "section " + (index + 1) + " is " + quote(actual.get(index))
						+ ", which the contract does not have; " + contract;
			}
			if (!actual.get(index).equals(PackageContracts.SECTIONS.get(index))) {
				return "section " + (index + 1) + " is " + quote(actual.get(index)) + "; " + contract;
			}
		}
		return contract + "; only " + actual.size() + " are present";
	}

	private static String quote(String value) {
		return '"' + value + '"';
	}

	private static void checkSummary(Markdown document, List<Markdown.Heading> sections, GateReport report) {
		Markdown.Heading summary = find(sections, "Summary");
		if (summary == null) {
			return;
		}
		int words = Markdown.words(document.bodyLines(summary));
		if (words > PackageContracts.SUMMARY_WORDS) {
			report.add(document.path(), summary.line(), "the Summary runs to " + words + " words; the limit is "
					+ PackageContracts.SUMMARY_WORDS);
		}
	}

	private static void checkModelExperience(Markdown document, List<Markdown.Heading> sections,
			String packageName, GateReport report) {
		Markdown.Heading experience = find(sections, "Model Experience");
		if (experience == null) {
			return;
		}
		List<Markdown.Heading> blocks = new ArrayList<>();
		for (Markdown.Heading heading : document.childHeadings(experience)) {
			if (heading.depth() == 4) {
				blocks.add(heading);
			}
		}
		String terse = PackageContracts.terseReason(packageName);
		if (terse != null) {
			if (!blocks.isEmpty()) {
				report.add(document.path(), experience.line(), packageName + " is registered as terse in "
						+ "PackageContracts, so its Model Experience carries no level-four blocks");
			}
			if (Markdown.words(document.bodyLines(experience)) == 0) {
				report.add(document.path(), experience.line(),
						"the terse Model Experience needs its one sentence");
			}
			return;
		}
		List<String> texts = blocks.stream().map(Markdown.Heading::text).toList();
		if (!texts.equals(PackageContracts.AGENT_BLOCKS)) {
			report.add(document.path(), experience.line(), "Model Experience blocks are " + texts
					+ "; a canonical Model Experience is " + PackageContracts.AGENT_BLOCKS
					+ ", or the package joins PackageContracts.TERSE with a reason");
			return;
		}
		for (Markdown.Heading block : blocks) {
			if (Markdown.words(document.bodyLines(block)) == 0) {
				report.add(document.path(), block.line(), '"' + block.text() + "\" has no text");
			}
		}
	}

	private static void checkRegistry(List<String> packageNames, GateReport report) {
		for (String registered : PackageContracts.terse().keySet()) {
			if (!packageNames.contains(registered)) {
				report.add(registered, 0, "PackageContracts.TERSE names no discovered package — renamed or "
						+ "removed? Update the registry in the same change");
			}
		}
		for (var entry : PackageContracts.terse().entrySet()) {
			if (entry.getValue().isBlank()) {
				report.add(entry.getKey(), 0, "the terse registration has no reason");
			}
		}
	}

	private static Markdown.Heading find(List<Markdown.Heading> sections, String text) {
		for (Markdown.Heading heading : sections) {
			if (heading.text().equals(text)) {
				return heading;
			}
		}
		return null;
	}
}
