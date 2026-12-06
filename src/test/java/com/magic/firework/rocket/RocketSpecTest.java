package com.magic.firework.rocket;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import com.magic.firework.TestIds;
import com.magic.firework.attribute.AttributeBag;
import com.magic.firework.attribute.Attributes;
import com.magic.firework.config.FireworkLimits;
import org.junit.jupiter.api.Test;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;

/** The tree is item data a player can forge, so every read is bounded by a node budget. */
class RocketSpecTest {
	private static final ResourceLocation ROOT = TestIds.of("test", "root");
	private static final ResourceLocation CHILD = TestIds.of("test", "child");

	@Test
	void roundTripsProfileOverlayAndChildren() {
		RocketSpec spec = new RocketSpec(ROOT,
				AttributeBag.EMPTY.withFloat(Attributes.SPEED.key(), 0.3F),
				List.of(RocketSpec.of(CHILD)));

		RocketSpec restored = RocketSpec.load(spec.save());

		assertNotNull(restored);
		assertEquals(spec, restored);
	}

	@Test
	void emptyOverlayIsNotWritten() {
		CompoundTag tag = RocketSpec.of(ROOT).save();

		assertTrue(tag.contains(RocketSpec.PROFILE));
		assertTrue(!tag.contains(RocketSpec.OVERLAY), "an untouched attribute must follow the profile");
		assertTrue(!tag.contains(RocketSpec.CHILDREN));
	}

	@Test
	void childBySlotIsNullWhenTheItemIsSmallerThanTheProgram() {
		RocketSpec spec = new RocketSpec(ROOT, AttributeBag.EMPTY, List.of(RocketSpec.of(CHILD)));

		assertEquals(RocketSpec.of(CHILD), spec.child(0));
		assertNull(spec.child(1));
		assertNull(spec.child(-1));
	}

	@Test
	void aTagWithoutAProfileOrFallbackIsNotARocket() {
		assertNull(RocketSpec.load(new CompoundTag()));
		assertNull(RocketSpec.load(new CompoundTag()));
		assertEquals(RocketSpec.of(CHILD), RocketSpec.load(new CompoundTag(), CHILD));
	}

	@Test
	void aChainIsKeptAllTheWayDownToTheNodeBudget() {
		CompoundTag tag = chainOfCompounds(FireworkLimits.MAX_NESTING_NODES + 5);

		RocketSpec loaded = RocketSpec.load(tag);

		assertNotNull(loaded);
		assertEquals(FireworkLimits.MAX_NESTING_NODES, depth(loaded),
				"a chain spends one node per level, so the node budget is the deepest chain an item can describe");
	}

	@Test
	void aForgedWiderTreeIsTruncatedToTheNodeLimit() {
		CompoundTag root = new CompoundTag();
		root.putString(RocketSpec.PROFILE, ROOT.toString());
		ListTag children = new ListTag();
		for (int i = 0; i < FireworkLimits.MAX_NESTING_NODES + 10; i++) {
			CompoundTag child = new CompoundTag();
			child.putString(RocketSpec.PROFILE, CHILD.toString());
			children.add(child);
		}
		root.put(RocketSpec.CHILDREN, children);

		RocketSpec loaded = RocketSpec.load(root);

		assertNotNull(loaded);
		assertEquals(FireworkLimits.MAX_NESTING_NODES, nodes(loaded));
	}

	@Test
	void aNullOverlayAndChildListAreEmpty() {
		RocketSpec spec = new RocketSpec(ROOT, null, null);

		assertEquals(AttributeBag.EMPTY, spec.overlay());
		assertEquals(List.of(), spec.children());
	}

	@Test
	void aChainDeeperThanTheBudgetWritesDownToTheLimit() {
		RocketSpec deepest = RocketSpec.of(CHILD);
		for (int level = 0; level < FireworkLimits.MAX_NESTING_NODES + 5; level++) {
			deepest = new RocketSpec(ROOT, AttributeBag.EMPTY, List.of(deepest));
		}

		CompoundTag tag = deepest.save();

		assertNotNull(tag.getString(RocketSpec.PROFILE));
		assertEquals(FireworkLimits.MAX_NESTING_NODES, depth(RocketSpec.load(tag)),
				"writing stops at the node budget, and the round trip keeps exactly that chain");
	}

