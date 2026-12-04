package com.magic.firework.docs;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Assertions shared by the gate tests: a gate is either clean or fails for the stated reason. */
final class GateAssertions {

	private GateAssertions() {
	}

	static void assertClean(GateReport report) {
		assertTrue(report.isEmpty(), report.render());
	}

	static void assertViolation(GateReport report, String fragment) {
		assertFalse(report.isEmpty(), "expected a violation containing: " + fragment);
		assertTrue(report.render().contains(fragment), "no violation mentions " + fragment + ":\n" + report.render());
	}
}
