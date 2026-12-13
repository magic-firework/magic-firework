package com.magic.firework.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonNull;
import com.google.gson.JsonParser;
import com.magic.firework.core.Id;
import com.magic.firework.core.show.Show;
import org.junit.jupiter.api.Test;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

/** Inline content identity, and the JSON bridge a data pack file goes through. */
class ContentRefJsonTest {

	@Test
	void anInlineReferenceNeedsADocumentAndStaysUnderTheByteCap() {
		assertThrows(IllegalArgumentException.class, () -> new ContentRef.Inline(null));
		CompoundTag huge = new CompoundTag();
		huge.putString("big", "x".repeat(com.magic.firework.core.ContentLimits.MAX_INLINE_BYTES + 16));
		assertThrows(IllegalArgumentException.class, () -> new ContentRef.Inline(huge));
	}

	@Test
	void anInlineReferenceIsIdentifiedByItsDocument() {
		CompoundTag document = new CompoundTag();
		document.putString("show", "magic-firework:ring12");
		ContentRef.Inline first = new ContentRef.Inline(document);
		document.putString("show", "changed");
		assertEquals("magic-firework:ring12", first.document().getString("show"), "the constructor copies");
		assertEquals(first.fingerprint(), first.fingerprint());
		assertEquals(first.fingerprintHex(), new ContentRef.Inline(first.document()).fingerprintHex());
		assertEquals(first, new ContentRef.Inline(first.document()));
		assertEquals(first.hashCode(), new ContentRef.Inline(first.document()).hashCode());
		assertEquals("Inline[" + first.fingerprintHex() + "]", first.toString());
		assertEquals(first, first);
		assertNotEquals(first, "not a ref");
		assertNotEquals(first, new ContentRef.Inline(new CompoundTag()));
	}

	@Test
	void aKnownIdReferencePrintsItsName() {
		Id id = new Id("magic-firework", "ring12");
		ContentRef ref = new ContentRef.ById(id);
		assertTrue(ref.toString().contains("magic-firework:ring12"));
		assertEquals(id, ((ContentRef.ById) ref).id());
	}

	@Test
	void jsonNullBecomesAnEmptyCompound() {
		assertTrue(JsonToNbt.convert(null) instanceof CompoundTag);
		assertTrue(JsonToNbt.convert(JsonNull.INSTANCE) instanceof CompoundTag);
	}

	@Test
	void numbersKeepTheTypeTheDocumentWrote() {
		assertEquals(IntTag.valueOf(7), JsonToNbt.convert(JsonParser.parseString("7")));
		assertEquals(LongTag.valueOf(9_000_000_000L),
				JsonToNbt.convert(JsonParser.parseString("9000000000")));
		assertEquals(1.5,
				((net.minecraft.nbt.NumericTag) JsonToNbt.convert(JsonParser.parseString("1.5"))).getAsDouble(),
				1.0E-9);
		assertEquals(1000.0,
				((net.minecraft.nbt.NumericTag) JsonToNbt.convert(JsonParser.parseString("1e3"))).getAsDouble(),
				1.0E-9);
		assertEquals(1000.0,
				((net.minecraft.nbt.NumericTag) JsonToNbt.convert(JsonParser.parseString("1E3"))).getAsDouble(),
				1.0E-9);
		assertEquals(IntTag.valueOf(1), JsonToNbt.convert(JsonParser.parseString("true")));
		assertEquals(StringTag.valueOf("x"), JsonToNbt.convert(JsonParser.parseString("\"x\"")));
	}

	@Test
	void anArrayKeepsTheWidestTypeItContains() {
		net.minecraft.nbt.ListTag widened = (net.minecraft.nbt.ListTag) JsonToNbt.convert(
				JsonParser.parseString("[1, 1.5]"));
		assertEquals(2, widened.size());
		assertEquals(1.5, widened.getDouble(1), 1.0E-9);
		net.minecraft.nbt.ListTag integral = (net.minecraft.nbt.ListTag) JsonToNbt.convert(
				JsonParser.parseString("[1, 2]"));
		assertEquals(2, integral.getInt(1));
	}

	@Test
	void aMixedArrayIsRefusedRatherThanDropped() {
		assertThrows(IllegalArgumentException.class,
				() -> JsonToNbt.convert(JsonParser.parseString("[1, \"two\"]")));
	}

	@Test
	void anObjectBecomesACompoundOfItsKeys() {
		Tag tag = JsonToNbt.convert(JsonParser.parseString("{\"a\": 1, \"b\": {\"c\": 2}}"));
		assertTrue(tag instanceof CompoundTag);
		assertEquals(1, ((CompoundTag) tag).getInt("a"));
		assertEquals(2, ((CompoundTag) tag).getCompound("b").getInt("c"));
	}

	@Test
	void aShowSurvivesTheBridge() throws Exception {
		Show show = TagCodec.parseShow(new Id("magic-firework", "ring12"), JsonToNbt.convert(
				JsonParser.parseString("{\"palette\": [16777215], \"stamps\": []}")), id -> null);
		assertEquals("magic-firework:ring12", show.id().toString());
	}
}
