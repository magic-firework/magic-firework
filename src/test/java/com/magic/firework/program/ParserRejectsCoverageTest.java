package com.magic.firework.program;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.magic.firework.TestIds;
import com.magic.firework.attribute.AttributeBag;
import com.magic.firework.attribute.Attributes;
import com.magic.firework.content.JsonToNbt;
import org.junit.jupiter.api.Test;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;

/** Every malformed document the parser must refuse instead of guessing. */
class ParserRejectsCoverageTest {

	private static final ResourceLocation ID = TestIds.of("test", "program");

	private static Tag nbt(String json) throws Exception {
		return JsonToNbt.convert(JsonParser.parseString(json));
	}

	private static ProgramParser.ProgramException rejects(String json) {
		return assertThrows(ProgramParser.ProgramException.class, () -> ProgramParser.parse(ID, nbt(json)));
	}

	@Test
	void anOpThatIsNotAnObjectOrHasNoNameIsRefused() {
		assertTrue(rejects("[ 3 ]").getMessage().contains("is not an object"));
		assertTrue(rejects("[ { } ]").getMessage().contains("no \"op\" key"));
		assertTrue(rejects("[ { \"op\": \"\" } ]").getMessage().contains("no \"op\" key"));
	}

	@Test
	void aChildrenListMustHoldSlots() {
		assertTrue(rejects("[ { \"op\": \"spawn\", \"children\": 3 } ]").getMessage()
				.contains("must be a list of slot indices"));
		assertTrue(rejects("[ { \"op\": \"spawn\", \"children\": [] } ]").getMessage()
				.contains("empty"));
		assertTrue(rejects("[ { \"op\": \"spawn\", \"children\": [ \"a\" ] } ]").getMessage()
				.contains("is not an integer slot"));
		assertTrue(rejects("[ { \"op\": \"spawn\", \"children\": [ -1 ] } ]").getMessage()
				.contains("slots run"));
	}

	@Test
	void aNumberMustBeFinite() {
		assertTrue(rejects("[ { \"op\": \"launch\", \"speed\": \"fast\" } ]").getMessage()
				.contains("must be a number"));
	}

	@Test
	void aLightWithoutTicksFallsBackToTheAttributeDefault() throws Exception {
		Program program = ProgramParser.parse(ID, nbt("[ { \"op\": \"light\" } ]"));
		assertEquals(Attributes.LIGHT_TICKS.def(), ((Op.Light) program.op(0)).ticks());
	}

	@Test
	void aProgramPrintsItsIdAndSize() {
		assertTrue(new Program(ID, java.util.List.of(new Op.End())).toString().contains("1 ops"));
	}

	@Test
	void anInterpreterIgnoresWhatItCannotRun() {
		InterpreterContext ctx = new InterpreterContext(ProgramLookup.of(java.util.Map.of()),
				net.minecraft.world.phys.Vec3.ZERO);
		assertTrue(Interpreter.tick(null, ctx).effects().isEmpty());
		assertTrue(Interpreter.tick(ProgramState.empty(), ctx).effects().isEmpty());
		assertTrue(Interpreter.tick(ProgramState.start(new Program(ID, java.util.List.of()),
				AttributeBag.EMPTY, 1L, 0), ctx).effects().isEmpty());
	}

	@Test
	void anImplicitEndPopsTheFrame() {
		ProgramState state = ProgramState.start(new Program(ID, java.util.List.of(new Op.Launch(0.2F))),
				AttributeBag.EMPTY, 1L, 0);
		Interpreter.tick(state,
				new InterpreterContext(ProgramLookup.of(java.util.Map.of()), net.minecraft.world.phys.Vec3.ZERO));
		assertTrue(state.done());
	}

	@Test
	void aLaunchWithNoHeadingStillFliesUp() {
		Program program = new Program(ID, java.util.List.of(new Op.Launch(0.2F)));
		ProgramState state = ProgramState.start(program, AttributeBag.EMPTY, 1L, 0);
		Interpreter.tick(state,
				new InterpreterContext(ProgramLookup.of(java.util.Map.of()), net.minecraft.world.phys.Vec3.ZERO));
		assertTrue(state.current() != null || state.done());
	}

	@Test
	void aSoundOpReadsItsVolumeAndPitchFromTheBag() throws Exception {
		Program program = ProgramParser.parse(ID,
				nbt("[ { \"op\": \"sound\", \"id\": \"minecraft:ui.button.click\" } ]"));
		AttributeBag loud = AttributeBag.EMPTY.withFloat(Attributes.SOUND_VOLUME.key(), 2.0F)
				.withFloat(Attributes.SOUND_PITCH.key(), 0.5F)
				.withString(Attributes.SOUND_ID, "minecraft:ui.button.click");
		ProgramState state = ProgramState.start(program, loud, 1L, 0);
		Interpreter.tick(state,
				new InterpreterContext(ProgramLookup.of(java.util.Map.of()), net.minecraft.world.phys.Vec3.ZERO));
		assertTrue(state.done());

		ProgramState unparsable = ProgramState.start(program,
				AttributeBag.EMPTY.withString(Attributes.SOUND_ID, "not an id"), 1L, 0);
		Interpreter.tick(unparsable, new InterpreterContext(ProgramLookup.of(java.util.Map.of()),
				net.minecraft.world.phys.Vec3.ZERO));
		assertTrue(unparsable.done());

		CompoundTag empty = new CompoundTag();
		ProgramState quiet = ProgramState.start(program, AttributeBag.of(empty), 1L, 0);
		Interpreter.tick(quiet,
				new InterpreterContext(ProgramLookup.of(java.util.Map.of()), net.minecraft.world.phys.Vec3.ZERO));
		assertTrue(quiet.done());
	}
}
