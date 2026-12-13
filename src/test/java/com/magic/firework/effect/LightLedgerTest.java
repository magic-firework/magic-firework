package com.magic.firework.effect;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.Level;

class LightLedgerTest {
	private static final BlockPos A = new BlockPos(1, 2, 3);
	private static final BlockPos B = new BlockPos(-4, 5, 6);

	@BeforeAll
	static void bootstrapRegistries() {
		// Level.OVERWORLD lives in the dimension registry; no server is needed for that.
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@Test
	void roundTripsDimensionsAndPositions() {
		LightLedger ledger = new LightLedger();
		ledger.put(Level.OVERWORLD, A, 100L);
		ledger.put(Level.OVERWORLD, B, 200L);

		LightLedger loaded = LightLedger.fromTag(ledger.save(new CompoundTag()));

		assertEquals(Map.of(A, 100L, B, 200L), loaded.positions(Level.OVERWORLD));
		assertEquals(2, loaded.size());
	}

	@Test
	void aNonNumericPositionKeyIsSkippedNotThrown() {
		CompoundTag positions = new CompoundTag();
		positions.putLong("not-a-long", 1L);
		positions.putLong(Long.toString(A.asLong()), 2L);
		CompoundTag dimensions = new CompoundTag();
		dimensions.put(Level.OVERWORLD.location().toString(), positions);
		CompoundTag tag = new CompoundTag();
		tag.put("dimensions", dimensions);

		LightLedger loaded = LightLedger.fromTag(tag);

		assertEquals(Map.of(A, 2L), loaded.positions(Level.OVERWORLD),
				"the unreadable row is dropped and the readable one survives");
	}

	@Test
	void removingUnderUnknownConditionsIsANoOp() {
		LightLedger ledger = new LightLedger();

		ledger.remove(Level.OVERWORLD, A);
		assertTrue(ledger.isEmpty(), "an unknown dimension has nothing to remove");

		ledger.put(Level.OVERWORLD, A, 1L);
		ledger.remove(Level.OVERWORLD, B);
		assertEquals(Map.of(A, 1L), ledger.positions(Level.OVERWORLD), "an unknown position changes nothing");

		ledger.put(Level.OVERWORLD, B, 2L);
		ledger.remove(Level.OVERWORLD, A);
		assertEquals(Map.of(B, 2L), ledger.positions(Level.OVERWORLD), "the dimension stays while it has rows");
	}

	@Test
	void clearingAnEmptyLedgerIsANoOp() {
		LightLedger ledger = new LightLedger();

		ledger.clear();

		assertTrue(ledger.isEmpty());
	}

	@Test
	void removingTheLastPositionDropsTheDimension() {
		LightLedger ledger = new LightLedger();
		ledger.put(Level.OVERWORLD, A, 100L);
		ledger.remove(Level.OVERWORLD, A);

		assertTrue(ledger.isEmpty());
		assertEquals(Map.of(), ledger.positions(Level.OVERWORLD));
	}

	@Test
	void aHandEditedSaveCannotStopTheLoad() {
		CompoundTag dimensions = new CompoundTag();
		CompoundTag positions = new CompoundTag();
		positions.putLong("not-a-number", 5L);
		dimensions.put("not a dimension", positions);
		CompoundTag tag = new CompoundTag();
		tag.put("dimensions", dimensions);

		assertTrue(LightLedger.fromTag(tag).isEmpty());
		assertTrue(LightLedger.fromTag(null).isEmpty());
	}
}
