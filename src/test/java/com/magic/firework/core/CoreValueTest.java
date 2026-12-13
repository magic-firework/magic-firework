package com.magic.firework.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.magic.firework.core.path.Path;
import org.junit.jupiter.api.Test;

/** The value types the whole model is built on, one branch at a time. */
class CoreValueTest {

	@Test
	void anIdNeedsANamespaceAndAPath() {
		Id id = new Id("magic-firework", "ring12");
		assertEquals("magic-firework:ring12", id.toString());
		assertThrows(IllegalArgumentException.class, () -> new Id("", "ring12"));
		assertThrows(IllegalArgumentException.class, () -> new Id("magic-firework", ""));
		assertThrows(IllegalArgumentException.class, () -> new Id(null, "ring12"));
		assertThrows(IllegalArgumentException.class, () -> new Id("magic-firework", null));
	}

	@Test
	void anIdParsesOnlyACompleteName() {
		assertNull(Id.parse(null));
		assertNull(Id.parse("no-namespace"));
		assertNull(Id.parse(":path"));
		assertNull(Id.parse("namespace:"));
		assertEquals(new Id("magic-firework", "ring12"), Id.parse("magic-firework:ring12"));
		assertEquals(new Id("a", "b:c"), Id.parse("a:b:c"));
	}

	@Test
	void aBudgetNeverGoesNegative() {
		assertEquals(new Budget(0, 0), new Budget(-4, -2));
		assertEquals(new Budget(100, 64), Budget.of(100));
	}

	@Test
	void aMeterGrantsWhatTheBudgetAllowsAndRecordsATruncation() {
		Meter meter = new Meter(null);
		assertEquals(0, meter.takePoints(5));
		assertTrue(meter.exhausted());
		assertTrue(meter.truncated());
		assertTrue(meter.takeEvent());
		assertFalse(new Meter(new Budget(0, 0)).takeEvent());

		Meter roomy = new Meter(new Budget(10, 1));
		assertEquals(10, roomy.takePoints(12));
		assertTrue(roomy.truncated());
		assertEquals(0, roomy.takePoints(1));
		assertTrue(roomy.takeEvent());
		assertFalse(roomy.takeEvent());
		assertEquals(0, roomy.takePoints(-1));
		assertFalse(roomy.exhausted() && roomy.takePoints(-3) > 0);
	}

	@Test
	void aMeterThatWasNeverAskedForTooMuchIsUntruncated() {
		Meter meter = new Meter(new Budget(10, 4));
		assertEquals(4, meter.takePoints(4));
		assertEquals(0, meter.takePoints(0));
		assertFalse(meter.truncated());
		assertFalse(meter.exhausted());
		assertEquals(6, meter.takePoints(9));
		assertTrue(meter.exhausted());
	}

	@Test
	void aSeedDerivesIndependentChildren() {
		Seed root = new Seed(4242L);
		assertNotEquals(root.child(0), root.child(1));
		assertNotEquals(root.child(0), root.fork(0));
		assertEquals("Seed[" + Long.toHexString(4242L) + "]", root.toString());
		assertNotEquals(root.rng().nextLong(), new Seed(4243L).rng().nextLong());
	}

	@Test
	void anRngIsUniformAndBounded() {
		Rng rng = new Seed(7L).rng();
		double value = rng.nextDouble();
		assertTrue(value >= 0.0 && value < 1.0);
		assertEquals(0, rng.nextInt(0));
		assertEquals(0, rng.nextInt(-5));
		int bounded = rng.nextInt(3);
		assertTrue(bounded >= 0 && bounded < 3);
		assertTrue(Double.isFinite(rng.nextGaussian()));
	}

	@Test
	void aPointBudgetDropsWhatItCannotGrant() {
		PointBudget budget = new PointBudget(2);
		budget.beginTick();
		assertEquals(2, budget.perTick());
		assertTrue(budget.claim());
		assertTrue(budget.claim());
		assertFalse(budget.claim());
		assertEquals(0, budget.remaining());
		assertEquals(1, budget.droppedThisTick());
		budget.beginTick();
		assertEquals(2, budget.remaining());
		assertEquals(0, budget.droppedThisTick());
		assertEquals(0, new PointBudget(-1).perTick());
	}

