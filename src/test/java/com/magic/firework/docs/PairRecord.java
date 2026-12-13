package com.magic.firework.docs;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The {@code foo.i18n.yaml} consistency record: one entry per heading section that still carries
 * language-specific prose, holding a hash of each side's blocks. The format has exactly one
 * canonical form, and this class both writes and accepts only that form.
 */
public final class PairRecord {

	/** One section's two hashes. */
	public record Entry(String english, String chinese) {
	}

	/** One break in the canonical form, with the 1-based line that carries it. */
	public record Problem(int line, String message) {
	}

	/** What a record file said, the line each section key sits on, and every way it broke the form. */
	public record Parsed(Map<String, Entry> entries, Map<String, Integer> lines, List<Problem> problems) {
	}

	private static final Pattern KEY = Pattern.compile("^([^\\s#][^:]*):$");
	private static final Pattern ENGLISH = Pattern.compile("^ {2}en: ([0-9a-f]{16})$");
	private static final Pattern CHINESE = Pattern.compile("^ {2}zh: ([0-9a-f]{16})$");
	private static final int HEADER_LINES = 4;
	private static final int ENTRY_LINES = 3;

	private PairRecord() {
	}

	/**
	 * Reads a record file, rejecting anything outside the canonical form.
	 *
	 * @param text the whole file
	 * @return the entries it declared, their lines, and the problems found
	 */
	public static Parsed parse(String text) {
		List<Problem> problems = new ArrayList<>();
		Map<String, Entry> entries = new LinkedHashMap<>();
		Map<String, Integer> lines = new LinkedHashMap<>();
		String[] split = text.split("\n", -1);
		int count = text.endsWith("\n") ? split.length - 1 : split.length;
		if (!text.endsWith("\n") || text.endsWith("\n\n")) {
			problems.add(new Problem(Math.max(1, count), "the record must end with exactly one newline"));
		}
		for (int index = 0; index < Math.min(HEADER_LINES, count); index++) {
			if (!split[index].startsWith("# ")) {
				problems.add(new Problem(index + 1, "the record opens with three '# ' comment lines"));
				break;
			}
		}
		int index = HEADER_LINES;
		while (index < count) {
			Matcher key = KEY.matcher(split[index]);
			if (!key.matches()) {
				problems.add(new Problem(index + 1, "a section key line was expected, found " + quote(split[index])));
				index++;
				continue;
			}
			String section = key.group(1);
			if (index + ENTRY_LINES > count) {
				problems.add(new Problem(index + 1, "section " + quote(section) + " has no 'en' and 'zh' pair"));
				break;
			}
			Matcher english = ENGLISH.matcher(split[index + 1]);
			Matcher chinese = CHINESE.matcher(split[index + 2]);
			if (!english.matches() || !chinese.matches()) {
				problems.add(new Problem(index + 1, "section " + quote(section)
						+ " needs '  en: <16 hex>' and '  zh: <16 hex>' on the next two lines"));
				index++;
				continue;
			}
			if (entries.putIfAbsent(section, new Entry(english.group(1), chinese.group(1))) != null) {
				problems.add(new Problem(index + 1, "section " + quote(section) + " appears twice"));
			} else {
				lines.put(section, index + 1);
			}
			index += ENTRY_LINES;
		}
		checkOrder(entries, lines, problems);
		return new Parsed(entries, lines, problems);
	}

	private static void checkOrder(Map<String, Entry> entries, Map<String, Integer> lines, List<Problem> problems) {
		List<String> keys = new ArrayList<>(entries.keySet());
		List<String> sorted = new ArrayList<>(keys);
		sorted.sort(String::compareTo);
		for (int index = 0; index < keys.size(); index++) {
			if (!keys.get(index).equals(sorted.get(index))) {
				problems.add(new Problem(lines.get(keys.get(index)), "sections must be sorted by key; "
						+ quote(keys.get(index)) + " cannot come where " + quote(sorted.get(index)) + " belongs"));
				return;
			}
		}
	}

	/**
	 * Renders the canonical record for one pair.
	 *
	 * @param sourcePath the English document path, used in the header comment
	 * @param entries section key to hashes
	 * @return the exact file contents to write
	 */
	public static String render(String sourcePath, Map<String, Entry> entries) {
		StringBuilder builder = new StringBuilder();
		builder.append("# Bilingual-pair consistency record.\n");
		builder.append("# Source: ").append(sourcePath).append('\n');
		builder.append("# After editing either side, keep both sides saying the same thing and paste\n");
		builder.append("# the canonical record the bilingual gate prints.\n");
		List<String> keys = new ArrayList<>(entries.keySet());
		keys.sort(String::compareTo);
		for (String key : keys) {
			Entry entry = entries.get(key);
			builder.append(key).append(":\n");
			builder.append("  en: ").append(entry.english()).append('\n');
			builder.append("  zh: ").append(entry.chinese()).append('\n');
		}
		return builder.toString();
	}

	/**
	 * Computes the record a pair's current contents imply.
	 *
	 * @param english the English document
	 * @param chinese the Chinese counterpart
	 * @param report collects a section that has prose on only one side
	 * @return section key to hashes, in document order
	 */
	public static Map<String, Entry> compute(Markdown english, Markdown chinese, GateReport report) {
		Map<String, Entry> entries = new LinkedHashMap<>();
		List<Markdown.Section> left = english.sections();
		List<Markdown.Section> right = chinese.sections();
		if (left.size() != right.size()) {
			report.add(chinese.path(), lastSectionLine(right),
					"the pair has " + left.size() + " English sections against " + right.size()
							+ " Chinese sections; check the heading structure");
			return entries;
		}
		for (int index = 0; index < left.size(); index++) {
			Markdown.Section source = left.get(index);
			Markdown.Section target = right.get(index);
			if (source.hasContent() != target.hasContent()) {
				report.add(chinese.path(), target.line(), "section " + quote(source.key())
						+ " carries prose on only one side of the pair");
				continue;
			}
			if (source.hasContent()) {
				entries.put(source.key(), new Entry(source.hash(), target.hash()));
			}
		}
		return entries;
	}

	private static int lastSectionLine(List<Markdown.Section> sections) {
		return sections.isEmpty() ? 1 : sections.get(sections.size() - 1).line();
	}

	static String quote(String value) {
		return '"' + value + '"';
	}
}
