package com.magic.firework.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.magic.firework.content.ContentSnapshot;
import com.magic.firework.content.FireworkProfile;
import com.magic.firework.core.Id;
import com.magic.firework.core.PointBudget;
import com.magic.firework.core.Vec3;
import com.magic.firework.core.eval.FrameStream;
import com.magic.firework.core.eval.Plan;
import com.magic.firework.core.shape.Ink;
import com.magic.firework.core.show.Show;
import com.magic.firework.platform.ShowPlanCache;
import com.magic.firework.program.Program;
import org.junit.jupiter.api.Test;

/** The small argument-checking seams a burst crosses before anything expensive happens. */
class CursorCacheSnapshotTest {

	private static final Id ID = new Id("magic-firework", "ring12");

	@Test
	void aSnapshotDefaultsItsMapsAndAnswersNullForANullId() {
		ContentSnapshot empty = new ContentSnapshot(null, null);
		assertNull(empty.ink(ID));
		assertNull(empty.show(ID));
		assertNull(empty.ink(null));
		assertNull(empty.show(null));
		assertTrue(ContentSnapshot.empty().inks().isEmpty());

		Ink ink = Ink.dot(ID, 1.0);
		Show show = new Show(ID, new int[]{0xFFFFFF}, List.of());
		ContentSnapshot full = new ContentSnapshot(Map.of(ID, ink), Map.of(ID, show));
		assertEquals(ink, full.ink(ID));
		assertEquals(show, full.show(ID));
	}

	@Test
	void aProfileDefaultsToTheEmptyBag() {
		FireworkProfile profile = new FireworkProfile(null,
				new Program(com.magic.firework.MagicFirework.id("ring12"), List.of()), null);
		assertNotNull(profile.defaults());
		assertTrue(profile.defaults().isEmpty());
	}

	@Test
	void thePlanCacheKeepsOnlyFinishedBakes() {
		ShowPlanCache cache = new ShowPlanCache();
		Show steady = new Show(ID, new int[]{0xFFFFFF}, List.of());
		Show jittered = new Show(ID, new int[]{0xFFFFFF}, List.of(new com.magic.firework.core.show.Stamp(
				new com.magic.firework.core.shape.Form.Leaf(Ink.dot(ID, 1.0),
						com.magic.firework.core.Transform.IDENTITY, 0, 1.0),
				0, 0, null, null, 1.0, 0.0, 1.0, null, null)));
		Plan plan = new Plan(FrameStream.empty(), List.of(), false);

		assertNull(cache.get(steady, 7L, 10));
		cache.put(steady, 7L, 10, null);
		assertEquals(0, cache.size());
		cache.put(steady, 7L, 10, new Plan(FrameStream.empty(), List.of(), true));
		assertEquals(0, cache.size(), "a truncated bake is not worth keeping");
		cache.put(steady, 7L, 10, plan);
		assertEquals(plan, cache.get(steady, 99L, 10));
		cache.put(jittered, 7L, 10, plan);
		assertNull(cache.get(jittered, 99L, 10), "a seed-sensitive show is keyed by its seed");
		assertNotNull(cache.get(jittered, 7L, 10));
		for (int i = 0; i < 40; i++) {
			cache.put(steady, i, 10, plan);
		}
		assertTrue(cache.size() <= 32, "the cache evicts its eldest entry");
		cache.clear();
		assertEquals(0, cache.size());
	}

	@Test
	void aCursorDropsPointsItCannotAfford() {
		FrameStream stream = FrameStream.of(List.of(
				new FrameStream.Point(Vec3.ZERO, 0.0F, 0xFFFFFFFF, 1.0F),
				new FrameStream.Point(Vec3.ZERO, 0.0F, 0xFFFFFFFF, 1.0F)));
		CloudCursor cursor = new CloudCursor(stream, false, 0L);
		PointBudget budget = new PointBudget(1);
		budget.beginTick();
		List<Float> points = new ArrayList<>();
		cursor.advance(0L, budget, p -> {
		}, f -> {
		}, p -> points.add(p.time()));
		assertEquals(1, points.size());
		assertEquals(1, budget.droppedThisTick());
		assertTrue(cursor.done());
	}

	@Test
	void aFlashAndAPointThatAreNotDueYetWait() {
		FrameStream stream = FrameStream.of(List.of(new FrameStream.Point(Vec3.ZERO, 5.0F, 0xFF000000, 1.0F)),
				List.of(new FrameStream.Flash(Vec3.ZERO, 5.0F, 0xFF000000)));
		CloudCursor cursor = new CloudCursor(stream, false, 0L);
		PointBudget budget = new PointBudget(4);
		budget.beginTick();
		List<Float> seen = new ArrayList<>();
		cursor.advance(1L, budget, p -> {
		}, f -> seen.add(f.time()), p -> seen.add(p.time()));
		assertTrue(seen.isEmpty());
		assertFalse(cursor.done());
	}

	@Test
	void aFlashThatCannotBeAffordedIsDropped() {
		FrameStream stream = FrameStream.of(List.of(),
				List.of(new FrameStream.Flash(Vec3.ZERO, 0.0F, 0xFF000000)));
		CloudCursor cursor = new CloudCursor(stream, false, 0L);
		PointBudget budget = new PointBudget(0);
		budget.beginTick();
		List<Float> flashes = new ArrayList<>();
		cursor.advance(0L, budget, p -> {
		}, f -> flashes.add(f.time()), p -> {
		});
		assertTrue(flashes.isEmpty());
		assertTrue(cursor.done());
	}

	@Test
	void aCursorDropsFlashesAndEchoesItCannotAfford() {
		FrameStream stream = FrameStream.of(
				List.of(new FrameStream.Point(Vec3.ZERO, 0.0F, 0xFFFFFFFF, 1.0F)),
				List.of(new FrameStream.Flash(Vec3.ZERO, 0.0F, 0xFFFFFFFF)));
		CloudCursor cursor = new CloudCursor(stream, true, 0L);

		PointBudget first = new PointBudget(2);
		first.beginTick();
		List<Float> points = new ArrayList<>();
		List<Float> flashes = new ArrayList<>();
		cursor.advance(0L, first, p -> {
		}, f -> flashes.add(f.time()), p -> points.add(p.time()));
		assertEquals(1, points.size());
		assertEquals(1, flashes.size());
		assertFalse(cursor.done(), "the flicker echoes are still queued");

		PointBudget starved = new PointBudget(0);
		starved.beginTick();
		List<Float> echoes = new ArrayList<>();
		cursor.advance(1000L, starved, p -> echoes.add(p.time()), f -> {
		}, p -> {
		});
		assertTrue(echoes.isEmpty());
		assertTrue(cursor.done());
		assertTrue(starved.droppedThisTick() >= 2);
	}
}
