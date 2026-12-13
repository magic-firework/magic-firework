package com.magic.firework.program;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.magic.firework.TestIds;
import com.magic.firework.attribute.AttributeBag;
import com.magic.firework.attribute.Attributes;
import com.magic.firework.config.FireworkLimits;
import org.junit.jupiter.api.Test;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

class InterpreterTest {
	private static final ResourceLocation ROOT = TestIds.of("test", "root");
	private static final ResourceLocation CHILD = TestIds.of("test", "child");

	private static Program program(ResourceLocation id, Op... ops) {
		return new Program(id, List.of(ops));
	}

	private static ProgramLookup lookup(Program... programs) {
		Map<ResourceLocation, Program> map = new java.util.HashMap<>();
		for (Program program : programs) {
			map.put(program.id(), program);
		}
		return ProgramLookup.of(map);
	}

	private static List<Effect> tick(ProgramState state, ProgramLookup lookup) {
		state.tickAge();
		return Interpreter.tick(state, new InterpreterContext(lookup, new Vec3(0.0, 1.0, 0.0))).effects();
	}

	@Test
	void waitSpendsExactlyItsTicks() {
		Program root = program(ROOT, new Op.Burst(), new Op.Wait.Ticks(5), new Op.Burst(), new Op.End());
		ProgramState state = ProgramState.start(root, AttributeBag.EMPTY, 1L, 0);
		ProgramLookup lookup = lookup(root);

		List<Integer> burstAges = new ArrayList<>();
		for (int age = 1; age <= 12; age++) {
			List<Effect> effects = tick(state, lookup);
			if (effects.stream().anyMatch(effect -> effect instanceof Effect.Burst)) {
				burstAges.add(state.age());
			}
		}

		assertEquals(List.of(1, 6), burstAges, "the first burst is immediate, the second 5 ticks later");
		assertTrue(state.done());
	}

	@Test
	void aFlightTimeWaitReadsTheAttribute() {
		Program root = program(ROOT, new Op.Wait.Flight(), new Op.Burst(), new Op.End());
		ProgramLookup lookup = lookup(root);

		assertEquals(List.of(6), burstAges(root, lookup, 5), "age 1 + 5 ticks of flight time");
		assertEquals(List.of(10), burstAges(root, lookup, 9),
				"the same program bursts later when the player raises the flight time");
	}

	/** Runs the program with {@code flight.ticks = flight} and returns the ages it burst at. */
	private static List<Integer> burstAges(Program root, ProgramLookup lookup, int flight) {
		AttributeBag base = AttributeBag.EMPTY.withInt(Attributes.FLIGHT_TICKS.key(), flight);
		ProgramState state = ProgramState.start(root, base, 1L, 0);
		List<Integer> ages = new ArrayList<>();
		for (int i = 0; i < 20 && !state.done(); i++) {
			List<Effect> effects = tick(state, lookup);
			if (effects.stream().anyMatch(effect -> effect instanceof Effect.Burst)) {
				ages.add(state.age());
			}
		}
		return ages;
	}

	@Test
	void aWaitLetsTheRestOfTheProgramRunOnItsTick() {
		Program root = program(ROOT, new Op.Wait.Ticks(3), new Op.Burst(), new Op.Light(20), new Op.End());
		ProgramState state = ProgramState.start(root, AttributeBag.EMPTY, 1L, 0);
		ProgramLookup lookup = lookup(root);

		List<List<Effect>> perTick = new ArrayList<>();
		for (int age = 1; age <= 6; age++) {
			perTick.add(tick(state, lookup));
		}

		assertTrue(perTick.get(0).isEmpty() && perTick.get(1).isEmpty() && perTick.get(2).isEmpty(),
				"nothing runs while the wait is spending time");
		assertEquals(2, perTick.get(3).size(), "burst and light run together once the wait is over");
	}

	@Test
	void callRunsNestedProgramThenReturns() {
		Program child = program(CHILD, new Op.Burst(), new Op.End());
		Program root = program(ROOT, new Op.Call(CHILD), new Op.Burst(), new Op.End());
		ProgramState state = ProgramState.start(root, AttributeBag.EMPTY, 1L, 0);

		List<Effect> effects = tick(state, lookup(root, child));

		assertEquals(2, effects.stream().filter(effect -> effect instanceof Effect.Burst).count());
		assertTrue(state.done());
	}

