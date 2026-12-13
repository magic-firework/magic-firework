package com.magic.firework.docs;

import static com.magic.firework.docs.GateAssertions.assertClean;
import static com.magic.firework.docs.GateAssertions.assertViolation;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class VerifyScriptNamesTest {

	@Test
	void repositoryDocumentsEveryTaskItDeclares() {
		assertClean(VerifyScriptNames.check(DocRoot.resolve()));
	}

	@Test
	void providedAndDeclaredTasksAreAccepted(@TempDir Path root) {
		Fixtures.writeRaw(root, "build.gradle", """
				tasks.register('verifyThings') {
					group = 'verification'
				}

				tasks.named('test') {
					useJUnitPlatform()
				}
				""");
		Fixtures.write(root, "AGENTS.md", "# Agents", "",
				"## Commands", "",
				"```sh",
				"./gradlew build",
				"./gradlew verifyThings",
				"./gradlew test --tests \"com.magic.firework.docs.*\"",
				"```");
		assertClean(VerifyScriptNames.check(root));
	}

	@Test
	void anUnknownTaskFails(@TempDir Path root) {
		Fixtures.writeRaw(root, "build.gradle", "tasks.register('verifyThings') {\n}\n");
		Fixtures.write(root, "AGENTS.md", "# Agents", "",
				"## Commands", "",
				"```sh",
				"./gradlew verifyThings",
				"./gradlew foo",
				"```");
		assertViolation(VerifyScriptNames.check(root), "AGENTS.md:7  ./gradlew foo names no task; "
				+ "build.gradle declares [verifyThings] and the build provides [build, check, test, runClient, "
				+ "runServer, runDatagen, runGameTest, spotlessApply, spotlessCheck]");
	}

	@Test
	void anUndocumentedDeclaredTaskFails(@TempDir Path root) {
		Fixtures.writeRaw(root, "build.gradle", "tasks.register('verifyThings') {\n}\n");
		Fixtures.write(root, "AGENTS.md", "# Agents", "", "## Commands", "", "```sh", "./gradlew build", "```");
		assertViolation(VerifyScriptNames.check(root), "build.gradle  task \"verifyThings\" is declared but no "
				+ "document names it; document it, or delete the task");
	}

	@Test
	void aDeclaredTaskNamedInProseCounts(@TempDir Path root) {
		Fixtures.writeRaw(root, "build.gradle", "tasks.register('verifyThings') {\n}\n");
		Fixtures.write(root, "AGENTS.md", "# Agents", "", "## Commands", "", "```sh", "./gradlew build", "```", "",
				"`verifyThings` checks the things.");
		assertClean(VerifyScriptNames.check(root));
	}

	@Test
	void aMissingCommandSectionFails(@TempDir Path root) {
		Fixtures.writeRaw(root, "build.gradle", "tasks.register('verifyThings') {\n}\n");
		Fixtures.write(root, "AGENTS.md", "# Agents", "", "`verifyThings` checks the things.");
		assertViolation(VerifyScriptNames.check(root), "AGENTS.md  the ## Commands section is missing; "
				+ "the command table is where every documented command lives");
	}

	@Test
	void aCommandSectionAtAnotherDepthDoesNotCount(@TempDir Path root) {
		Fixtures.writeRaw(root, "build.gradle", "tasks.register('verifyThings') {\n}\n");
		Fixtures.write(root, "AGENTS.md", "# Agents", "", "### Commands", "", "`verifyThings` checks the things.");
		assertViolation(VerifyScriptNames.check(root), "the ## Commands section is missing");
	}

	@Test
	void aFlagIsNotATask(@TempDir Path root) {
		Fixtures.writeRaw(root, "build.gradle", "tasks.register('verifyThings') {\n}\n");
		Fixtures.write(root, "AGENTS.md", "# Agents", "", "## Commands", "", "```sh", "./gradlew --stop", "```", "",
				"`verifyThings` checks the things.");
		assertClean(VerifyScriptNames.check(root));
	}

	@Test
	void aBareCommandNamesNoTask(@TempDir Path root) {
		Fixtures.writeRaw(root, "build.gradle", "tasks.register('verifyThings') {\n}\n");
		Fixtures.write(root, "AGENTS.md", "# Agents", "", "## Commands", "", "`./gradlew` needs a daemon.",
				"", "`verifyThings` checks the things.");
		assertClean(VerifyScriptNames.check(root));
	}
}
