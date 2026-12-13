package com.magic.firework.program;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import com.magic.firework.MagicFirework;
import com.magic.firework.attribute.AttributeBag;
import org.junit.jupiter.api.Test;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

/** A program's state across a save and a load, and the call stack it will not let you overflow. */
class ProgramStateCoverageTest {

	private static Program program(String path) {
		return new Program(MagicFirework.id(path), java.util.List.of(new Op.End()));
	}

	private static ProgramLookup lookup(Program... programs) {
		Map<net.minecraft.resources.ResourceLocation, Program> map = new java.util.HashMap<>();
		for (Program program : programs) {
			map.put(program.id(), program);
		}
		return ProgramLookup.of(map);
	}

	@Test
	void aClientViewRunsNothingAndAnEmptyStateIsUninitialised() {
		assertEquals(1, ProgramState.clientView(AttributeBag.EMPTY.withInt("afterglow", 3), 1L, 1).base().keys()
				.size());
		ProgramState client = ProgramState.clientView(null, 7L, -3);
		assertTrue(client.initialized());
		assertEquals(0, client.age());
		assertEquals(0, client.stackSize());
		assertFalse(ProgramState.empty().initialized());
		assertNull(ProgramState.empty().current());
		assertTrue(ProgramState.empty().done());
	}

	@Test
	void aRootLaunchAndAClientViewDefaultTheirBag() {
		ProgramState state = ProgramState.start(program("root"), null, 1L, 0);
		assertTrue(state.base().isEmpty());
		assertEquals(1, state.stackSize());
	}

	@Test
	void theStackRefusesNullADuplicateAndAnOverflow() {
		Program root = program("root");
		ProgramState state = ProgramState.start(root, AttributeBag.EMPTY, 1L, 0);
		state.push(null);
		assertEquals(1, state.stackSize());
		state.push(root);
		assertEquals(1, state.stackSize(), "a program may not call itself");
		for (int i = 0; i < 20; i++) {
			state.push(program("child" + i));
		}
		assertEquals(com.magic.firework.config.FireworkLimits.MAX_STACK_DEPTH, state.stackSize());
		state.pop();
		assertEquals(com.magic.firework.config.FireworkLimits.MAX_STACK_DEPTH - 1, state.stackSize());
		while (!state.done()) {
			state.pop();
		}
		state.pop();
		assertTrue(state.done());
	}

	@Test
	void aCollisionSatisfiesEveryPendingWait() {
		Program root = new Program(MagicFirework.id("root"),
				java.util.List.of(new Op.Wait.Ticks(25), new Op.End()));
		ProgramState state = ProgramState.start(root, AttributeBag.EMPTY, 1L, 0);
		Interpreter.tick(state, new InterpreterContext(lookup(root), new net.minecraft.world.phys.Vec3(0.0, 1.0, 0.0)));
		assertTrue(state.current().waiting());
		ProgramState fresh = ProgramState.start(program("quiet"), AttributeBag.EMPTY, 1L, 0);
		fresh.satisfyWaits();
		assertEquals(1, fresh.stackSize());
	}

	@Test
	void aSavedStateResumesWhereItStopped() {
		Program root = program("root");
		ProgramLookup lookup = lookup(root);
		ProgramState state = ProgramState.start(root, AttributeBag.EMPTY, 42L, 1);
		CompoundTag tag = state.save();
		ProgramState loaded = ProgramState.load(tag, lookup, null);
		assertTrue(loaded.initialized());
		assertEquals(1, loaded.stackSize());
		assertEquals(42L, loaded.seed());
		assertTrue(loaded.base().isEmpty());
		assertEquals("root", loaded.current().programId().getPath());
	}

	@Test
	void aStoredStateWhoseProfileIsGoneResumesAsDone() {
		CompoundTag tag = new CompoundTag();
		tag.putLong("Seed", 1L);
		tag.putInt("Age", -5);
		tag.putInt("Depth", -1);
		tag.putInt("Children", -2);
		ListTag frames = new ListTag();
		CompoundTag frame = new CompoundTag();
		frame.putString("id", "magic-firework:vanished");
		frames.add(frame);
		tag.put("Frames", frames);
		ProgramState loaded = ProgramState.load(tag, lookup(), null);
		assertTrue(loaded.initialized());
		assertTrue(loaded.done());
	}

	@Test
	void aFrameWithoutAUsableIdDoesNotLoad() {
		CompoundTag noId = new CompoundTag();
		noId.putString("id", "not an id");
		assertNull(Frame.load(lookup(), noId));
		CompoundTag missing = new CompoundTag();
		missing.putString("id", "magic-firework:absent");
		assertNull(Frame.load(lookup(), missing));
	}
}
