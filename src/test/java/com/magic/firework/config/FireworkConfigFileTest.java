package com.magic.firework.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The config file reader: what a missing, partial or malformed file leaves in place. */
class FireworkConfigFileTest {

	private static Path write(Path directory, String name, String text) throws Exception {
		Path file = directory.resolve(name);
		Files.writeString(file, text, StandardCharsets.UTF_8);
		return file;
	}

	@Test
	void aNullPathOrAMissingFileKeepsTheDefaults(@TempDir Path directory) {
		assertEquals(FireworkConfig.DEFAULTS, FireworkConfig.load(null));
		assertEquals(FireworkConfig.DEFAULTS, FireworkConfig.load(directory.resolve("absent.json")));
		assertEquals(FireworkConfig.DEFAULTS, FireworkConfig.load(directory));
	}

	@Test
	void aMalformedFileKeepsTheDefaults(@TempDir Path directory) throws Exception {
		assertEquals(FireworkConfig.DEFAULTS, FireworkConfig.load(write(directory, "bad.json", "{ not json")));
		assertEquals(FireworkConfig.DEFAULTS, FireworkConfig.load(write(directory, "array.json", "[1, 2]")));
	}

	@Test
	void aValueOfTheWrongTypeKeepsThatDefault(@TempDir Path directory) throws Exception {
		Path file = write(directory, "types.json", """
				{
				  "maxChildren": "many",
				  "maxDepth": {"nested": true},
				  "maxSpeed": "fast",
				  "allowLightBlocks": "yes",
				  "maxPointsPerShow": null,
				  "maxPointsPerTick": 2048
				}
				""");
		FireworkConfig config = FireworkConfig.load(file);
		assertEquals(FireworkConfig.DEFAULTS.maxChildren(), config.maxChildren());
		assertEquals(FireworkConfig.DEFAULTS.maxDepth(), config.maxDepth());
		assertEquals(FireworkConfig.DEFAULTS.maxSpeed(), config.maxSpeed());
		assertEquals(FireworkConfig.DEFAULTS.allowLightBlocks(), config.allowLightBlocks());
		assertEquals(FireworkConfig.DEFAULTS.maxPointsPerShow(), config.maxPointsPerShow());
		assertEquals(2048, config.maxPointsPerTick());
	}

	@Test
	void everyValueIsClampedToWhatTheCodeAssumes() {
		FireworkConfig huge = new FireworkConfig(Integer.MAX_VALUE, Integer.MAX_VALUE, 1_000.0, true,
				Integer.MAX_VALUE, Integer.MAX_VALUE);
		assertEquals(FireworkLimits.MAX_CHILDREN_CEILING, huge.maxChildren());
		assertEquals(FireworkLimits.MAX_NESTING_NODES, huge.maxDepth());
		assertEquals(16.0, huge.maxSpeed());
		assertTrue(huge.maxPointsPerShow() > 0);
		assertTrue(huge.maxPointsPerTick() > 0);

		FireworkConfig negative = new FireworkConfig(-1, -1, -1.0, false, -1, -1);
		assertEquals(0, negative.maxChildren());
		assertEquals(0, negative.maxDepth());
		assertEquals(4.0, negative.maxSpeed());
		assertEquals(1, negative.maxPointsPerShow());
		assertEquals(1, negative.maxPointsPerTick());

		assertEquals(4.0, new FireworkConfig(1, 1, Double.NaN, true, 1, 1).maxSpeed());
		assertEquals(4.0, new FireworkConfig(1, 1, Double.POSITIVE_INFINITY, true, 1, 1).maxSpeed());
	}

	@Test
	void applyingAConfigWritesEveryLimitOnce() {
		try {
			new FireworkConfig(3, 2, 2.5, false, 12, 34).apply();
			assertEquals(3, FireworkLimits.maxChildren());
			assertEquals(2, FireworkLimits.maxDepth());
			assertEquals(2.5, FireworkLimits.maxSpeed());
			assertFalse(FireworkLimits.allowLightBlocks());
			assertEquals(12, FireworkLimits.maxPointsPerShow());
			assertEquals(34, FireworkLimits.maxPointsPerTick());
		} finally {
			FireworkConfig.DEFAULTS.apply();
		}
	}
}