	@Test
	void selfCallIsRefused() {
		Program root = program(ROOT, new Op.Call(ROOT), new Op.End());
		ProgramState state = ProgramState.start(root, AttributeBag.EMPTY, 1L, 0);

		tick(state, lookup(root));

		// If the cycle were accepted the stack would grow without bound; instead the
		// push is dropped and the program still terminates on the same tick.
		assertTrue(state.done());
		assertEquals(0, state.stackSize());
	}

	private static List<SpawnTarget> copies(ResourceLocation profile, int count) {
		List<SpawnTarget> targets = new ArrayList<>(count);
		for (int i = 0; i < count; i++) {
			targets.add(SpawnTarget.of(profile));
		}
		return targets;
	}

	@Test
	void spawnRespectsTheConfigChildLimit() {
		Program child = program(CHILD, new Op.End());
		Program root = program(ROOT, new Op.Spawn(copies(CHILD, FireworkLimits.maxChildren() + 8), 0), new Op.End());
		ProgramState state = ProgramState.start(root, AttributeBag.EMPTY, 1L, 0);

		List<Effect> effects = tick(state, lookup(root, child));

		assertEquals(FireworkLimits.maxChildren(),
				effects.stream().filter(effect -> effect instanceof Effect.SpawnChild).count());
		assertEquals(FireworkLimits.maxChildren(), state.childCount());
	}

	@Test
	void spawnKeepsSlotTargetsInOrder() {
		Program root = program(ROOT,
				new Op.Spawn(List.of(SpawnTarget.slot(2), SpawnTarget.slot(0)), 5),
				new Op.End());
		ProgramState state = ProgramState.start(root, AttributeBag.EMPTY, 1L, 0);

		List<Effect> effects = tick(state, lookup(root));

		assertEquals(List.of(new Effect.SpawnChild(SpawnTarget.slot(2), 5),
				new Effect.SpawnChild(SpawnTarget.slot(0), 5)), effects);
	}

	@Test
	void thePerTickOpBudgetStopsALongProgram() {
		List<Op> ops = new ArrayList<>();
		for (int i = 0; i < FireworkLimits.MAX_OPS_PER_TICK + 44; i++) {
			ops.add(new Op.Burst());
		}
		ops.add(new Op.End());
		Program root = new Program(ROOT, List.copyOf(ops));
		ProgramState state = ProgramState.start(root, AttributeBag.EMPTY, 1L, 0);

		Effect.TickResult result = Interpreter.tick(state,
				new InterpreterContext(lookup(root), new Vec3(0.0, 1.0, 0.0)));

		assertEquals(FireworkLimits.MAX_OPS_PER_TICK, result.effects().size(),
				"one tick runs at most the op budget and the rest waits for the next tick");
		assertFalse(result.finished());
	}

	@Test
	void launchUsesAttributeDirectionWhenPresent() {
		Program root = program(ROOT,
				new Op.Launch(0.2F),
				new Op.End());
		// The op says up; the item says "90° to the right of whoever launched me".
		AttributeBag base = AttributeBag.EMPTY
				.withFloat(Attributes.DIRECTION_YAW.key(), 90.0F)
				.withFloat(Attributes.DIRECTION_PITCH.key(), 90.0F);
		ProgramState state = ProgramState.start(root, base, 1L, 0);

		List<Effect> effects = tick(state, lookup(root));
		Effect.SetVelocity velocity = (Effect.SetVelocity) effects.get(0);

		assertEquals(-0.2, velocity.velocity().x, 1.0E-6, "the attribute direction wins over the op");
		assertEquals(0.0, velocity.velocity().y, 1.0E-6);
	}

	@Test
	void relativeDirectionIsMeasuredFromTheLaunchersForward() {
		Program root = program(ROOT,
				new Op.Launch(1.0F),
				new Op.End());
		ProgramLookup lookup = lookup(root);
		Vec3 facing = new Vec3(0.0, 0.0, 1.0);

		// Horizontal 0° is dead ahead; 90° is the launcher's right, which is -X when facing +Z.
		Vec3 ahead = relativeVelocity(root, lookup, 0.0F, 90.0F, facing);
		assertEquals(0.0, ahead.x, 1.0E-6);
		assertEquals(0.0, ahead.y, 1.0E-6);
		assertEquals(1.0, ahead.z, 1.0E-6);

		Vec3 right = relativeVelocity(root, lookup, 90.0F, 90.0F, facing);
		assertEquals(-1.0, right.x, 1.0E-6);
		assertEquals(0.0, right.z, 1.0E-6);

		// Vertical 0° points up no matter the heading.
		Vec3 up = relativeVelocity(root, lookup, 123.0F, 0.0F, facing);
		assertEquals(0.0, up.x, 1.0E-6);
		assertEquals(1.0, up.y, 1.0E-6);
		assertEquals(0.0, up.z, 1.0E-6);
	}

