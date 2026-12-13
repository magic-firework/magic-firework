package com.magic.firework.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.magic.firework.physics.FlightStep;
import org.junit.jupiter.api.Test;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;

/** The blueprint tag, its frozen bill, the bill check, and the one flight step both hosts share. */
class BlueprintCoverageTest {

	@Test
	void aCostRoundTripsThroughItsTagAndRejectsMalformedOnes() {
		Cost cost = new Cost("minecraft:paper", 2);
		CompoundTag tag = cost.save();
		assertEquals(cost, Cost.load(tag));
		assertNull(Cost.load(StringTag.valueOf("nope")));
		assertNull(Cost.load(new CompoundTag()));
		CompoundTag blankItem = new CompoundTag();
		blankItem.putString("item", "  ");
		blankItem.putInt("count", 1);
		assertNull(Cost.load(blankItem));
		CompoundTag noCount = new CompoundTag();
		noCount.putString("item", "minecraft:paper");
		assertNull(Cost.load(noCount));
	}

	@Test
	void savingABillDropsNullAndEmptyEntriesAndLoadingDropsMalformedOnes() {
		ListTag saved = Cost.saveAll(List.of(new Cost("minecraft:paper", 1), new Cost("minecraft:gunpowder", 0)));
		assertEquals(1, saved.size());
		assertEquals(0, Cost.saveAll(null).size());
		java.util.List<Cost> withNull = new java.util.ArrayList<>();
		withNull.add(null);
		withNull.add(new Cost("minecraft:paper", 1));
		assertEquals(1, Cost.saveAll(withNull).size());
		assertEquals(1, Cost.loadAll(saved).size());

		ListTag malformed = new ListTag();
		malformed.add(StringTag.valueOf("nope"));
		assertEquals(0, Cost.loadAll(malformed).size());
		assertEquals(List.of(), Cost.loadAll(null));
		assertEquals(List.of(), Cost.loadAll(StringTag.valueOf("nope")));
	}

	@Test
	void aBlueprintIsWrittenExactlyWhenItCarriesASource() {
		CompoundTag source = new CompoundTag();
		source.putString("profile", "magic-firework:ring12");
		CompoundTag root = BlueprintData.written(source, List.of(new Cost("minecraft:paper", 1)));
		assertTrue(BlueprintData.isWritten(root));
		assertEquals("magic-firework:ring12", BlueprintData.source(root).getString("profile"));
		assertEquals(1, BlueprintData.cost(root).size());
		assertEquals(BlueprintData.CURRENT_VERSION, root.getInt("v"));

		assertFalse(BlueprintData.isWritten(null));
		assertFalse(BlueprintData.isWritten(StringTag.valueOf("nope")));
		assertTrue(BlueprintData.source(null).isEmpty());
		assertTrue(BlueprintData.source(new CompoundTag()).isEmpty());
		assertEquals(List.of(), BlueprintData.cost(null));
		assertTrue(BlueprintData.written(null, null).contains("source"));
	}

	@Test
	void aBillIsPaidExactlyWhenEveryLineIsAvailable() {
		List<Cost> bill = List.of(new Cost("minecraft:paper", 2), new Cost("minecraft:gunpowder", 1));
		assertFalse(BlueprintCrafting.canPay(null, Map.of()));
		assertFalse(BlueprintCrafting.canPay(List.of(), Map.of()));
		assertFalse(BlueprintCrafting.canPay(bill, null));
		assertFalse(BlueprintCrafting.canPay(bill, Map.of("minecraft:paper", 2)));
		assertTrue(BlueprintCrafting.canPay(bill, Map.of("minecraft:paper", 2, "minecraft:gunpowder", 1)));
		assertNull(BlueprintCrafting.pay(bill, Map.of("minecraft:paper", 1)));
	}

	@Test
	void payingABillLeavesOnlyWhatIsStillNeeded() {
		Map<String, Integer> available = new LinkedHashMap<>();
		available.put("minecraft:paper", 5);
		available.put("minecraft:gunpowder", 1);
		available.put("minecraft:string", 3);
		Map<String, Integer> left = BlueprintCrafting.pay(List.of(new Cost("minecraft:paper", 2),
				new Cost("minecraft:gunpowder", 1)), available);
		assertEquals(Map.of("minecraft:paper", 3, "minecraft:string", 3), left);
		assertEquals(5, available.get("minecraft:paper"), "the input map is untouched");
	}

	@Test
	void theFlightStepBrakesThenClampsAndHoversWhenSpent() {
		net.minecraft.world.phys.Vec3 fast = new net.minecraft.world.phys.Vec3(0.0, 16.0, 0.0);
		assertEquals(4.0, FlightStep.step(fast).length(), 1.0E-9);
		net.minecraft.world.phys.Vec3 slow = new net.minecraft.world.phys.Vec3(0.0, 0.1, 0.0);
		assertEquals(0.02, FlightStep.step(slow).y, 1.0E-9);
		assertEquals(net.minecraft.world.phys.Vec3.ZERO,
				FlightStep.step(new net.minecraft.world.phys.Vec3(0.0, 0.05, 0.0)));
		assertEquals(net.minecraft.world.phys.Vec3.ZERO, FlightStep.step(net.minecraft.world.phys.Vec3.ZERO));
		double ceiling = com.magic.firework.config.FireworkLimits.maxSpeed();
		com.magic.firework.config.FireworkLimits.maxSpeed(-1.0);
		try {
			assertEquals(net.minecraft.world.phys.Vec3.ZERO, FlightStep.step(net.minecraft.world.phys.Vec3.ZERO));
		} finally {
			com.magic.firework.config.FireworkLimits.maxSpeed(ceiling);
		}
	}
}
