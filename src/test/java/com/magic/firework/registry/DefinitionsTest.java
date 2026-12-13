package com.magic.firework.registry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;

import com.magic.firework.TestIds;
import com.magic.firework.attribute.AttributeBag;
import com.magic.firework.content.FireworkProfile;
import com.magic.firework.program.Program;
import org.junit.jupiter.api.Test;

import net.minecraft.resources.ResourceLocation;

/** The installed-profile view: a null map is empty, and both lookups answer null for a miss. */
class DefinitionsTest {
	private static final ResourceLocation ID = TestIds.of("magic-firework", "ring");

	@Test
	void aNullMapIsAnEmptyView() {
		Definitions definitions = new Definitions(null);

		assertTrue(definitions.ids().isEmpty());
		assertEquals(0, definitions.size());
	}

	@Test
	void theEmptyViewHasNoProfiles() {
		assertEquals(0, Definitions.empty().size());
		assertNull(Definitions.empty().get(ID));
	}

	@Test
	void idsAndSizeComeFromTheMap() {
		Definitions definitions = new Definitions(Map.of(ID, profile()));

		assertEquals(Set.of(ID), definitions.ids());
		assertEquals(1, definitions.size());
		assertEquals(ID, definitions.get(ID).id());
	}

	@Test
	void aNullIdAnswersNull() {
		Definitions definitions = new Definitions(Map.of(ID, profile()));

		assertNull(definitions.get(null));
		assertNull(definitions.program(null));
	}

	@Test
	void aMissingProfileAnswersNull() {
		Definitions definitions = Definitions.empty();

		assertNull(definitions.program(ID));
	}

	@Test
	void anInstalledProfileAnswersItsProgram() {
		Program program = new Program(ID, List.of());

		assertEquals(program, new Definitions(Map.of(ID, profile(program))).program(ID));
	}

	private static FireworkProfile profile() {
		return profile(new Program(ID, List.of()));
	}

	private static FireworkProfile profile(Program program) {
		return new FireworkProfile(ID, program, AttributeBag.EMPTY);
	}
}
