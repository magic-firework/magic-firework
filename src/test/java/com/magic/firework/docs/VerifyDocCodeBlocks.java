package com.magic.firework.docs;

import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;

import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

/**
 * G9: every fenced block carries a language from a closed list, and a language that claims to run is
 * checked before it rots. {@code json} parses with Gson, {@code bash} and {@code sh} pass
 * {@code bash -n}, which reads the block without running it, and {@code java}, {@code text} and
 * {@code markdown} label blocks that show rather than run.
 */
public final class VerifyDocCodeBlocks {

	/** The languages a fence may carry, in the order every failure message lists them. */
	private static final List<String> ALLOWED = List.of("json", "bash", "sh", "java", "text", "markdown");

	private static final String SHELL = "bash";

	private VerifyDocCodeBlocks() {
	}

	/** Checks the fences of every Markdown document under {@code root}. */
	public static GateReport check(Path root) {
		return check(root, SHELL);
	}

	/**
	 * Checks the fences of every document, running shell syntax against {@code shell}; fixture tests
	 * name a shell that cannot start to prove the environment failure is reported, never swallowed.
	 */
	public static GateReport check(Path root, String shell) {
		GateReport report = new GateReport();
		for (String document : DocSet.markdown(root)) {
			for (Markdown.Fence fence : Markdown.read(root, document).fences()) {
				String problem = checkFence(fence, shell);
				if (problem != null) {
					report.add(document, fence.openLine(), problem);
				}
			}
		}
		return report;
	}

	/** What is wrong with one fence, or {@code null} when it is verifiable. */
	private static String checkFence(Markdown.Fence fence, String shell) {
		String language = fence.info();
		if (language.isEmpty()) {
			return "fenced block has no language; allowed: " + allowed();
		}
		if (!ALLOWED.contains(language)) {
			return "fenced block language \"" + language + "\" is not verifiable; allowed: " + allowed();
		}
		String body = String.join("\n", fence.body());
		if (language.equals("json")) {
			return checkJson(body);
		}
		if (language.equals("bash") || language.equals("sh")) {
			return checkBash(shell, body);
		}
		return null;
	}

	private static String allowed() {
		return String.join(", ", ALLOWED);
	}

	private static String checkJson(String body) {
		try {
			JsonParser.parseString(body);
			return null;
		} catch (JsonParseException exception) {
			return "json does not parse: " + String.valueOf(exception.getMessage()).split("\n")[0];
		}
	}

	private static String checkBash(String shell, String body) {
		try {
			Process process = new ProcessBuilder(shell, "-n").start();
			try (Writer stdin = new OutputStreamWriter(process.getOutputStream(), StandardCharsets.UTF_8)) {
				stdin.write(body);
			}
			String errors = new String(process.getErrorStream().readAllBytes(), StandardCharsets.UTF_8);
			if (process.waitFor() == 0) {
				return null;
			}
			return "bash -n rejected the block: " + errors.strip().split("\n")[0];
		} catch (IOException | InterruptedException exception) {
			return "bash -n could not run: " + exception.getMessage();
		}
	}
}
