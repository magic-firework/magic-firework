package com.magic.firework.core.shape;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import com.magic.firework.core.Budget;
import com.magic.firework.core.Id;
import com.magic.firework.core.Meter;
import com.magic.firework.core.Transform;
import com.magic.firework.core.Vec3;
import org.junit.jupiter.api.Test;

/** The form tree: every composition places copies, and the meter bounds what it may emit. */
class FormCoverageTest {

	private static final Id ID = new Id("magic-firework", "test");

	private static Ink ink() {
		return Ink.of(ID, new Vec3[]{Vec3.ZERO}, null, null);
	}

	private static List<Vec3> emit(Form form, int budget) {
		List<Vec3> points = new ArrayList<>();
		form.emit(Transform.IDENTITY, 0, 1.0, new Meter(new Budget(budget, 8)),
				(point, color, size) -> points.add(point), 0);
		return points;
	}

	private static List<Vec3> emitAt(Form form, int depth) {
		List<Vec3> points = new ArrayList<>();
		form.emit(Transform.IDENTITY, 0, 1.0, new Meter(new Budget(64, 8)),
				(point, color, size) -> points.add(point), depth);
		return points;
	}

	@Test
	void aLeafDefaultsItsPlacementAndSizeAndNeedsAnInk() {
		assertThrows(IllegalArgumentException.class, () -> new Form.Leaf(null, null, 0, 1.0));
		Form.Leaf leaf = new Form.Leaf(ink(), null, 0, 0.0);
		assertEquals(1.0, leaf.size());
		assertEquals(1, emit(leaf, 4).size());
	}

	@Test
	void aLeafStopsWhenTheMeterRefuses() {
		assertTrue(emit(new Form.Leaf(ink(), Transform.IDENTITY, 0, 1.0), 0).isEmpty());
	}

	@Test
	void aGroupDefaultsItsPartsAndStopsOnDepthOrExhaustion() {
		Form.Group empty = new Form.Group(null, null, 0, 0.0);
		assertEquals(1.0, empty.size());
		assertTrue(emit(empty, 4).isEmpty());
		Form.Group group = new Form.Group(List.of(Form.leaf(ink()), Form.leaf(ink())), null, 0, 1.0);
		assertEquals(2, emit(group, 4).size());
		assertTrue(emit(group, 0).isEmpty());
		assertTrue(emitAt(group, com.magic.firework.core.ContentLimits.MAX_FORM_DEPTH + 1).isEmpty());
	}

	@Test
	void aRingPlacesCountCopiesAroundACircle() {
		assertThrows(IllegalArgumentException.class, () -> new Form.Ring(null, 3, 1.0, 360.0, null, 0, 1.0));
		Form.Ring ring = new Form.Ring(Form.leaf(ink()), 4, 2.0, 360.0, null, 0, 0.0);
		assertEquals(1.0, ring.size());
		assertEquals(4, emit(ring, 8).size());
		assertTrue(emit(ring, 0).isEmpty());
		assertTrue(emitAt(ring, com.magic.firework.core.ContentLimits.MAX_FORM_DEPTH + 1).isEmpty());
		assertEquals(1, new Form.Ring(Form.leaf(ink()), 0, -1.0, 0.0, null, 0, 1.0).count());
		assertEquals(0.0, new Form.Ring(Form.leaf(ink()), 1, -1.0, 0.0, null, 0, 1.0).radius());
	}

	@Test
	void anArrayPlacesCountCopiesAlongAStep() {
		assertThrows(IllegalArgumentException.class, () -> new Form.Array(null, 2, null, null, 0, 1.0));
		Form.Array array = new Form.Array(Form.leaf(ink()), 3, new Vec3(0.0, 1.0, 0.0), null, 0, 1.0);
		List<Vec3> points = emit(array, 8);
		assertEquals(3, points.size());
		assertEquals(2.0, points.get(2).y);
		assertTrue(emit(array, 0).isEmpty());
		assertTrue(emitAt(array, com.magic.firework.core.ContentLimits.MAX_FORM_DEPTH + 1).isEmpty());
		assertEquals(1.0, new Form.Array(Form.leaf(ink()), 1, null, null, 0, 0.0).size());
		assertEquals(Vec3.ZERO, new Form.Array(Form.leaf(ink()), 1, null, null, 0, 1.0).step());
		assertEquals(1, new Form.Array(Form.leaf(ink()), 0, null, null, 0, 1.0).count());
	}

	@Test
	void aMirrorReflectsAcrossEachSelectedAxis() {
		assertThrows(IllegalArgumentException.class, () -> new Form.Mirror(null, true, false, false, null, 0, 1.0));
		Form.Mirror mirror = new Form.Mirror(Form.leaf(ink()), true, true, true, null, 0, 1.0);
		assertEquals(8, emit(mirror, 16).size());
		Form.Mirror none = new Form.Mirror(Form.leaf(ink()), false, false, false, null, 0, 0.0);
		assertEquals(1.0, none.size());
		assertEquals(1, emit(none, 4).size());
		assertTrue(emit(mirror, 0).isEmpty());
		assertTrue(emitAt(mirror, com.magic.firework.core.ContentLimits.MAX_FORM_DEPTH + 1).isEmpty());
	}

	@Test
	void anInkEmitsAtMostWhatItHasAndScalesSizes() {
		Ink two = Ink.of(ID, new Vec3[]{Vec3.ZERO, new Vec3(1.0, 0.0, 0.0)}, null,
				new double[]{1.0, 2.0});
		List<Double> sizes = new ArrayList<>();
		Form.Leaf leaf = new Form.Leaf(two, Transform.IDENTITY, 3, 2.0);
		leaf.emit(Transform.IDENTITY, 10, 1.0, new Meter(new Budget(16, 4)),
				(point, color, size) -> sizes.add(size), 0);
		assertEquals(4.0, sizes.get(1));
		assertEquals(7, Ink.of(ID, new Vec3[]{Vec3.ZERO}, new int[]{7}, new double[]{1.0}).color(0));
		assertEquals(0, Ink.of(ID, new Vec3[]{Vec3.ZERO}, null, null).color(0));
		List<Vec3> nothing = new ArrayList<>();
		two.emit(new Ink.Emit(0, 0), (point, color, size) -> nothing.add(point));
		assertTrue(nothing.isEmpty());
		two.emit(new Ink.Emit(0, 1), (point, color, size) -> nothing.add(point));
		assertEquals(1, nothing.size());
	}
}
