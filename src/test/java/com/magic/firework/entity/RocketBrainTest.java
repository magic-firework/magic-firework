package com.magic.firework.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.magic.firework.TestIds;
import com.magic.firework.attribute.AttributeBag;
import com.magic.firework.attribute.Attributes;
import com.magic.firework.program.Effect;
import com.magic.firework.program.Op;
import com.magic.firework.program.Program;
import com.magic.firework.program.ProgramLookup;
import com.magic.firework.rocket.RocketSpec;
import org.junit.jupiter.api.Test;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

class RocketBrainTest {
	private static final ResourceLocation ROOT = TestIds.of("test", "root");
	private static final ResourceLocation CHILD = TestIds.of("test", "child");
	private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);

	private static Program program(ResourceLocation id, Op... ops) {
		return new Program(id, List.of(ops));
	}

	private static ProgramLookup lookup(Program... programs) {
		Map<ResourceLocation, Program> map = new HashMap<>();
		for (Program program : programs) {
			map.put(program.id(), program);
		}
		return ProgramLookup.of(map);
	}

	@Test
	void delayedChildAppearsAfterItsTick() {
		Program root = program(ROOT, new Op.Wait.Ticks(100), new Op.End());
		RocketBrain brain = RocketBrain.launch(RocketSpec.of(ROOT), root, AttributeBag.EMPTY, 1L, 0, UP);

		assertNull(brain.scheduleChild(RocketSpec.of(CHILD), 3));
		assertTrue(brain.dueChildren().isEmpty());

		for (int i = 0; i < 3; i++) {
			brain.advanceAge();
		}
		assertEquals(1, brain.dueChildren().size());
		assertTrue(brain.dueChildren().isEmpty(), "a child is handed out only once");
	}

	@Test
	void immediateChildIsHandedBackRightAway() {
		Program root = program(ROOT, new Op.Wait.Ticks(100), new Op.End());
		RocketBrain brain = RocketBrain.launch(RocketSpec.of(ROOT), root, AttributeBag.EMPTY, 1L, 0, UP);

		RocketBrain.Child child = brain.scheduleChild(RocketSpec.of(CHILD), 0);

		assertNotNull(child);
		assertEquals(brain.age(), child.atAge());
	}

	@Test
	void expiresOnlyAfterTheAfterglow() {
		Program root = program(ROOT, new Op.End());
		AttributeBag base = AttributeBag.EMPTY.withInt(Attributes.AFTERGLOW.key(), 2);
		RocketBrain brain = RocketBrain.launch(RocketSpec.of(ROOT), root, base, 1L, 0, UP);

		brain.advanceAge();
		brain.tick(lookup(root));
		assertTrue(brain.done());
		assertFalse(brain.expired(), "first finished tick is still inside the afterglow");

		brain.advanceAge();
		brain.tick(lookup(root));
		assertFalse(brain.expired());

		brain.advanceAge();
		brain.tick(lookup(root));
		assertTrue(brain.expired());
	}

	@Test
	void aRocketThatIsStillFlyingHasNotExpired() {
		Program root = program(ROOT, new Op.Wait.Ticks(50), new Op.End());
		RocketBrain brain = RocketBrain.launch(RocketSpec.of(ROOT), root, AttributeBag.EMPTY, 1L, 0, UP);

		brain.advanceAge();
		brain.tick(lookup(root));

		assertFalse(brain.expired(), "a rocket still in its program never expires");
	}

	@Test
	void saveAndLoadKeepsAgeSeedAndStack() {
		Program root = program(ROOT, new Op.Wait.Ticks(20), new Op.Burst(), new Op.End());
		RocketBrain brain = RocketBrain.launch(RocketSpec.of(ROOT), root, AttributeBag.EMPTY, 7L, 2, UP);
		brain.advanceAge();
		brain.tick(lookup(root));

		CompoundTag tag = new CompoundTag();
		brain.save(tag);
		RocketBrain restored = RocketBrain.load(tag, lookup(root));

		assertNotNull(restored);
		assertEquals(brain.age(), restored.age());
		assertEquals(brain.seed(), restored.seed());
		assertEquals(brain.depth(), restored.depth());
		assertEquals(brain.depthLimit(), restored.depthLimit());
		assertEquals(brain.bag(), restored.bag());
	}

	@Test
	void childSlotsComeFromTheLaunchingItem() {
		RocketSpec nested = new RocketSpec(CHILD,
				AttributeBag.EMPTY.withFloat(Attributes.SPEED.key(), 0.3F), List.of(RocketSpec.of(ROOT)));
		RocketSpec spec = new RocketSpec(ROOT, AttributeBag.EMPTY, List.of(nested));
		RocketBrain brain = RocketBrain.launch(spec, program(ROOT, new Op.End()), AttributeBag.EMPTY, 1L, 0, UP);

		assertEquals(nested, brain.child(0));
		assertNull(brain.child(1), "an unfilled slot is null, so the spawn is skipped");
		assertNull(brain.child(-1));
	}

	@Test
	void pendingChildrenAndTheChildTreeSurviveSaveAndLoad() {
		RocketSpec nested = RocketSpec.of(CHILD);
		RocketSpec spec = new RocketSpec(ROOT, AttributeBag.EMPTY, List.of(nested));
		Program root = program(ROOT, new Op.Wait.Ticks(100), new Op.End());
		RocketBrain brain = RocketBrain.launch(spec, root, AttributeBag.EMPTY, 3L, 0, UP);
		assertNull(brain.scheduleChild(nested, 3), "a delayed child is queued, not handed back");

		CompoundTag tag = new CompoundTag();
		brain.save(tag);
		RocketBrain restored = RocketBrain.load(tag, lookup(root));

		assertNotNull(restored);
		assertEquals(nested, restored.child(0), "a delayed child still needs its item tree after a reload");
		assertTrue(restored.dueChildren().isEmpty(), "the delay is relative to the age it was queued at");
		for (int i = 0; i < 3; i++) {
			restored.advanceAge();
		}
		assertEquals(1, restored.dueChildren().size(), "a reload no longer loses a queued child");
	}

	@Test
	void aCollisionSpendsTheWaitingTime() {
		Program root = program(ROOT, new Op.Wait.Ticks(50), new Op.Burst(), new Op.End());
		RocketBrain brain = RocketBrain.launch(RocketSpec.of(ROOT), root, AttributeBag.EMPTY, 1L, 0, UP);
		ProgramLookup lookup = lookup(root);

		brain.advanceAge();
		assertTrue(brain.tick(lookup).effects().isEmpty(), "50 ticks of flight time is a long wait");

		brain.setCollided(true);
		brain.advanceAge();
		List<Effect> effects = brain.tick(lookup).effects();

		assertEquals(1, effects.stream().filter(effect -> effect instanceof Effect.Burst).count(),
				"hitting a block ends the flight, so the burst happens on the spot");
	}

	@Test
	void aClientViewRunsNoProgramButKeepsItsProfileAndHeading() {
		RocketBrain brain = RocketBrain.clientView(ROOT, AttributeBag.EMPTY, 5L, 7,
				new Vec3(0.0, 0.0, 0.0));

		assertTrue(brain.initialized(), "a client view counts as initialised");
		assertEquals(ROOT, brain.profileId());
		assertEquals(UP, brain.lookDirection(), "a zero heading falls back to straight up");
		assertTrue(brain.nextChildSeed() != brain.nextChildSeed(), "each child seed is drawn once");

		brain.acceptClientView(AttributeBag.EMPTY, 9L, 3);

		assertEquals(9L, brain.seed());
		assertEquals(3, brain.age());
	}

	@Test
	void anEmptyBrainWritesNoProfile() {
		CompoundTag tag = new CompoundTag();

		RocketBrain.empty().save(tag);

		assertFalse(tag.contains("Profile"), "nothing is known before a launch");
	}

	@Test
	void aRocketWithoutSavedStateStartsFromTheInstalledProgram() {
		Program root = program(ROOT, new Op.Burst(), new Op.End());
		CompoundTag tag = new CompoundTag();
		tag.putString("Profile", ROOT.toString());

		RocketBrain restored = RocketBrain.load(tag, lookup(root));

		assertNotNull(restored);
		assertEquals(0, restored.age());
		assertTrue(restored.initialized());
	}

	@Test
	void anUnreadableChildOrPendingEntryIsDroppedOnLoad() {
		RocketSpec nested = RocketSpec.of(CHILD);
		RocketBrain brain = RocketBrain.launch(new RocketSpec(ROOT, AttributeBag.EMPTY, List.of(nested)),
				program(ROOT, new Op.Wait.Ticks(100), new Op.End()), AttributeBag.EMPTY, 1L, 0, UP);
		assertNull(brain.scheduleChild(nested, 4));
		CompoundTag tag = new CompoundTag();
		brain.save(tag);
		tag.getList("Children", CompoundTag.TAG_COMPOUND).add(new CompoundTag());
		tag.getList("Pending", CompoundTag.TAG_COMPOUND).add(new CompoundTag());

		RocketBrain restored = RocketBrain.load(tag, lookup());

		assertNotNull(restored);
		assertEquals(nested, restored.child(0), "the readable child survives");
		assertNull(restored.child(1), "the unreadable one is dropped");
		assertTrue(restored.dueChildren().isEmpty());
	}

	@Test
	void aChildWithoutASpecDoesNotLoad() {
		assertNull(RocketBrain.Child.load(new CompoundTag()));
	}

	@Test
	void everyChildThatIsDueIsHandedOutTogether() {
		Program root = program(ROOT, new Op.Wait.Ticks(100), new Op.End());
		RocketBrain brain = RocketBrain.launch(RocketSpec.of(ROOT), root, AttributeBag.EMPTY, 1L, 0, UP);
		assertNull(brain.scheduleChild(RocketSpec.of(CHILD), 1));
		assertNull(brain.scheduleChild(RocketSpec.of(CHILD), 1));
		brain.advanceAge();

		assertEquals(2, brain.dueChildren().size());
	}

	@Test
	void anEmptyBrainDoesNotAgeAndDoesNotLoad() {
		RocketBrain empty = RocketBrain.empty();

		empty.advanceAge();

		assertEquals(0, empty.age());
		assertNull(RocketBrain.load(new CompoundTag(), lookup()), "no profile and no state is not a rocket");
		CompoundTag unparseable = new CompoundTag();
		unparseable.putString("Profile", "not a valid id");
		assertNull(RocketBrain.load(unparseable, lookup()), "an id that cannot parse is no profile either");
	}

	@Test
	void aMissingHeadingFallsBackToUp() {
		RocketBrain brain = RocketBrain.launch(RocketSpec.of(ROOT), program(ROOT, new Op.End()),
				AttributeBag.EMPTY, 1L, 0, null);

		assertEquals(UP, brain.lookDirection());
	}

	@Test
	void missingProfileWithoutSavedStateIsOrphaned() {
		CompoundTag tag = new CompoundTag();
		tag.putString("Profile", "test:missing");

		assertNull(RocketBrain.load(tag, lookup()));
	}
}
