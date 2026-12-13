package com.magic.firework.content;

import com.magic.firework.MagicFirework;

import net.minecraft.resources.ResourceLocation;

/** Well-known ids that code itself has to name. Everything else is only referenced by data. */
public final class DefinitionIds {
	/** Fallback for commands that do not name a profile. */
	public static final ResourceLocation BASIC = MagicFirework.id("basic");
	/** The stack shown in the creative tab. */
	public static final ResourceLocation RING12 = MagicFirework.id("ring12");
	/** The shipped showcase display; {@code /magicfirework golden_peony} hands it out directly. */
	public static final ResourceLocation GOLDEN_PEONY = MagicFirework.id("golden_peony");

	private DefinitionIds() {
	}
}
