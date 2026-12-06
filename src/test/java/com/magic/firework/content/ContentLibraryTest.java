package com.magic.firework.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.UUID;

import com.magic.firework.core.ContentLimits;
import com.magic.firework.core.Id;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;

class ContentLibraryTest {
	private static final UUID AUTHOR = UUID.fromString("00000000-0000-0000-0000-000000000001");
	private static final UUID OTHER = UUID.fromString("00000000-0000-0000-0000-000000000002");

	@TempDir
	private Path directory;

	private static CompoundTag document(int marker) {
		CompoundTag tag = new CompoundTag();
		tag.putInt("marker", marker);
		tag.put("stamps", new CompoundTag());
		return tag;
	}

	@Test
	void savesAndReloadsFromDisk() throws Exception {
		ContentLibrary library = new ContentLibrary(directory);
		library.save(new Id(ContentLibrary.NAMESPACE, "flower"), document(1), AUTHOR);

		ContentLibrary reopened = new ContentLibrary(directory);
		reopened.load();

		assertEquals(1, reopened.size());
		assertEquals(1,
				reopened.get(new Id(ContentLibrary.NAMESPACE, "flower")).orElseThrow().document().getInt("marker"));
		assertEquals(AUTHOR, reopened.get(new Id(ContentLibrary.NAMESPACE, "flower")).orElseThrow().author());
	}

	@Test
	void replacingKeepsTheOriginalAuthorAndTimestamp() throws Exception {
		ContentLibrary library = new ContentLibrary(directory);
		ContentLibrary.Entry first = library.save(new Id(ContentLibrary.NAMESPACE, "flower"), document(1), AUTHOR);

		ContentLibrary.Entry second = library.save(new Id(ContentLibrary.NAMESPACE, "flower"), document(2), AUTHOR);

		assertEquals(first.created(), second.created());
		assertEquals(2, second.document().getInt("marker"));
		assertEquals(1, library.size());
	}

	@Test
	void anotherAuthorCannotReplaceAnEntry() throws Exception {
		ContentLibrary library = new ContentLibrary(directory);
		library.save(new Id(ContentLibrary.NAMESPACE, "flower"), document(1), AUTHOR);

		assertThrows(IllegalStateException.class,
				() -> library.save(new Id(ContentLibrary.NAMESPACE, "flower"), document(2), OTHER));
	}

	@Test
	void quotaIsCountedPerAuthor() throws Exception {
		ContentLibrary library = new ContentLibrary(directory, 2);
		library.save(new Id(ContentLibrary.NAMESPACE, "a"), document(1), AUTHOR);
		library.save(new Id(ContentLibrary.NAMESPACE, "b"), document(1), AUTHOR);

		assertThrows(IllegalStateException.class,
				() -> library.save(new Id(ContentLibrary.NAMESPACE, "c"), document(1), AUTHOR));
		library.save(new Id(ContentLibrary.NAMESPACE, "c"), document(1), OTHER);
		assertEquals(3, library.size());
	}

	@Test
	void namesMustBeSafe() throws Exception {
		ContentLibrary library = new ContentLibrary(directory);

		assertThrows(IllegalArgumentException.class,
				() -> library.save(new Id(ContentLibrary.NAMESPACE, "../escape"), document(1), AUTHOR));
		assertThrows(IllegalArgumentException.class,
				() -> library.save(new Id("other", "flower"), document(1), AUTHOR));
		assertThrows(IllegalArgumentException.class,
				() -> library.save(new Id(ContentLibrary.NAMESPACE, "Flower"), document(1), AUTHOR));
	}

	@Test
	void emptyDocumentsAreRefused() throws Exception {
		ContentLibrary library = new ContentLibrary(directory);

		assertThrows(IllegalArgumentException.class,
				() -> library.save(new Id(ContentLibrary.NAMESPACE, "flower"), new CompoundTag(), AUTHOR));
	}

	@Test
	void aNullClockAndWriterFallBackToTheDefaults() throws Exception {
		ContentLibrary library = new ContentLibrary(directory, 1, null, null);

		ContentLibrary.Entry entry = library.save(new Id(ContentLibrary.NAMESPACE, "flower"), document(1), AUTHOR);

		assertTrue(entry.created() > 0L);
		assertTrue(Files.isRegularFile(directory.resolve("flower.nbt")));
	}

	@Test
	void loadingFromAPathThatIsNotADirectoryIsANoOp() throws Exception {
		Path file = directory.resolve("not-a-directory");
		Files.writeString(file, "x");
		ContentLibrary library = new ContentLibrary(file);

		library.load();

		assertEquals(0, library.size());
	}

