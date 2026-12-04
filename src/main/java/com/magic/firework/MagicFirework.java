package com.magic.firework;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.resources.ResourceLocation;

public class MagicFirework implements ModInitializer {
	public static final String MOD_ID = "magic-firework";

	// This logger is used to write text to the console and the log file.
	// It is considered best practice to use your mod id as the logger's name.
	// That way, it's clear which mod wrote info, warnings, and errors.
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		// This code runs as soon as Minecraft is in a mod-load-ready state.
		// However, some things (like resources) may still be uninitialized.
		// Proceed with mild caution.

		LOGGER.info("Hello Fabric world!");
	}

	public static ResourceLocation id(String path) {
		// CHECKSTYLE:OFF: this is the one place a ResourceLocation is constructed; every other id goes through this method.
		return new ResourceLocation(MOD_ID, path);
		// CHECKSTYLE:ON
	}
}
