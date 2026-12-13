package com.magic.firework.docs;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Tasks a document may name as {@code ./gradlew <task>} without {@code build.gradle} declaring them,
 * each with the reason it exists. Gradle, the Java plugins and Loom provide these, so there is no
 * line to read; a task this build registers itself is read from {@code build.gradle} instead, and
 * never belongs here.
 */
public final class ScriptTasks {

	private static final Map<String, String> PROVIDED = new LinkedHashMap<>();

	static {
		PROVIDED.put("build", "The base plugin's lifecycle task: check plus the jar.");
		PROVIDED.put("check", "The base plugin's lifecycle task; this build adds verifyProject, the tests and "
				+ "the coverage tasks to it.");
		PROVIDED.put("test", "The java plugin's test task, which this build configures with the gates' inputs.");
		PROVIDED.put("runClient", "Loom's dev client, the only proof a client-only path works.");
		PROVIDED.put("runServer", "Loom's dedicated server, the only proof common code is side-clean.");
		PROVIDED.put("runDatagen", "Loom's datagen run, configured by fabricApi and proven by its diff.");
		PROVIDED.put("runGameTest", "Loom's GameTest server, registered by fabricApi's configureTests and run by "
				+ "hand because it downloads the game.");
		PROVIDED.put("spotlessApply", "The Spotless plugin's format task; it rewrites the tree, so it is never "
				+ "part of a check.");
		PROVIDED.put("spotlessCheck", "The Spotless plugin's check task, which `check` depends on.");
	}

	private ScriptTasks() {
	}

	/** The provided tasks, name to the reason it needs no declaration. */
	public static Map<String, String> provided() {
		return Collections.unmodifiableMap(PROVIDED);
	}
}