	@Test
	void loadSkipsEveryFileItCannotTrust() throws Exception {
		Files.createDirectories(directory);
		Files.writeString(directory.resolve("Bad Name.nbt"), "x");
		Files.write(directory.resolve("huge.nbt"), new byte[ContentLimits.MAX_INLINE_BYTES + 1]);
		CompoundTag withoutDocument = new CompoundTag();
		withoutDocument.putInt("marker", 1);
		withoutDocument.putUUID("author", AUTHOR);
		NbtIo.write(withoutDocument, directory.resolve("nodocument.nbt").toFile());
		CompoundTag withoutAuthor = new CompoundTag();
		withoutAuthor.put("document", document(1));
		NbtIo.write(withoutAuthor, directory.resolve("noauthor.nbt").toFile());
		CompoundTag wideDocument = new CompoundTag();
		for (int i = 0; i < 2_000; i++) {
			wideDocument.putString("k" + i, "v");
		}
		CompoundTag wrapper = new CompoundTag();
		wrapper.put("document", wideDocument);
		wrapper.putUUID("author", AUTHOR);
		NbtIo.write(wrapper, directory.resolve("wide.nbt").toFile());
		assertTrue(Files.size(directory.resolve("wide.nbt")) < ContentLimits.MAX_INLINE_BYTES,
				"the file fits the on-disk limit, and only the document's own size trips the second check");
		ContentLibrary library = new ContentLibrary(directory);

		library.load();

		assertEquals(Set.of(), library.ids(), "an unsafe name, an oversized file, a missing "
				+ "document, a missing author and an oversized document are all dropped");
	}

	@Test
	void idsExposeEverySavedEntry() throws Exception {
		ContentLibrary library = new ContentLibrary(directory);
		Id id = new Id(ContentLibrary.NAMESPACE, "flower");
		library.save(id, document(1), AUTHOR);

		assertEquals(Set.of(id), library.ids());
		assertTrue(library.get(null).isEmpty());
	}

	@Test
	void aDocumentNeedsAnAuthor() {
		ContentLibrary library = new ContentLibrary(directory);

		assertThrows(IllegalArgumentException.class,
				() -> library.save(new Id(ContentLibrary.NAMESPACE, "flower"), document(1), null));
	}

	@Test
	void deletingAnUnknownIdIsNotAnError() throws Exception {
		ContentLibrary library = new ContentLibrary(directory);

		assertFalse(library.delete(new Id(ContentLibrary.NAMESPACE, "missing"), AUTHOR, false));
	}

	@Test
	void aMissingDocumentIsRefused() {
		ContentLibrary library = new ContentLibrary(directory);

		assertThrows(IllegalArgumentException.class,
				() -> library.save(new Id(ContentLibrary.NAMESPACE, "flower"), null, AUTHOR));
		assertThrows(IllegalArgumentException.class,
				() -> library.save(null, document(1), AUTHOR));
	}

	@Test
	void anOversizedDocumentIsRefused() {
		ContentLibrary library = new ContentLibrary(directory);
		CompoundTag fat = new CompoundTag();
		fat.putString("blob", "x".repeat(ContentLimits.MAX_INLINE_BYTES));

		assertThrows(IllegalArgumentException.class,
				() -> library.save(new Id(ContentLibrary.NAMESPACE, "flower"), fat, AUTHOR));
	}

	@Test
	void aFailedWriteLeavesNoTemporaryFileBehind() {
		ContentLibrary library = new ContentLibrary(directory, 1, java.time.Clock.systemUTC(), (tag, path) -> {
			Files.createDirectories(path.resolve("child"));
			throw new java.io.IOException("disk full");
		});

		java.io.IOException thrown = assertThrows(java.io.IOException.class,
				() -> library.save(new Id(ContentLibrary.NAMESPACE, "flower"), document(1), AUTHOR));

		assertEquals(1, thrown.getSuppressed().length, "the cleanup failure is attached, not swallowed");
		assertEquals(0, library.size());
	}

	@Test
	void deleteRespectsOwnershipUnlessForced() throws Exception {
		ContentLibrary library = new ContentLibrary(directory);
		Id id = new Id(ContentLibrary.NAMESPACE, "flower");
		library.save(id, document(1), AUTHOR);

		assertFalse(library.delete(id, OTHER, false));
		assertTrue(library.delete(id, AUTHOR, false), "the author deletes without force");
		library.save(id, document(1), AUTHOR);
		assertTrue(library.delete(id, OTHER, true));
		assertEquals(0, library.size());
	}
}
