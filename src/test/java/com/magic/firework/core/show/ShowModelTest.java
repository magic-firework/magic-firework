package com.magic.firework.core.show;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import com.magic.firework.core.Id;
import com.magic.firework.core.Transform;
import com.magic.firework.core.Vec3;
import com.magic.firework.core.shape.Form;
import com.magic.firework.core.shape.Ink;
import org.junit.jupiter.api.Test;

/** The authored model: a show, its stamps, their sparks, and the events a node schedules. */
class ShowModelTest {

	private static final Id ID = new Id("magic-firework", "test");

	private static Form.Leaf leaf() {
		return new Form.Leaf(Ink.dot(new Id("magic-firework", "dot"), 1.0), Transform.IDENTITY, 0, 1.0);
	}

	@Test
	void aStampNeedsAForm() {
		assertThrows(IllegalArgumentException.class,
				() -> new Stamp(null, 0, 0, null, null, 1.0, 0.0, 0.0, null, null));
	}

	@Test
	void aStampDefaultsWhatItWasNotGiven() {
		Stamp stamp = new Stamp(leaf(), -3, 99_999, null, null, -1.0, -2.0, -3.0, null, null);
		assertEquals(0, stamp.at());
		assertEquals(4096, stamp.duration());
		assertEquals(1.0, stamp.size());
		assertEquals(0.0, stamp.thickness());
		assertEquals(0.0, stamp.jitter());
		assertEquals(List.of(), stamp.events());
		assertEquals(64.0, new Stamp(leaf(), 0, 0, null, null, 99.0, 0.0, 0.0, null, null).size());
	}

	@Test
	void aStampPrintsItsSparkOnlyWhenItHasOne() {
		assertEquals("Stamp[" + leaf() + ", at=0, duration=0]",
				new Stamp(leaf(), 0, 0, null, null, 1.0, 0.0, 0.0, null, null).toString());
		assertEquals("Stamp[" + leaf() + ", at=0, duration=0]", Stamp.of(leaf()).toString());
		Spark spark = Spark.smallBall();
		assertTrue(new Stamp(leaf(), 0, 0, null, null, 1.0, 0.0, 0.0, null, spark).toString()
				.contains(", " + spark));
	}

	@Test
	void aSparkClampsEveryNumberAndCopiesItsColours() {
		Spark spark = new Spark(99.0, -1.0, Double.NaN, 0, -5, false, false, false, false, false,
				null, null);
		assertEquals(Spark.MAX_SPEED, spark.speed());
		assertEquals(0.0, spark.speedSpread());
		assertEquals(0.0, spark.directionSpread());
		assertEquals(1, spark.lifetime());
		assertEquals(0, spark.lifetimeSpread());
		assertEquals(0, spark.colorCount());
		assertEquals(0, spark.fadeColorCount());
	}

	@Test
	void aSparkCopiesItsColourArrays() {
		int[] colours = new int[]{0xFF0000, 0x00FF00};
		Spark coloured = new Spark(0.25, 0.05, 0.5, 48, 12, true, true, false, true, false, colours,
				new int[]{0x0000FF, 0xFFFF00});
		assertEquals(2, coloured.colorCount());
		assertEquals(0xFF0000, coloured.colorAt(0));
		assertEquals(0xFF0000, coloured.colors()[0]);
		assertEquals(2, coloured.fadeColorCount());
		assertEquals(0x0000FF, coloured.fadeColorAt(0));
		assertEquals(2, coloured.fadeColors().length);
		assertTrue(coloured.seedSensitive());
		assertTrue(coloured.toString().contains(", trail, flicker"));
	}

	@Test
	void aSparkWithNoSpreadIsSeedInsensitive() {
		Spark steady = new Spark(0.25, 0.0, 0.0, 48, 0, false, false, false, false, false,
				new int[]{0xFFFFFF}, new int[]{0x000000});
		assertFalse(steady.seedSensitive());
		assertTrue(Spark.smallBall().seedSensitive());
		Spark twoColours = new Spark(0.25, 0.0, 0.0, 48, 0, false, false, false, false, false,
				new int[]{0xFFFFFF, 0x000000}, new int[0]);
		assertTrue(twoColours.seedSensitive());
		assertTrue(new Spark(0.25, 0.0, 0.5, 48, 0, false, false, false, false, false, new int[0],
				new int[0]).seedSensitive());
		assertTrue(new Spark(0.25, 0.0, 0.0, 48, 3, false, false, false, false, false, new int[0],
				new int[0]).seedSensitive());
		assertTrue(new Spark(0.25, 0.0, 0.0, 48, 0, false, false, false, false, false, new int[0],
				new int[]{0x111111, 0x222222}).seedSensitive());
		assertTrue(new Spark(0.25, 0.5, 0.0, 48, 0, false, false, false, false, false, new int[0],
				new int[0]).seedSensitive());
		assertFalse(steady.toString().contains("trail"));
	}