	private static Vec3 relativeVelocity(Program root, ProgramLookup lookup, float yaw, float pitch, Vec3 facing) {
		AttributeBag base = AttributeBag.EMPTY
				.withFloat(Attributes.DIRECTION_YAW.key(), yaw)
				.withFloat(Attributes.DIRECTION_PITCH.key(), pitch);
		ProgramState state = ProgramState.start(root, base, 1L, 0);
		state.tickAge();
		List<Effect> effects = Interpreter.tick(state, new InterpreterContext(lookup, facing)).effects();
		return ((Effect.SetVelocity) effects.get(0)).velocity();
	}

	@Test
	void launchUsesAttributeSpeedWhenPresent() {
		Program root = program(ROOT,
				new Op.Launch(0.2F),
				new Op.End());
		AttributeBag base = AttributeBag.EMPTY.withFloat(Attributes.SPEED.key(), 0.7F);
		ProgramState state = ProgramState.start(root, base, 1L, 0);

		Effect.SetVelocity velocity = (Effect.SetVelocity) tick(state, lookup(root)).get(0);

		assertEquals(0.7, velocity.velocity().y, 1.0E-6);
	}

	@Test
	void launchUsesOpSpeedWhenAttributeIsAbsent() {
		Program root = program(ROOT,
				new Op.Launch(0.2F),
				new Op.End());
		ProgramState state = ProgramState.start(root, AttributeBag.EMPTY, 1L, 0);

		Effect.SetVelocity velocity = (Effect.SetVelocity) tick(state, lookup(root)).get(0);

		assertEquals(0.2, velocity.velocity().y, 1.0E-6);
	}

	@Test
	void secondLaunchKeepsItsOwnSpeedWhenNoOverride() {
		Program root = program(ROOT,
				new Op.Launch(0.2F),
				new Op.Launch(0.5F),
				new Op.End());
		ProgramState state = ProgramState.start(root, AttributeBag.EMPTY, 1L, 0);

		List<Effect> effects = tick(state, lookup(root));

		assertEquals(0.2, ((Effect.SetVelocity) effects.get(0)).velocity().y, 1.0E-6);
		assertEquals(0.5, ((Effect.SetVelocity) effects.get(1)).velocity().y, 1.0E-6);
	}

	@Test
	void attributeSpeedOverridesEveryLaunch() {
		Program root = program(ROOT,
				new Op.Launch(0.2F),
				new Op.Launch(0.5F),
				new Op.End());
		AttributeBag base = AttributeBag.EMPTY.withFloat(Attributes.SPEED.key(), 0.7F);
		ProgramState state = ProgramState.start(root, base, 1L, 0);

		List<Effect> effects = tick(state, lookup(root));

		assertEquals(0.7, ((Effect.SetVelocity) effects.get(0)).velocity().y, 1.0E-6);
		assertEquals(0.7, ((Effect.SetVelocity) effects.get(1)).velocity().y, 1.0E-6);
	}

	@Test
	void soundUsesAttributeOverrides() {
		Program root = program(ROOT,
				new Op.Sound(ResourceLocation.tryParse("minecraft:entity.firework_rocket.blast"), 1.0F, 1.0F),
				new Op.End());
		AttributeBag base = AttributeBag.EMPTY
				.withString(Attributes.SOUND_ID, "minecraft:block.note_block.bell")
				.withFloat(Attributes.SOUND_VOLUME.key(), 2.0F)
				.withFloat(Attributes.SOUND_PITCH.key(), 0.5F);
		ProgramState state = ProgramState.start(root, base, 1L, 0);

		Effect.PlaySound sound = (Effect.PlaySound) tick(state, lookup(root)).get(0);

		assertEquals("minecraft:block.note_block.bell", sound.id().toString());
		assertEquals(2.0F, sound.volume(), 1.0E-6);
		assertEquals(0.5F, sound.pitch(), 1.0E-6);
	}

