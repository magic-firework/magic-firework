package com.magic.firework.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.LinkedHashMap;
import java.util.Map;

import com.magic.firework.ScriptedResourceManager;
import com.magic.firework.TestIds;
import com.magic.firework.core.Id;
import org.junit.jupiter.api.Test;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;

class JsonResourceLoaderTest {
	@Test
	void aDirectoryIsListedOpenedAndConverted() {
		ScriptedResourceManager manager = new ScriptedResourceManager()
				.with("test:inks/ring.json", "{\"points\": [[0.0, 0.0]]}")
				.with("test:inks/notes.txt", "ignored")
				.with("test:shows/other.json", "{\"stamps\": []}");

		Map<ResourceLocation, Tag> documents = JsonResourceLoader.load(manager, "inks");

		assertEquals(1, documents.size());
		assertNotNull(documents.get(TestIds.of("test", "inks/ring.json")));
	}

	@Test
	void aFileThatCannotBeReadIsDroppedNotPropagated() {
		ScriptedResourceManager manager = new ScriptedResourceManager()
				.with("test:inks/good.json", "{\"points\": []}")
				.with("test:inks/bad.json", "{ not json");

		Map<ResourceLocation, Tag> documents = JsonResourceLoader.load(manager, "inks");

		assertEquals(1, documents.size(), "the unreadable file is logged and skipped");
		assertNotNull(documents.get(TestIds.of("test", "inks/good.json")));
	}

	@Test
	void aDocumentOutsideTheDirectoryHasNoId() {
		Map<ResourceLocation, Tag> documents = new LinkedHashMap<>();
		documents.put(TestIds.of("test", "shows/ring.json"), new CompoundTag());

		assertEquals(Map.of(), JsonResourceLoader.parse(documents, "inks", (id, tag) -> "parsed", "ink"));
	}

	@Test
	void theDirectoryAndExtensionAreTrimmed() {
		assertEquals(TestIds.of("test", "ring"),
				JsonResourceLoader.id(TestIds.of("test", "inks/ring.json"), "inks"));
	}

	@Test
	void aFileOutsideTheDirectoryIsNotAnEntry() {
		assertNull(JsonResourceLoader.id(TestIds.of("test", "shows/ring.json"), "inks"));
		assertNull(JsonResourceLoader.id(TestIds.of("test", "inks/ring.txt"), "inks"));
	}

	@Test
	void aRejectedFileIsDroppedNotPropagated() {
		Map<ResourceLocation, Tag> documents = new LinkedHashMap<>();
		documents.put(TestIds.of("test", "inks/good.json"), new CompoundTag());
		documents.put(TestIds.of("test", "inks/bad.json"), new CompoundTag());

		Map<Id, String> parsed = JsonResourceLoader.parse(documents, "inks", (id, tag) -> {
			if (id.path().equals("bad")) {
				throw new Exception("broken ink");
			}
			return "ok";
		}, "ink");

		assertEquals(1, parsed.size());
		assertNotNull(parsed.get(new Id("test", "good")));
		assertNull(parsed.get(new Id("test", "bad")));
	}
}