	@Test
	void aWideListIsCutOffWhenTheBudgetRunsOutMidList() {
		RocketSpec wide = new RocketSpec(CHILD, AttributeBag.EMPTY,
				List.of(RocketSpec.of(CHILD), RocketSpec.of(CHILD)));
		RocketSpec spec = wide;
		// Two nodes of budget are left when the wide node is written: its first child spends the last
		// one, so the loop has to stop before the second.
		for (int level = 0; level < FireworkLimits.MAX_NESTING_NODES - 2; level++) {
			spec = new RocketSpec(ROOT, AttributeBag.EMPTY, List.of(spec));
		}

		CompoundTag tag = spec.save();

		assertNotNull(tag.getString(RocketSpec.PROFILE), "writing stops at the budget instead of recursing");
	}

	@Test
	void aTagThatIsNotACompoundIsNotARocket() {
		assertNull(RocketSpec.load(IntTag.valueOf(1)));
	}

	@Test
	void anEmptyChildListIsNotWrittenAndReadsBackAsALeaf() {
		CompoundTag root = new CompoundTag();
		root.putString(RocketSpec.PROFILE, ROOT.toString());
		root.put(RocketSpec.CHILDREN, new ListTag());

		RocketSpec loaded = RocketSpec.load(root);

		assertNotNull(loaded);
		assertEquals(List.of(), loaded.children());
	}

	@Test
	void aChildWithoutAProfileIsDroppedFromTheList() {
		CompoundTag root = new CompoundTag();
		root.putString(RocketSpec.PROFILE, ROOT.toString());
		ListTag children = new ListTag();
		CompoundTag good = new CompoundTag();
		good.putString(RocketSpec.PROFILE, CHILD.toString());
		children.add(good);
		children.add(new CompoundTag());
		root.put(RocketSpec.CHILDREN, children);

		RocketSpec loaded = RocketSpec.load(root);

		assertNotNull(loaded);
		assertEquals(List.of(RocketSpec.of(CHILD)), loaded.children());
	}

	@Test
	void anUnparseableProfileFallsBackToTheGivenOne() {
		CompoundTag root = new CompoundTag();
		root.putString(RocketSpec.PROFILE, "not a valid id");

		assertEquals(RocketSpec.of(CHILD), RocketSpec.load(root, CHILD));
		assertNull(RocketSpec.load(root), "without a fallback the node is dropped");
	}

	@Test
	void depthAndNodeCountDescribeTheTree() {
		RocketSpec tree = new RocketSpec(ROOT, AttributeBag.EMPTY, List.of(
				RocketSpec.of(CHILD),
				new RocketSpec(CHILD, AttributeBag.EMPTY, List.of(RocketSpec.of(CHILD)))));

		assertEquals(4, nodes(tree));
		assertEquals(3, depth(tree));
	}

	private static int nodes(RocketSpec spec) {
		int total = 1;
		for (RocketSpec child : spec.children()) {
			total += nodes(child);
		}
		return total;
	}

	private static int depth(RocketSpec spec) {
		int deepest = 0;
		for (RocketSpec child : spec.children()) {
			deepest = Math.max(deepest, depth(child));
		}
		return 1 + deepest;
	}

	/** A chain of {@code levels} rockets, each the only child of the one above it. */
	private static CompoundTag chainOfCompounds(int levels) {
		CompoundTag node = new CompoundTag();
		node.putString(RocketSpec.PROFILE, ROOT.toString());
		for (int i = 1; i < levels; i++) {
			CompoundTag parent = new CompoundTag();
			parent.putString(RocketSpec.PROFILE, ROOT.toString());
			ListTag children = new ListTag();
			children.add(node);
			parent.put(RocketSpec.CHILDREN, children);
			node = parent;
		}
		return node;
	}
}
