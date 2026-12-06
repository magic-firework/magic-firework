package com.magic.firework.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.EndTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;

class NbtTreeTest {
	private static CompoundTag sample(boolean reversed) {
		CompoundTag tag = new CompoundTag();
		if (reversed) {
			tag.putString("z", "last");
			tag.putInt("a", 1);
		} else {
			tag.putInt("a", 1);
			tag.putString("z", "last");
		}
		tag.put("colors", new IntArrayTag(new int[]{1, 2, 3}));
		return tag;
	}

	@Test
	void fingerprintIgnoresCompoundKeyOrder() {
		assertEquals(NbtTree.fingerprint(sample(false)), NbtTree.fingerprint(sample(true)));
	}

	@Test
	void fingerprintDistinguishesValues() {
		CompoundTag other = sample(false);
		other.putInt("a", 2);

		assertNotEquals(NbtTree.fingerprint(sample(false)), NbtTree.fingerprint(other));
	}

	@Test
	void fingerprintKeepsListOrder() {
		CompoundTag first = new CompoundTag();
		first.put("values", new IntArrayTag(new int[]{1, 2}));

		CompoundTag second = new CompoundTag();
		second.put("values", new IntArrayTag(new int[]{2, 1}));

		assertNotEquals(NbtTree.fingerprint(first), NbtTree.fingerprint(second));
	}

	@Test
	void toJsonSortsKeysAndKeepsIntegerWidth() {
		JsonObject json = NbtTree.toJson(sample(true)).getAsJsonObject();

		assertEquals("{\"a\":1,\"colors\":[1,2,3],\"z\":\"last\"}", json.toString());
		assertTrue(json.get("a").getAsJsonPrimitive().isNumber());
	}

	@Test
	void toJsonKeepsStringsAndNestedCompounds() {
		CompoundTag nested = new CompoundTag();
		nested.putString("name", "leaf");
		nested.put("count", IntTag.valueOf(2));

		JsonObject json = NbtTree.toJson(nested).getAsJsonObject();

		assertEquals("leaf", json.get("name").getAsString());
		assertEquals(2, json.get("count").getAsInt());
	}

	@Test
	void everyNbtTypeSurvivesTheCanonicalForm() {
		CompoundTag tag = new CompoundTag();
		tag.putByte("byte", (byte) 1);
		tag.putShort("short", (short) 2);
		tag.putInt("int", 3);
		tag.putLong("long", 4L);
		tag.putFloat("float", 5.5F);
		tag.putDouble("double", 6.5);
		tag.putString("string", "seven");
		tag.putByteArray("bytes", new byte[]{8, -9});
		tag.putIntArray("ints", new int[]{10});
		tag.putLongArray("longs", new long[]{11L});
		tag.put("list", new ListTag());
		tag.put("nested", new CompoundTag());

		assertEquals(6.5, NbtTree.toJson(tag).getAsJsonObject().get("double").getAsDouble(), 0.0);
		assertEquals("seven", NbtTree.toJson(tag).getAsJsonObject().get("string").getAsString());
		assertNotEquals(0L, NbtTree.fingerprint(tag));
		assertEquals(2, NbtTree.fingerprint128(tag).length);
	}

	@Test
	void anEmptyTagConvertsToJsonNull() {
		assertTrue(NbtTree.toJson(null).isJsonNull());
		assertTrue(NbtTree.toJson(EndTag.INSTANCE).isJsonNull(), "TAG_END carries nothing");
		assertNotEquals(0xCBF29CE484222325L, NbtTree.fingerprint(EndTag.INSTANCE),
				"TAG_END writes its id byte and nothing else, so the hash is still stepped once");
	}

	@Test
	void aStringToWideForUtfIsReportedLoudly() {
		StringTag wide = StringTag.valueOf("x".repeat(70_000));

		IllegalStateException thrown = assertThrows(IllegalStateException.class, () -> NbtTree.fingerprint(wide));
		assertTrue(thrown.getMessage().contains("NBT"));
	}

	@Test
	void anUnavailableDigestIsReportedLoudly() {
		IllegalStateException thrown = assertThrows(IllegalStateException.class,
				() -> NbtTree.fingerprint128(sample(false), "NO-SUCH-DIGEST"));

		assertTrue(thrown.getMessage().contains("NO-SUCH-DIGEST"));
	}

	@Test
	void tagParseKeepsTypesApart() {
		assertEquals(7, NbtTree.toJson(IntTag.valueOf(7)).getAsInt());
		assertEquals("x", NbtTree.toJson(StringTag.valueOf("x")).getAsString());
	}
}
