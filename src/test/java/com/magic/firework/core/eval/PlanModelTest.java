package com.magic.firework.core.eval;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import com.magic.firework.core.Transform;
import com.magic.firework.core.Vec3;
import com.magic.firework.core.show.EventSpec;
import org.junit.jupiter.api.Test;

/** The baked plan: its point stream, the per-burst adjustment, and the event track beside it. */
class PlanModelTest {

	private static FrameStream.Point point(double y, float time) {
		return new FrameStream.Point(new Vec3(0.0, y, 0.0), time, 0xFF102030, 1.0F);
	}

	@Test
	void aPlanDefaultsWhatItWasNotGiven() {
		Plan plan = new Plan(null, null, false);
		assertTrue(plan.stream().isEmpty());
		assertTrue(plan.events().isEmpty());
		assertTrue(plan.isEmpty());
		assertFalse(plan.truncated());
		assertTrue(Plan.empty().isEmpty());
	}

	@Test
	void aPlanWithOnlyEventsIsNotEmpty() {
		Plan plan = new Plan(FrameStream.empty(),
				List.of(new Plan.ScheduledEvent(EventSpec.Kind.LIGHT, 3.0F, Vec3.ZERO, null, 1.0, 2.0)), false);
		assertFalse(plan.isEmpty());
		assertEquals(EventSpec.Kind.LIGHT, plan.events().get(0).kind());
		assertNull(plan.events().get(0).target());
	}

	@Test
	void anEmptyStreamIsTheOneEmptyStream() {
		assertTrue(FrameStream.of(null, null).isEmpty());
		assertTrue(FrameStream.of(List.of(), List.of()).isEmpty());
		assertTrue(FrameStream.empty().isEmpty());
		assertTrue(FrameStream.of(null).isEmpty());
		assertEquals(2, FrameStream.of(List.of(point(0.0, 1.0F), point(1.0, 0.0F))).size());
		assertTrue(FrameStream.of(null, List.of(new FrameStream.Flash(null, 0.0F, 0xFF000000))).flashCount() > 0);
	}

	@Test
	void pointsAndFlashesKeepTheirTimeOrder() {
		FrameStream stream = FrameStream.of(
				List.of(point(0.0, 5.0F), point(1.0, 1.0F), point(2.0, 3.0F)),
				List.of(new FrameStream.Flash(new Vec3(0.0, 1.0, 0.0), 4.0F, 0xFF00FF00),
						new FrameStream.Flash(new Vec3(0.0, 2.0, 0.0), 2.0F, 0xFFFF0000)));
		assertEquals(1.0F, stream.point(0).time());
		assertEquals(3.0F, stream.point(1).time());
		assertEquals(5.0F, stream.point(2).time());
		assertEquals(2.0F, stream.flash(0).time());
		assertEquals(4.0F, stream.flash(1).time());
		assertFalse(stream.isEmpty());
	}

	@Test
	void aPointFixesWhatItWasNotGiven() {
		FrameStream.Point bare = new FrameStream.Point(null, 1.0F, 0, 0.0F, null, -1.0F, 0, false, false);
		assertEquals(Vec3.ZERO, bare.offset());
		assertEquals(1.0F, bare.size());
		assertEquals(Vec3.ZERO, bare.velocity());
		assertEquals(0.0F, bare.lifetime());
		assertFalse(bare.hasMotion());
		assertTrue(new FrameStream.Point(Vec3.ZERO, 0.0F, 0, 1.0F, Vec3.ZERO, 4.0F, 0, true, true)
				.hasMotion());
		assertTrue(new FrameStream.Point(Vec3.ZERO, 0.0F, 0, 1.0F, new Vec3(0.0, 1.0, 0.0), 0.0F, 0,
				false, false).hasMotion());
		assertEquals(Vec3.ZERO, new FrameStream.Flash(null, 0.0F, 0).offset());
	}

	@Test
	void anIdentityAdjustmentReturnsTheSameStream() {
		FrameStream stream = FrameStream.of(List.of(point(0.0, 0.0F)));
		assertTrue(stream.transformed(null, null) == stream, "an identity adjustment returns the same stream");
		assertTrue(FrameStream.empty().transformed(null, 0xFF000000).isEmpty());

		FrameStream recoloured = stream.transformed(null, 0xFFFFFFFF);
		assertEquals(0xFFFFFFFF, recoloured.point(0).argb());
		assertEquals(Vec3.ZERO, recoloured.point(0).offset());

		Transform scale = Transform.rotation(0.0, 0.0, 0.0, 2.0);
		FrameStream scaled = stream.transformed(scale, null);
		assertEquals(2.0F, scaled.point(0).size(), 1.0E-6);
		assertEquals(0xFF102030, scaled.point(0).argb());

		FrameStream flashed = FrameStream.of(null, List.of(new FrameStream.Flash(Vec3.ZERO, 1.0F, 0xFF010203)))
				.transformed(scale, 0xFF0A0B0C);
		assertEquals(0xFF0A0B0C, flashed.flash(0).argb());
		FrameStream keptFlash = FrameStream.of(null, List.of(new FrameStream.Flash(Vec3.ZERO, 1.0F, 0xFF010203)))
				.transformed(null, null);
		assertEquals(1, keptFlash.flashCount());
	}
}