	@Test
	void lightUsesAttributeTicks() {
		Program root = program(ROOT, new Op.Light(20), new Op.End());
		AttributeBag base = AttributeBag.EMPTY.withInt(Attributes.LIGHT_TICKS.key(), 65);
		ProgramState state = ProgramState.start(root, base, 1L, 0);

		Effect.Light light = (Effect.Light) tick(state, lookup(root)).get(0);

		assertEquals(65, light.ticks());
	}

	@Test
	void consecutiveWaitsAccumulateIndependently() {
		Program root = program(ROOT, new Op.Burst(), new Op.Wait.Ticks(8), new Op.Burst(), new Op.End());
		ProgramState state = ProgramState.start(root, AttributeBag.EMPTY, 1L, 0);
		ProgramLookup lookup = lookup(root);

		List<Integer> burstAges = new ArrayList<>();
		for (int age = 1; age <= 20; age++) {
			List<Effect> effects = tick(state, lookup);
			if (effects.stream().anyMatch(effect -> effect instanceof Effect.Burst)) {
				burstAges.add(state.age());
			}
		}

		assertEquals(List.of(1, 9), burstAges, "a wait never shifts the ops before it");
	}

	@Test
	void callAndWaitAnchorToTheCalleesFrame() {
		Program child = program(CHILD, new Op.Wait.Ticks(4), new Op.Burst(), new Op.End());
		Program root = program(ROOT, new Op.Wait.Ticks(5), new Op.Call(CHILD), new Op.End());
		ProgramState state = ProgramState.start(root, AttributeBag.EMPTY, 1L, 0);
		ProgramLookup lookup = lookup(root, child);

		List<Integer> burstAges = new ArrayList<>();
		for (int age = 1; age <= 15; age++) {
			List<Effect> effects = tick(state, lookup);
			if (effects.stream().anyMatch(effect -> effect instanceof Effect.Burst)) {
				burstAges.add(state.age());
			}
		}

		assertEquals(List.of(10), burstAges, "5 + 4: a wait inside a call starts when the frame is pushed");
	}

	@Test
	void programWithoutFramesIsDone() {
		ProgramState state = ProgramState.empty();
		Effect.TickResult result = Interpreter.tick(state, new InterpreterContext(lookup(), new Vec3(0.0, 1.0, 0.0)));

		assertTrue(result.finished());
		assertTrue(result.effects().isEmpty());
		assertFalse(state.initialized());
	}

	@Test
	void savesAndResumesMidWait() {
		Program root = program(ROOT, new Op.Wait.Ticks(6), new Op.Burst(), new Op.End());
		ProgramState state = ProgramState.start(root, AttributeBag.EMPTY, 7L, 2);
		ProgramLookup lookup = lookup(root);
		for (int i = 0; i < 3; i++) {
			tick(state, lookup);
		}

		ProgramState resumed = ProgramState.load(state.save(), lookup, AttributeBag.EMPTY);

		assertEquals(3, resumed.age());
		assertEquals(7L, resumed.seed());
		assertEquals(2, resumed.depth());
		assertEquals(1, resumed.stackSize());

		List<Integer> burstAges = new ArrayList<>();
		for (int i = 0; i < 6; i++) {
			List<Effect> effects = tick(resumed, lookup);
			if (effects.stream().anyMatch(effect -> effect instanceof Effect.Burst)) {
				burstAges.add(resumed.age());
			}
		}
		assertEquals(List.of(7), burstAges, "the wait resumes at its absolute age, losing no tick");
	}

	/**
	 * A split child starts with no attribute override at all, so its own profile decides the
	 * direction even when the parent flies sideways. The split path must not inject
	 * {@code flight.direction.*}: launch lets attributes win over the op, so any injected vector
	 * silently replaces the child's own direction.
	 */
	@Test
	void spawnedChildKeepsItsOwnDirectionAttributes() {
		Program child = program(CHILD, new Op.Launch(0.2F),
				new Op.End());
		ProgramState state = ProgramState.start(child, AttributeBag.EMPTY, 1L, 1);
		ProgramLookup lookup = lookup(child);

		state.tickAge();
		// The parent is moving sideways; the child must ignore that and go straight up.
		List<Effect> effects = Interpreter.tick(state,
				new InterpreterContext(lookup, new Vec3(1.0, 0.0, 0.0))).effects();

		Effect.SetVelocity velocity = (Effect.SetVelocity) effects.get(0);
		assertEquals(0.0, velocity.velocity().x, 1.0E-6);
		assertEquals(0.2, velocity.velocity().y, 1.0E-6);
		assertEquals(0.0, velocity.velocity().z, 1.0E-6);
	}
}
