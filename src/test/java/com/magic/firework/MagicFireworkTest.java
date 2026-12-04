package com.magic.firework;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class MagicFireworkTest {
	@Test
	void idKeepsTheModNamespace() {
		assertEquals("magic-firework:firework_rocket", MagicFirework.id("firework_rocket").toString());
	}

	@Test
	void onInitializeRunsWithoutFailing() {
		assertDoesNotThrow(() -> new MagicFirework().onInitialize());
	}
}
