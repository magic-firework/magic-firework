package com.magic.firework.effect;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import net.minecraft.SharedConstants;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.RandomSource;

/** Colour selection: the empty palette, the indexed pick and the particle option it builds. */
class PaletteTest {
	@BeforeAll
	static void bootstrapRegistries() {
		// ParticleTypes is a registry; the fallback option is read from it.
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@Test
	void anEmptyOrMissingPaletteIsWhite() {
		assertEquals(0xFFFFFF, Palette.pick(null, RandomSource.create(1L)));
		assertEquals(0xFFFFFF, Palette.pick(new int[0], RandomSource.create(1L)));
	}

	@Test
	void aNonEmptyPalettePicksOneOfItsColours() {
		int[] colors = {0x102030};

		assertEquals(0x102030, Palette.pick(colors, RandomSource.create(1L)));
	}

	@Test
	void aColourBecomesThreeChannels() {
		var vector = Palette.toVector(0x804020);

		assertEquals(0x80 / 255.0F, vector.x);
		assertEquals(0x40 / 255.0F, vector.y);
		assertEquals(0x20 / 255.0F, vector.z);
	}

	@Test
	void anEmptyOrMissingPaletteFallsBackToTheVanillaParticle() {
		assertSame(ParticleTypes.FIREWORK, Palette.particleFor(null, 1.0F, RandomSource.create(1L)));
		assertSame(ParticleTypes.FIREWORK, Palette.particleFor(new int[0], 1.0F, RandomSource.create(1L)));
	}

	@Test
	void aPaletteBecomesADustParticle() {
		assertInstanceOf(DustParticleOptions.class,
				Palette.particleFor(new int[]{0x102030}, 1.5F, RandomSource.create(1L)));
	}
}