	@Test
	void aShowNeedsAnIdAPaletteAndStamps() {
		assertThrows(IllegalArgumentException.class, () -> new Show(null, new int[]{0xFFFFFF}, List.of()));
		Show empty = new Show(ID, new int[0], null);
		assertEquals(1, new Show(ID, null, List.of()).paletteSize());
		assertEquals(1, empty.paletteSize());
		assertEquals(Show.DEFAULT_COLOR, empty.palette()[0]);
		assertEquals(0, empty.stampCount());
		assertFalse(empty.seedSensitive());
		Show show = new Show(ID, new int[]{0x112233, 0x445566}, List.of(
				new Stamp(leaf(), 0, 0, null, null, 1.0, 0.0, 2.0, null, null)));
		assertEquals(2, show.palette().length);
		assertTrue(show.seedSensitive());
		assertEquals(0xFF445566, show.color(-1));
		assertTrue(new Show(ID, new int[]{1}, List.of(
				new Stamp(leaf(), 0, 0, null, null, 1.0, 2.0, 0.0, null, null))).seedSensitive());
		assertFalse(new Show(ID, new int[]{1}, List.of(
				new Stamp(leaf(), 0, 0, null, null, 1.0, 0.0, 0.0, null, new Spark(0.25, 0.0, 0.0,
						48, 0, false, false, false, false, false, new int[0], new int[0]))))
				.seedSensitive());
		assertTrue(show.toString().contains("magic-firework:test"));
		Show sparkled = new Show(ID, new int[]{0x112233}, List.of(
				new Stamp(leaf(), 0, 0, null, null, 1.0, 0.0, 0.0, null, Spark.smallBall())));
		assertTrue(sparkled.seedSensitive());
	}

	@Test
	void anEventSpecClampsItsTickAndDefaultsItsKind() {
		EventSpec sound = EventSpec.sound(5, new Id("minecraft", "block.note_block.bell"), 1.0, 1.0);
		assertEquals(EventSpec.Kind.SOUND, sound.kind());
		assertEquals(5, sound.tick());
		assertEquals(1.0, sound.a());
		EventSpec light = EventSpec.light(-4, 20);
		assertEquals(EventSpec.Kind.LIGHT, light.kind());
		assertEquals(0, light.tick());
		assertEquals(20.0, light.a());
		assertEquals(EventSpec.Kind.SOUND, new EventSpec(null, 0, null, 0.0, 0.0).kind());
	}

	@Test
	void anInkValidatesItsArraysAndSamplesAPath() {
		assertThrows(IllegalArgumentException.class, () -> Ink.of(null, new Vec3[]{Vec3.ZERO}, null, null));
		assertThrows(IllegalArgumentException.class, () -> Ink.of(ID, null, null, null));
		assertThrows(IllegalArgumentException.class, () -> Ink.of(ID, new Vec3[0], null, null));
		assertThrows(IllegalArgumentException.class,
				() -> Ink.of(ID, new Vec3[]{Vec3.ZERO}, new int[]{1, 2}, null));
		assertThrows(IllegalArgumentException.class,
				() -> Ink.of(ID, new Vec3[]{Vec3.ZERO}, null, new double[]{1.0, 2.0}));

		Ink ink = Ink.of(ID, new Vec3[]{Vec3.ZERO, new Vec3(1.0, 0.0, 0.0)}, null, null);
		assertEquals(2, ink.points());
		assertEquals(0, ink.color(0));
		assertEquals(1.0, ink.size(0));
		assertTrue(ink.toString().contains("2 points"));

		Ink path = Ink.path(ID, new com.magic.firework.core.path.Path.Line(2.0), 99_999, 0.5);
		assertEquals(4096, path.points());
		assertEquals(2, Ink.path(ID, new com.magic.firework.core.path.Path.Line(2.0), 1, 0.5).points());
	}
}
