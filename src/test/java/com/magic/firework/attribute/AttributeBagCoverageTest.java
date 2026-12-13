package com.magic.firework.attribute;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import net.minecraft.nbt.ByteArrayTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;

/** The flat attribute map and the typed accessors every layer reads it through. */
class AttributeBagCoverageTest {

	@Test
	void anEmptyTagIsTheSharedEmptyBag() {
		assertSame(AttributeBag.EMPTY, AttributeBag.of(null));
		assertSame(AttributeBag.EMPTY, AttributeBag.of(new CompoundTag()));
		assertSame(AttributeBag.EMPTY, AttributeBag.load(null));
		assertSame(AttributeBag.EMPTY, AttributeBag.load(StringTag.valueOf("not a compound")));
	}

	@Test
	void aNumericBooleanKeyBecomesABoolean() {
		CompoundTag tag = new CompoundTag();
		tag.putInt("trail", 1);
		tag.putInt("flicker", 0);
		AttributeBag bag = AttributeBag.of(tag);
		assertTrue(bag.raw().getBoolean("trail"));
		assertFalse(bag.raw().getBoolean("flicker"));
	}

	@Test
	void aColourArrayReadsFromEveryNbtShape() {
		CompoundTag tag = new CompoundTag();
		tag.put("a", new IntArrayTag(new int[]{1, 2}));
		tag.put("b", new ByteArrayTag(new byte[]{1, (byte) 255}));
		ListTag list = new ListTag();
		list.add(net.minecraft.nbt.DoubleTag.valueOf(3.0));
		list.add(net.minecraft.nbt.DoubleTag.valueOf(4.0));
		tag.put("c", list);
		AttributeBag bag = AttributeBag.of(tag);
		assertEquals(2, bag.intArray("a").length);
		assertEquals(255, bag.intArray("b")[1]);
		assertEquals(4, bag.intArray("c")[1]);
		assertEquals(0, bag.intArray("missing").length);
	}

	@Test
	void aBagCopiesOnWriteAndKeepsItsKeys() {
		AttributeBag bag = AttributeBag.EMPTY.withFloat("flight.speed", 1.5F).withInt("afterglow", 3)
				.withBoolean("trail", true).withString("show", "magic-firework:ring12");
		assertEquals(4, bag.keys().size());
		assertTrue(bag.has("show"));
		assertFalse(bag.has(null));
		assertFalse(bag.has("nope"));
		assertEquals(1.5F, bag.raw().getFloat("flight.speed"));
		assertEquals("magic-firework:ring12", bag.copy().getString("show"));
		assertEquals(bag.copy(), bag.save());
		assertEquals(bag, AttributeBag.of(bag.copy()));
		assertSame(bag, bag);
		assertNotEquals(bag, bag.without("show"));
		assertEquals(bag.hashCode(), AttributeBag.of(bag.copy()).hashCode());
		assertTrue(bag.toString().startsWith("AttributeBag"));
	}

	@Test
	void aBagIgnoresANullWrite() {
		AttributeBag bag = AttributeBag.EMPTY.with("key", null);
		assertTrue(bag.isEmpty());
		assertSame(bag, bag.with(null, IntTag.valueOf(1)));
	}

	@Test
	void removingAnAbsentKeyIsANoOpAndRemovingAPresentOneCopies() {
		AttributeBag bag = AttributeBag.EMPTY.withInt("a", 1);
		assertSame(bag, bag.without("b"));
		AttributeBag removed = bag.without("a");
		assertFalse(removed.has("a"));
		assertTrue(bag.has("a"), "the original is untouched");
	}

	@Test
	void anOverlayIsAFlatMergeWithTheUpperLayerWinning() {
		AttributeBag base = AttributeBag.EMPTY.withInt("keep", 1).withInt("shared", 1);
		AttributeBag upper = AttributeBag.EMPTY.withInt("shared", 2).withInt("new", 3);
		AttributeBag merged = base.overlay(upper);
		assertEquals(1, merged.raw().getInt("keep"));
		assertEquals(2, merged.raw().getInt("shared"));
		assertEquals(3, merged.raw().getInt("new"));
		assertSame(base, base.overlay(null));
		assertSame(base, base.overlay(AttributeBag.EMPTY));
	}

	@Test
	void everyAccessorFallsBackToItsDefault() {
		Attr.FloatAttr speed = new Attr.FloatAttr("speed", 1.0F, 0.0F, 4.0F);
		assertEquals(1.0F, speed.get(AttributeBag.EMPTY));
		assertEquals(4.0F, speed.set(AttributeBag.EMPTY, 9.0F).raw().getFloat("speed"));
		assertEquals(0.0F, speed.clamp(-1.0F));

		Attr.IntAttr glow = new Attr.IntAttr("glow", 5, 0, 10);
		assertEquals(5, glow.get(AttributeBag.EMPTY));
		assertEquals(10, glow.set(AttributeBag.EMPTY, 99).raw().getInt("glow"));
		assertEquals(0, glow.clamp(-3));

		Attr.BoolAttr trail = new Attr.BoolAttr("trail", true);
		assertTrue(trail.get(AttributeBag.EMPTY));
		assertTrue(trail.set(AttributeBag.EMPTY, true).raw().getBoolean("trail"));
		assertFalse(new Attr.BoolAttr("trail", false).get(AttributeBag.EMPTY));

		Attr.StringAttr show = new Attr.StringAttr("show", "magic-firework:basic");
		assertEquals("magic-firework:basic", show.get(AttributeBag.EMPTY));
		AttributeBag inline = show.set(AttributeBag.EMPTY, "inline");
		assertEquals("inline", show.get(inline));
		assertFalse(show.set(AttributeBag.EMPTY, "inline").equals(null));
	}
}
