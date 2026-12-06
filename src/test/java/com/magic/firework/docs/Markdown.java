package com.magic.firework.docs;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Line-oriented Markdown reader for the documentation gates. It understands the subset this
 * repository writes — ATX and setext headings, fenced code, pipe tables, lists, block quotes, HTML
 * blocks, reference definitions, inline links, images and autolinks — and keeps 1-based line numbers
 * so a violation names a place a reader can open.
 */
public final class Markdown {

	/** What one physical line is, as far as the gates care. */
	public enum LineKind {
		BLANK, CODE, FENCE, HEADING, TABLE, LIST, QUOTE, HTML, RULE, REFERENCE, PROSE
	}

	/** An ATX heading: {@code text} has Markdown syntax removed, {@code slug} is its GitHub anchor. */
	public record Heading(int depth, String text, int line, String slug) {
	}

	/** An inline link, image, or reference definition target. */
	public record Link(String target, int line) {
	}

	/** One structural element the pair gate compares, with the line that carries it. */
	public record Token(String text, int line) {
	}

	/**
	 * One fenced block: the info string as written, the 1-based line of the opening fence, and the
	 * body lines it holds.
	 */
	public record Fence(String info, int openLine, List<String> body) {
	}

	/**
	 * One heading section: its slug path ({@code /} for text before the first heading), the hash of
	 * its non-code blocks, and whether it carries any prose at all.
	 */
	public record Section(String key, String hash, boolean hasContent, int line) {
	}

	private static final Pattern FENCE_OPEN = Pattern.compile("^ {0,3}(`{3,}|~{3,})(.*)$");
	private static final Pattern HEADING = Pattern.compile("^ {0,3}(#{1,6})[ \t]+(.*?)[ \t]*#*[ \t]*$");
	private static final Pattern SETEXT = Pattern.compile("^ {0,3}(=+|-+)[ \t]*$");
	private static final Pattern AUTOLINK = Pattern.compile("<(https?://[^<>\\s]+|mailto:[^<>\\s]+)>");
	private static final Pattern LIST_ITEM = Pattern.compile("^(\\s*)([-*+]|(\\d+)[.)])\\s+.*$");
	private static final Pattern TABLE_ROW = Pattern.compile("^ {0,3}\\|.*$");
	private static final Pattern RULE = Pattern.compile("^ {0,3}([-*_])(\\s*\\1){2,}[ \t]*$");
	private static final Pattern REFERENCE = Pattern.compile("^ {0,3}\\[[^\\]]+\\]:\\s*(?:<([^<>]*)>|(\\S+)).*$");
	private static final Pattern INLINE_LINK = Pattern.compile("!?\\[[^\\]]*\\]\\((?:<([^<>]*)>|([^()\\s]*))\\)");
	private static final Pattern SPACED_LINK = Pattern.compile("!?\\[[^\\]]*\\]\\(([^()]*\\s[^()]*)\\)");
	private static final Pattern LINK_TEXT = Pattern.compile("\\[([^\\]]*)\\]\\([^)]*\\)");
	private static final Pattern ANCHOR_ID = Pattern.compile("<a\\s+(?:id|name)\\s*=\\s*\"([^\"]+)\"");
	private static final Pattern INLINE_CODE = Pattern.compile("`[^`]*`");
	private static final Pattern WHITESPACE = Pattern.compile("[ \t]+");

	private final String path;
	private final List<String> lines;
	private final List<LineKind> kinds = new ArrayList<>();
	private final List<Heading> headings = new ArrayList<>();
	private final List<Link> links = new ArrayList<>();
	private final List<Link> spacedLinks = new ArrayList<>();
	private final List<Token> signature = new ArrayList<>();
	private final List<Fence> fences = new ArrayList<>();
	private List<Section> sections = List.of();
	private Map<String, Integer> anchors = Map.of();

	private Markdown(String path, List<String> lines) {
		this.path = path;
		this.lines = lines;
		parse();
	}

	/**
	 * Reads one document.
	 *
	 * @param root repository root or fixture directory
	 * @param repoPath repo-relative path joined with {@code /}
	 * @return the parsed document
	 */
	public static Markdown read(Path root, String repoPath) {
		Path file = DocSet.resolve(root, repoPath);
		try {
			return new Markdown(repoPath, Files.readAllLines(file, StandardCharsets.UTF_8));
		} catch (IOException exception) {
			throw new UncheckedIOException("cannot read " + repoPath, exception);
		}
	}

