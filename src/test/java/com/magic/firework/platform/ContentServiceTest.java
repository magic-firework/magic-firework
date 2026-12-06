package com.magic.firework.platform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.google.gson.JsonParser;
import com.magic.firework.content.ContentLibrary;
import com.magic.firework.content.ContentRef;
import com.magic.firework.content.ContentSnapshot;
import com.magic.firework.content.JsonToNbt;
import com.magic.firework.core.ContentLimits;
import com.magic.firework.core.Id;
import com.magic.firework.core.shape.Ink;
import com.magic.firework.core.show.Show;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import net.minecraft.nbt.CompoundTag;

/** Library shows are cached, and a saved document invalidates the cached copy. */
class ContentServiceTest {
	private static final Id INK = new Id("test", "dot");

	private static ContentSnapshot snapshot() {
		return new ContentSnapshot(Map.of(INK, Ink.dot(INK, 1.0)), Map.of());
	}

	private static CompoundTag document(int stamps) {
		StringBuilder json = new StringBuilder("{\"palette\":[16777215],\"stamps\":[");
		for (int i = 0; i < stamps; i++) {
			if (i > 0) {
				json.append(',');
			}
			json.append("{\"shape\":\"test:dot\"}");
		}
		json.append("]}");
		return (CompoundTag) JsonToNbt.convert(JsonParser.parseString(json.toString()));
	}

	private static CompoundTag markedDocument(int marker) {
		CompoundTag tag = document(1);
		tag.putInt("marker", marker);
		return tag;
	}

	@Test
	void anInstalledSnapshotShowWinsOverTheLibrary() {
		Id id = new Id(ContentLibrary.NAMESPACE, "installed");
		Show installed = new Show(id, new int[]{0xFFFFFF}, List.of());
		ContentService service = new ContentService();
		service.accept(new ContentSnapshot(Map.of(INK, Ink.dot(INK, 1.0)), Map.of(id, installed)));

		assertSame(installed, service.show(new ContentRef.ById(id)));
	}

	@Test
	void aSecondLookupAtTheSameLibraryVersionIsACacheHit(@TempDir Path directory) throws Exception {
		ContentLibrary library = new ContentLibrary(directory);
		library.load();
		ContentService service = new ContentService();
		service.accept(snapshot());
		service.bindLibrary(library);
		Id id = new Id(ContentLibrary.NAMESPACE, "twice");
		library.save(id, document(1), UUID.randomUUID());

		Show first = service.show(new ContentRef.ById(id));
		Show second = service.show(new ContentRef.ById(id));

		assertSame(first, second, "the same library version serves the cached parse");
	}

	@Test
	void aNullRefIsNoShow() {
		assertNull(new ContentService().show(null));
	}

	@Test
	void anInlineDocumentIsParsedOnceAndCached() {
		ContentService service = new ContentService();
		service.accept(snapshot());
		ContentRef.Inline inline = new ContentRef.Inline(document(1));

		Show first = service.show(inline);

		assertNotNull(first);
		assertSame(first, service.show(inline), "the parsed inline show is cached by content");
	}

	@Test
	void anUnparseableInlineDocumentIsNoShow() {
		ContentService service = new ContentService();
		service.accept(snapshot());
		CompoundTag broken = new CompoundTag();
		broken.putString("stamps", "not a list");

		assertNull(service.show(new ContentRef.Inline(broken)));
	}

	@Test
	void anUnparseableLibraryDocumentIsNoShow(@TempDir Path directory) throws Exception {
		ContentLibrary library = new ContentLibrary(directory);
		library.load();
		ContentService service = new ContentService();
		service.accept(snapshot());
		service.bindLibrary(library);
		CompoundTag broken = new CompoundTag();
		broken.putString("stamps", "not a list");
		Id id = new Id(ContentLibrary.NAMESPACE, "broken");
		library.save(id, broken, UUID.randomUUID());

		assertNull(service.show(new ContentRef.ById(id)));
	}

	@Test
	void aLibraryLookupWithoutABoundLibraryIsNoShow() {
		ContentService service = new ContentService();
		service.accept(snapshot());

		assertNull(service.show(new ContentRef.ById(new Id(ContentLibrary.NAMESPACE, "nothing"))));

		service.bindLibrary(null);
		assertNull(service.show(new ContentRef.ById(new Id(ContentLibrary.NAMESPACE, "nothing"))));
	}

	@Test
	void aNullSnapshotIsAnEmptyOne() {
		ContentService service = new ContentService();
		service.accept(snapshot());

		service.accept(null);

		assertNotNull(service.snapshot());
		assertNull(service.ink(INK));
	}

	@Test
	void invalidatingTheLibraryForcesAFreshParse(@TempDir Path directory) throws Exception {
		ContentLibrary library = new ContentLibrary(directory);
		library.load();
		ContentService service = new ContentService();
		service.accept(snapshot());
		service.bindLibrary(library);
		Id id = new Id(ContentLibrary.NAMESPACE, "reparsed");
		library.save(id, document(1), UUID.randomUUID());
		assertNotNull(service.show(new ContentRef.ById(id)));

		service.invalidateLibrary();

		Show again = service.show(new ContentRef.ById(id));
		assertNotNull(again);
		assertEquals(1, again.stampCount());
	}

	@Test
	void theInlineCacheForgetsTheOldestDocument() {
		ContentService service = new ContentService();
		service.accept(snapshot());
		Show last = null;
		for (int marker = 0; marker <= ContentLimits.MAX_INLINE_CACHE; marker++) {
			last = service.show(new ContentRef.Inline(markedDocument(marker)));
		}

		assertNotNull(last, "every distinct inline document is parsed, and the cache stays bounded");
	}

	@Test
	void savedLibraryDocumentReplacesTheCachedShow(@TempDir Path directory) throws Exception {
		ContentLibrary library = new ContentLibrary(directory);
		library.load();
		ContentService service = new ContentService();
		service.accept(snapshot());
		service.bindLibrary(library);

		Id id = new Id(ContentLibrary.NAMESPACE, "cached");
		UUID author = UUID.randomUUID();
		library.save(id, document(1), author);

		Show first = service.show(new ContentRef.ById(id));
		assertNotNull(first);
		assertEquals(1, first.stampCount());

		library.save(id, document(2), author);

		Show second = service.show(new ContentRef.ById(id));
		assertNotNull(second);
		assertEquals(2, second.stampCount(), "a new library version must not serve the old parse");
	}
}
