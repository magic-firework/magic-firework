package com.magic.firework.docs;

import java.util.ArrayList;
import java.util.List;

/** Collects violations from one documentation gate so a failure lists every problem at once. */
public final class GateReport {

	private final List<String> violations = new ArrayList<>();

	/**
	 * Records one violation.
	 *
	 * @param path repo-relative document path
	 * @param line 1-based line number, or {@code 0} when the violation belongs to the file
	 * @param message what is wrong and what fixes it
	 */
	public void add(String path, int line, String message) {
		violations.add(line > 0 ? path + ":" + line + "  " + message : path + "  " + message);
	}

	/**
	 * Records one violation whose position is a single character of a line.
	 *
	 * @param path repo-relative document path
	 * @param line 1-based line number
	 * @param column 1-based character offset within the line, counted in code points
	 * @param message what is wrong and what fixes it
	 */
	public void add(String path, int line, int column, String message) {
		violations.add(path + ":" + line + ":" + column + "  " + message);
	}

	/** Records one violation that belongs to no single file, such as a registry entry. */
	public void add(String message) {
		violations.add(message);
	}

	public boolean isEmpty() {
		return violations.isEmpty();
	}

	public List<String> violations() {
		return List.copyOf(violations);
	}

	public String render() {
		return String.join("\n", violations);
	}
}