	/** Removes inline code spans so link, anchor, and typography scans skip code. */
	public static String stripInlineCode(String line) {
		return INLINE_CODE.matcher(line).replaceAll(" ");
	}

	/**
	 * Hashes one block string: SHA-256 over UTF-8, first 16 lowercase hex digits.
	 *
	 * @param text the text to hash
	 * @return 16 hex characters
	 */
	public static String hash(String text) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			return HexFormat.of().formatHex(digest.digest(text.getBytes(StandardCharsets.UTF_8))).substring(0, 16);
		} catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException("SHA-256 is required of every JVM", exception);
		}
	}

	public String path() {
		return path;
	}

	public List<String> lines() {
		return lines;
	}

	public LineKind kindAt(int index) {
		return kinds.get(index);
	}

	public List<Heading> headings() {
		return List.copyOf(headings);
	}

	public List<Link> links() {
		return List.copyOf(links);
	}

	public List<Fence> fences() {
		return List.copyOf(fences);
	}

	/** Link targets that carry a raw space, which no Markdown reader treats as a link. */
	public List<Link> spacedLinks() {
		return List.copyOf(spacedLinks);
	}

	public Map<String, Integer> anchors() {
		return anchors;
	}

	public List<Section> sections() {
		return sections;
	}

	/**
	 * The structural tokens in document order — heading depths, fenced blocks, tables, lists, and
	 * link targets — that a translation must mirror.
	 *
	 * @return comparable tokens, one per structural element
	 */
	public List<Token> signature() {
		return List.copyOf(signature);
	}

	/** The first heading whose text equals {@code text}, or {@code null}. */
	public Heading heading(String text) {
		for (Heading heading : headings) {
			if (heading.text().equals(text)) {
				return heading;
			}
		}
		return null;
	}

	/** Headings nested under {@code parent}: after it, deeper, until a heading at its depth or above. */
	public List<Heading> childHeadings(Heading parent) {
		List<Heading> children = new ArrayList<>();
		boolean inside = false;
		for (Heading heading : headings) {
			if (heading == parent) {
				inside = true;
				continue;
			}
			if (!inside) {
				continue;
			}
			if (heading.depth() <= parent.depth()) {
				break;
			}
			children.add(heading);
		}
		return children;
	}

	/** Raw content lines of a section, excluding fences, blank lines, and nested headings. */
	public List<String> bodyLines(Heading heading) {
		List<String> body = new ArrayList<>();
		int start = heading.line();
		for (int index = start; index < lines.size(); index++) {
			LineKind kind = kinds.get(index);
			if (kind == LineKind.HEADING) {
				Heading next = headingAtLine(index + 1);
				if (next == null) {
					continue;
				}
				if (next.depth() <= heading.depth()) {
					break;
				}
				body.add(lines.get(index));
				continue;
			}
			if (kind == LineKind.BLANK || kind == LineKind.FENCE || kind == LineKind.CODE) {
				continue;
			}
			body.add(lines.get(index));
		}
		return body;
	}

	/** Whitespace-separated word count of the given lines. */
	public static int words(List<String> content) {
		int words = 0;
		for (String line : content) {
			String stripped = line.strip();
			if (!stripped.isEmpty()) {
				words += stripped.split("\\s+").length;
			}
		}
		return words;
	}

	private Heading headingAtLine(int line) {
		for (Heading heading : headings) {
			if (heading.line() == line) {
				return heading;
			}
		}
		return null;
	}

	private void parse() {
		int index = skipFrontMatter();
		while (index < lines.size()) {
			String raw = lines.get(index);
			String trimmed = raw.strip();
			if (trimmed.isEmpty()) {
				kinds.add(LineKind.BLANK);
				index++;
				continue;
			}
			Matcher fence = FENCE_OPEN.matcher(raw);
			if (fence.matches()) {
				index = readFence(index, fence);
				continue;
			}
			Matcher heading = HEADING.matcher(raw);
			if (heading.matches()) {
				index = readHeading(index, heading);
				continue;
			}
			if (TABLE_ROW.matcher(raw).matches()) {
				index = readTable(index);
				continue;
			}
			if (isIndentedCode(raw) && opensCodeBlock(index)) {
				index = readCode(index);
				continue;
			}
			Matcher item = LIST_ITEM.matcher(raw);
			if (item.matches()) {
				index = readList(index, item);
				continue;
			}
			if (trimmed.startsWith(">")) {
				readFlowLine(index);
				kinds.add(LineKind.QUOTE);
				index++;
				continue;
			}
			if (trimmed.startsWith("<")) {
				index = readHtml(index);
				continue;
			}
			Matcher reference = REFERENCE.matcher(raw);
			if (reference.matches()) {
				links.add(new Link(reference.group(1) != null ? reference.group(1) : reference.group(2), index + 1));
				kinds.add(LineKind.REFERENCE);
				index++;
				continue;
			}
			if (RULE.matcher(raw).matches()) {
				kinds.add(LineKind.RULE);
				index++;
				continue;
			}
			if (startsSetext(index)) {
				index = readSetext(index);
				continue;
			}
			readFlowLine(index);
			kinds.add(LineKind.PROSE);
			index++;
		}
		sections = readSections();
		anchors = GithubSlug.anchors(headings, readExplicitAnchors());
	}

	/**
	 * Treats a leading {@code ---} block as front matter: its lines are neither prose nor structure,
	 * so a wrapped YAML description never trips the line-wrap gate.
	 */
	private int skipFrontMatter() {
		if (lines.isEmpty() || !lines.get(0).strip().equals("---")) {
			return 0;
		}
		int closing = 1;
		while (closing < lines.size() && !lines.get(closing).strip().equals("---")) {
			closing++;
		}
		if (closing >= lines.size()) {
			return 0;
		}
		for (int line = 0; line <= closing; line++) {
			kinds.add(LineKind.REFERENCE);
		}
		return closing + 1;
	}

	private int readFence(int start, Matcher open) {
		String marker = open.group(1);
		char markerChar = marker.charAt(0);
		int markerLength = marker.length();
		String info = open.group(2).strip();
		List<String> body = new ArrayList<>();
		kinds.add(LineKind.FENCE);
		int index = start + 1;
		while (index < lines.size()) {
			String candidate = lines.get(index).strip();
			boolean closing = candidate.length() >= markerLength
					&& candidate.chars().allMatch(value -> value == markerChar);
			kinds.add(LineKind.FENCE);
			index++;
			if (closing) {
				break;
			}
			body.add(lines.get(index - 1));
		}
		signature.add(new Token("fence " + info + " " + hash(String.join("\n", body)), start + 1));
		fences.add(new Fence(info, start + 1, List.copyOf(body)));
		return index;
	}

	/**
	 * One HTML block: the line that opens it and every line up to the next blank line. CommonMark
	 * gives the whole block raw treatment, so no line inside is read as prose.
	 */
	private int readHtml(int start) {
		int index = start;
		while (index < lines.size() && !lines.get(index).strip().isEmpty()) {
			readFlowLine(index);
			kinds.add(LineKind.HTML);
			index++;
		}
		return index;
	}

	/** Whether a prose line at {@code index} is underlined by a setext heading marker. */
	private boolean startsSetext(int index) {
		return index + 1 < lines.size() && SETEXT.matcher(lines.get(index + 1)).matches();
	}

	/**
	 * A setext heading: the prose line plus its {@code ===} or {@code ---} underline, which is a
	 * level-one or level-two heading. Both physical lines belong to the heading, so neither is prose.
	 */
	private int readSetext(int index) {
		String text = renderInline(lines.get(index).strip());
		int depth = lines.get(index + 1).strip().startsWith("=") ? 1 : 2;
		headings.add(new Heading(depth, text, index + 1, GithubSlug.of(text)));
		signature.add(new Token("h" + depth, index + 1));
		kinds.add(LineKind.HEADING);
		kinds.add(LineKind.HEADING);
		return index + 2;
	}

	private int readHeading(int index, Matcher heading) {
		int depth = heading.group(1).length();
		String text = renderInline(heading.group(2));
		headings.add(new Heading(depth, text, index + 1, GithubSlug.of(text)));
		signature.add(new Token("h" + depth, index + 1));
		kinds.add(LineKind.HEADING);
		return index + 1;
	}

	private int readTable(int start) {
		int rows = 0;
		int columns = 0;
		int index = start;
		while (index < lines.size() && TABLE_ROW.matcher(lines.get(index)).matches()) {
			if (rows == 0) {
				columns = countColumns(lines.get(index));
			}
			rows++;
			readFlowLine(index);
			kinds.add(LineKind.TABLE);
			index++;
		}
		signature.add(new Token("table " + rows + "x" + columns, start + 1));
		return index;
	}

	private int readList(int start, Matcher first) {
		int baseIndent = first.group(1).length();
		Matcher item = LIST_ITEM.matcher(lines.get(start));
		boolean ordered = item.matches() && Character.isDigit(item.group(2).charAt(0));
		int number = ordered && item.matches() ? Integer.parseInt(item.group(3)) : 1;
		int count = 0;
		int index = start;
		while (index < lines.size()) {
			String raw = lines.get(index);
			Matcher candidate = LIST_ITEM.matcher(raw);
			if (candidate.matches()) {
				if (candidate.group(1).length() == baseIndent) {
					count++;
				}
				readFlowLine(index);
				kinds.add(LineKind.LIST);
				index++;
				continue;
			}
			if (raw.strip().isEmpty()) {
				boolean continues = index + 1 < lines.size()
						&& LIST_ITEM.matcher(lines.get(index + 1)).matches();
				if (!continues) {
					break;
				}
				kinds.add(LineKind.BLANK);
				index++;
				continue;
			}
			if (leadingSpaces(raw) > baseIndent) {
				readFlowLine(index);
				kinds.add(LineKind.LIST);
				index++;
				continue;
			}
			break;
		}
		signature.add(new Token("list " + (ordered ? "ordered" : "bullet") + " " + number + " " + count, start + 1));
		return index;
	}

	private void readFlowLine(int index) {
		String raw = lines.get(index);
		String withoutCode = stripInlineCode(raw);
		Matcher link = INLINE_LINK.matcher(withoutCode);
		List<int[]> ranges = new ArrayList<>();
		while (link.find()) {
			String target = link.group(1) != null ? link.group(1) : link.group(2);
			links.add(new Link(target, index + 1));
			signature.add(new Token("link " + PairSignature.normalizeTarget(target), index + 1));
			ranges.add(new int[] {link.start(), link.end()});
		}
		Matcher spaced = SPACED_LINK.matcher(withoutCode);
		while (spaced.find()) {
			if (!inside(ranges, spaced.start())) {
				spacedLinks.add(new Link(spaced.group(1).strip(), index + 1));
			}
		}
		Matcher autolink = AUTOLINK.matcher(withoutCode);
		while (autolink.find()) {
			links.add(new Link(autolink.group(1), index + 1));
		}
	}

	private static boolean inside(List<int[]> ranges, int position) {
		for (int[] range : ranges) {
			if (position >= range[0] && position < range[1]) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Whether a line is indented far enough to be code: a tab or four spaces before its first
	 * non-space character.
	 */
	private static boolean isIndentedCode(String raw) {
		if (raw.strip().isEmpty()) {
			return false;
		}
		return raw.charAt(0) == '\t' || raw.startsWith("    ");
	}

	/**
	 * Whether an indented line starts a code block instead of continuing a paragraph: only after a
	 * blank line, after another code line, or at the top of the file.
	 */
	private boolean opensCodeBlock(int index) {
		if (index == 0) {
			return true;
		}
		LineKind previous = kinds.get(index - 1);
		return previous == LineKind.BLANK || previous == LineKind.CODE;
	}

	private int readCode(int start) {
		int index = start;
		while (index < lines.size() && isIndentedCode(lines.get(index))) {
			kinds.add(LineKind.CODE);
			index++;
			int next = index;
			while (next < lines.size() && lines.get(next).strip().isEmpty()) {
				next++;
			}
			if (next > index && next < lines.size() && isIndentedCode(lines.get(next))) {
				while (index < next) {
					kinds.add(LineKind.CODE);
					index++;
				}
			}
		}
		return index;
	}

	private List<Section> readSections() {
		List<Section> sections = new ArrayList<>();
		Map<Integer, Heading> headingByLine = new LinkedHashMap<>();
		for (Heading heading : headings) {
			headingByLine.put(heading.line(), heading);
		}
		List<Integer> depths = new ArrayList<>();
		List<String> slugs = new ArrayList<>();
		Map<String, Integer> occurrences = new LinkedHashMap<>();
		List<String> blocks = new ArrayList<>();
		List<String> flow = new ArrayList<>();
		String key = "/";
		int line = 1;
		for (int index = 0; index < lines.size(); index++) {
			LineKind kind = kinds.get(index);
			if (kind == LineKind.HEADING) {
				Heading heading = headingByLine.get(index + 1);
				if (heading == null) {
					// the underline of a setext heading; its text line already opened the section
					continue;
				}
				closeSection(sections, key, blocks, flow, line);
				while (!depths.isEmpty() && depths.get(depths.size() - 1) >= heading.depth()) {
					depths.remove(depths.size() - 1);
					slugs.remove(slugs.size() - 1);
				}
				depths.add(heading.depth());
				slugs.add(heading.slug());
				String candidate = "/" + String.join("/", slugs);
				int seen = occurrences.merge(candidate, 1, Integer::sum);
				key = seen == 1 ? candidate : candidate + "~" + seen;
				line = index + 1;
				continue;
			}
			if (kind == LineKind.BLANK || kind == LineKind.FENCE || kind == LineKind.CODE) {
				flushBlock(blocks, flow);
				continue;
			}
			flow.add(lines.get(index));
		}
		closeSection(sections, key, blocks, flow, line);
		return sections;
	}

	private static void closeSection(List<Section> sections, String key, List<String> blocks,
			List<String> flow, int line) {
		flushBlock(blocks, flow);
		if (blocks.isEmpty()) {
			return;
		}
		sections.add(new Section(key, hash(String.join("\n", blocks)), true, line));
		blocks.clear();
	}

	private static void flushBlock(List<String> blocks, List<String> flow) {
		if (flow.isEmpty()) {
			return;
		}
		String block = WHITESPACE.matcher(String.join("\n", flow)).replaceAll(" ").strip();
		if (!block.isEmpty()) {
			blocks.add(block);
		}
		flow.clear();
	}

	private Map<String, Integer> readExplicitAnchors() {
		Map<String, Integer> found = new LinkedHashMap<>();
		for (int index = 0; index < lines.size(); index++) {
			if (kinds.get(index) == LineKind.FENCE || kinds.get(index) == LineKind.CODE) {
				continue;
			}
			Matcher anchor = ANCHOR_ID.matcher(stripInlineCode(lines.get(index)));
			while (anchor.find()) {
				found.putIfAbsent(anchor.group(1), index + 1);
			}
		}
		return found;
	}

	private static String renderInline(String text) {
		String rendered = LINK_TEXT.matcher(text).replaceAll("$1");
		return rendered.replace("`", "").replace("**", "");
	}

	private static int countColumns(String row) {
		String withoutEscapes = row.replace("\\|", "");
		String[] cells = withoutEscapes.split("\\|", -1);
		int first = cells.length > 0 && cells[0].isBlank() ? 1 : 0;
		int last = cells.length > first && cells[cells.length - 1].isBlank() ? cells.length - 1 : cells.length;
		return Math.max(0, last - first);
	}

	/**
	 * Whether the line at {@code current} continues the paragraph that the line at {@code previous}
	 * opens: prose after prose, a quote after a quote, prose directly after a quote line (a lazy
	 * blockquote continuation), or a list continuation that is neither a new item nor a nested block.
	 */
	public boolean wrapContinues(int previous, int current) {
		LineKind left = kindAt(previous);
		LineKind right = kindAt(current);
		if (left == LineKind.QUOTE && right == LineKind.PROSE) {
			return true;
		}
		if (left != right) {
			return false;
		}
		if (left == LineKind.PROSE || left == LineKind.QUOTE) {
			return true;
		}
		if (left != LineKind.LIST) {
			return false;
		}
		String line = lines.get(current);
		if (startsListItem(line)) {
			return false;
		}
		return leadingSpaces(line) - leadingSpaces(lines.get(previous)) < 4;
	}

	/** Whether a line begins a list item, for the wrap gate's nested-item check. */
	static boolean startsListItem(String line) {
		return LIST_ITEM.matcher(line).matches();
	}

	/** The number of leading spaces, for the wrap gate's nested-block check. */
	static int leadingSpaces(String line) {
		int count = 0;
		while (count < line.length() && line.charAt(count) == ' ') {
			count++;
		}
		return count;
	}
}
