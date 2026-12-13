package com.magic.firework.program;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.magic.firework.MagicFirework;
import org.junit.jupiter.api.Test;

/** A spawn target is a slot or a profile, never both and never neither. */
class SpawnTargetCoverageTest {

	@Test
	void aSlotIsAnIndexAndAProfileIsAnId() {
		SpawnTarget slot = SpawnTarget.slot(0);
		assertTrue(slot.isSlot());
		assertEquals(0, slot.childIndex());
		assertFalse(SpawnTarget.of(MagicFirework.id("ring12")).isSlot());
	}

	@Test
	void aNegativeSlotAndATargetThatIsBothAreRefused() {
		assertThrows(IllegalArgumentException.class, () -> SpawnTarget.slot(-2));
		assertThrows(IllegalArgumentException.class, () -> new SpawnTarget(0, MagicFirework.id("ring12")));
		assertThrows(NullPointerException.class, () -> SpawnTarget.of(null));
	}
}