	@Test
	void aVectorIsImmutableAndComparesByValue() {
		Vec3 up = new Vec3(0.0, 3.0, 0.0);
		assertEquals(new Vec3(1.0, 4.0, 2.0), up.add(new Vec3(1.0, 1.0, 2.0)));
		assertEquals(new Vec3(0.0, 4.0, 0.0), up.add(0.0, 1.0, 0.0));
		assertEquals(9.0, up.lengthSqr());
		assertEquals(3.0, up.length());
		assertEquals(new Vec3(0.0, 1.0, 0.0), up.normalize());
		assertEquals(Vec3.ZERO, Vec3.ZERO.normalize());
		assertEquals(up, new Vec3(0.0, 3.0, 0.0));
		assertNotEquals(up, Vec3.ZERO);
		assertNotEquals(up, "not a vector");
		assertNotEquals(up, new Vec3(0.0, 3.0, 1.0));
		assertNotEquals(up, new Vec3(0.0, 2.0, 0.0));
		assertNotEquals(up, new Vec3(1.0, 3.0, 0.0));
		assertEquals(up.hashCode(), new Vec3(0.0, 3.0, 0.0).hashCode());
		assertEquals("(0.0, 3.0, 0.0)", up.toString());
	}

	@Test
	void aTransformPlacesScalesAndMirrors() {
		Transform moved = Transform.translation(new Vec3(1.0, 2.0, 3.0));
		assertEquals(new Vec3(1.0, 2.0, 3.0), moved.apply(Vec3.ZERO));
		assertEquals(Vec3.ZERO, Transform.translation(null).position());

		Transform scaled = Transform.rotation(0.0, 0.0, 0.0, 2.0);
		assertEquals(new Vec3(2.0, 0.0, 0.0), scaled.apply(new Vec3(1.0, 0.0, 0.0)));
		assertEquals(2.0, scaled.scale());
		assertEquals(1.0, Transform.of(Vec3.ZERO, 0.0, 0.0, 0.0, -1.0).scale());
		assertEquals(Vec3.ZERO, Transform.of(null, 0.0, 0.0, 0.0, 1.0).position());

		Transform mirrored = Transform.mirror(true, false, true);
		assertEquals(new Vec3(-1.0, 1.0, -1.0), mirrored.apply(new Vec3(1.0, 1.0, 1.0)));
		assertEquals(new Vec3(1.0, -1.0, 1.0),
				Transform.mirror(false, true, false).apply(new Vec3(1.0, 1.0, 1.0)));
		assertEquals(1.0, Transform.rotation(0.0, 0.0, 0.0, -2.0).scale());

		Transform composed = moved.compose(Transform.rotation(0.0, 0.0, 0.0, 3.0));
		assertEquals(new Vec3(1.0, 2.0, 3.0), composed.apply(Vec3.ZERO));
		assertEquals(new Vec3(4.0, 2.0, 3.0), composed.apply(new Vec3(1.0, 0.0, 0.0)));
		assertEquals("Transform[(1.0, 2.0, 3.0), scale=1.0]", moved.toString());
		assertEquals(Vec3.ZERO, Transform.IDENTITY.position());
		assertEquals(new Vec3(1.0, 0.0, 0.0), Transform.rotation(0.0, 0.0, 0.0).apply(new Vec3(1.0, 0.0, 0.0)));
	}

	@Test
	void aPathSamplesBetweenItsEndpoints() {
		Path line = new Path.Line(2.0);
		assertEquals(new Vec3(0.0, 0.0, 0.0), line.at(0.0));
		assertEquals(new Vec3(0.0, 1.0, 0.0), line.at(0.5));
		assertEquals(new Vec3(0.0, 2.0, 0.0), line.at(1.0));
		assertEquals(2.0, line.length());
		assertEquals(0.0, new Path.Line(-3.0).length());
		assertEquals(1.0, Path.clamp01(4.0));
		assertEquals(0.0, Path.clamp01(-4.0));

		Path arc = new Path.Arc(2.0, 180.0);
		assertEquals(new Vec3(0.0, 0.0, 0.0), arc.at(0.0));
		assertEquals(4.0, arc.at(1.0).y);
		assertEquals(0.0, arc.at(1.0).x, 1.0E-9);
		assertEquals(Math.PI * 2.0, arc.length(), 1.0E-9);
		assertEquals(0.0, new Path.Arc(-1.0, 0.0).length());

		assertEquals(Vec3.ZERO, new Path.None().at(1.0));
		assertEquals(0.0, new Path.None().length());
	}
}
