package com.magic.firework.docs;

import static com.magic.firework.docs.GateAssertions.assertClean;
import static com.magic.firework.docs.GateAssertions.assertViolation;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class VerifyEmptyCatchTest {

	private static final String VIOLATION = "empty catch must name the error `ignored` "
			+ "and say why nothing is required";

	@Test
	void repositoryCatchesExplainThemselves() {
		assertClean(VerifyEmptyCatch.check(DocRoot.resolve()));
	}

	@Test
	void anExplainedCatchPasses(@TempDir Path root) {
		Fixtures.writeRaw(root, "src/main/java/a/X.java", """
				class X {
					void run(AutoCloseable closeable) {
						try {
							closeable.close();
						} catch (Exception ignored) {
							// closing cannot change the outcome this method reports
						}
					}
				}
				""");
		assertClean(VerifyEmptyCatch.check(root));
	}

	@Test
	void aBlockCommentExplainsTheCatch(@TempDir Path root) {
		Fixtures.writeRaw(root, "src/main/java/a/X.java", """
				class X {
					void run() {
						try {
							throw new IllegalStateException("x");
						} catch (RuntimeException ignored) {
							/* the caller reads the state, not the exception */
						}
					}
				}
				""");
		assertClean(VerifyEmptyCatch.check(root));
	}

	@Test
	void aCatchWithAStatementIsOutOfScope(@TempDir Path root) {
		Fixtures.writeRaw(root, "src/main/java/a/X.java", """
				class X {
					void run() {
						try {
							throw new IllegalStateException("x");
						} catch (RuntimeException exception) {
							LOGGER.warn("x", exception);
						}
					}
				}
				""");
		assertClean(VerifyEmptyCatch.check(root));
	}

	@Test
	void aCatchWithANestedBlockIsOutOfScope(@TempDir Path root) {
		Fixtures.writeRaw(root, "src/main/java/a/X.java", """
				class X {
					void run(boolean ready) {
						try {
							throw new IllegalStateException("x");
						} catch (RuntimeException ignored) {
							if (ready) {
								// nothing to undo
							}
						}
					}
				}
				""");
		assertClean(VerifyEmptyCatch.check(root));
	}

	@Test
	void aWrongParameterNameFails(@TempDir Path root) {
		Fixtures.writeRaw(root, "src/main/java/a/X.java", """
				class X {
					void run() {
						try {
							throw new IllegalStateException("x");
						} catch (RuntimeException exception) {
							// nothing to do
						}
					}
				}
				""");
		assertViolation(VerifyEmptyCatch.check(root), "src/main/java/a/X.java:5  " + VIOLATION);
	}

	@Test
	void aMissingExplanationFails(@TempDir Path root) {
		Fixtures.writeRaw(root, "src/main/java/a/X.java", """
				class X {
					void run() {
						try {
							throw new IllegalStateException("x");
						} catch (RuntimeException ignored) {
						}
					}
				}
				""");
		assertViolation(VerifyEmptyCatch.check(root), "src/main/java/a/X.java:5  " + VIOLATION);
	}

	@Test
	void aCommentInsideALiteralIsNotAComment(@TempDir Path root) {
		Fixtures.writeRaw(root, "src/main/java/a/X.java", """
				class X {
					void run() {
						try {
							throw new IllegalStateException("x");
						} catch (RuntimeException ignored) {
							"//";
						}
					}
				}
				""");
		assertViolation(VerifyEmptyCatch.check(root), "src/main/java/a/X.java:5  " + VIOLATION);
	}

	@Test
	void aCatchInsideALiteralIsNotACatch(@TempDir Path root) {
		Fixtures.writeRaw(root, "src/main/java/a/X.java", """
				class X {
					String sample = "catch (RuntimeException e) {}";

					void run() {
						String other = 'x' + "/* catch (RuntimeException e) { } */";
					}
				}
				""");
		assertClean(VerifyEmptyCatch.check(root));
	}

	@Test
	void aCatchInsideACommentIsNotACatch(@TempDir Path root) {
		Fixtures.writeRaw(root, "src/main/java/a/X.java", """
				class X {
					// catch (RuntimeException e) {}
					/* catch (RuntimeException e) { } */
					void run() {
					}
				}
				""");
		assertClean(VerifyEmptyCatch.check(root));
	}

	@Test
	void anUnclosedBraceIsNotReported(@TempDir Path root) {
		Fixtures.writeRaw(root, "src/main/java/a/X.java",
				"class X {\n\tvoid run() {\n\t\ttry {\n\t\t} catch (E e) {\n");
		assertClean(VerifyEmptyCatch.check(root));
	}

	@Test
	void aRepositoryWithoutSourcesPasses(@TempDir Path root) {
		assertClean(VerifyEmptyCatch.check(root));
	}
}
