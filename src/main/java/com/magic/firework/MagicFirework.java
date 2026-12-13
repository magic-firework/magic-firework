package com.magic.firework;

// CHECKSTYLE:OFF: the content library is read once at server start, never from a tick.
import java.io.IOException;
// CHECKSTYLE:ON

import com.magic.firework.command.FireworkCommand;
import com.magic.firework.config.FireworkConfig;
import com.magic.firework.content.ContentLibrary;
import com.magic.firework.network.FireworkNetworking;
import com.magic.firework.platform.ContentReloadListener;
import com.magic.firework.platform.FireworkRuntime;
import com.magic.firework.platform.RuntimeRegistry;
import com.magic.firework.recipe.ModRecipes;
import com.magic.firework.registry.DefinitionReloadListener;
import com.magic.firework.registry.ModParticles;
import com.magic.firework.registry.ModRegistries;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.storage.LevelResource;

public class MagicFirework implements ModInitializer {
	public static final String MOD_ID = "magic-firework";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		FireworkConfig config = FireworkConfig.load(
				FabricLoader.getInstance().getConfigDir().resolve("magic-firework.json"));
		config.apply();
		LOGGER.info("firework limits: {}", config);

		// content: profiles and shows from data packs, plus the writable library
		ModRegistries.init();
		ModParticles.init();
		ModRecipes.init();
		ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(new DefinitionReloadListener());
		ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(new ContentReloadListener());
		FireworkNetworking.init();

		// runtime: one instance per running server, so no content or budget is global
		ServerLifecycleEvents.SERVER_STARTING.register(RuntimeRegistry::start);
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			FireworkRuntime runtime = RuntimeRegistry.current();
			if (runtime != null) {
				runtime.bindLibrary(openLibrary(server));
				runtime.bindLights();
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			FireworkRuntime runtime = RuntimeRegistry.current();
			if (runtime != null) {
				runtime.tick();
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(RuntimeRegistry::stop);
		ServerWorldEvents.UNLOAD.register((server, world) -> {
			FireworkRuntime runtime = RuntimeRegistry.current();
			if (runtime != null) {
				runtime.onDimensionUnload(world.dimension());
			}
		});

		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
				.register(entries -> {
					entries.accept(ModRegistries.defaultStack());
					entries.accept(ModRegistries.defaultBlueprint());
					entries.accept(ModRegistries.FIREWORK_CRAFTING_TABLE_ITEM);
				});
		FireworkCommand.init();

		LOGGER.info("Magic Firework initialised");
	}

	private static ContentLibrary openLibrary(MinecraftServer server) {
		ContentLibrary library = new ContentLibrary(
				server.getWorldPath(LevelResource.ROOT).resolve("magic_firework").resolve("library"));
		try {
			library.load();
		} catch (IOException exception) {
			LOGGER.warn("failed to load the content library", exception);
		}
		LOGGER.info("content library: {} entries", library.size());
		return library;
	}

	public static ResourceLocation id(String path) {
		// CHECKSTYLE:OFF: this is the one place a ResourceLocation is constructed; every other id goes through this method.
		return new ResourceLocation(MOD_ID, path);
		// CHECKSTYLE:ON
	}
}
