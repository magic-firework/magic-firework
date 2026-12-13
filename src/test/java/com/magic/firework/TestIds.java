package com.magic.firework;

import net.minecraft.resources.ResourceLocation;

/**
 * Ids a test needs that are not mod ids. Production code builds every id through
 * {@link MagicFirework#id(String)}; a test may also need a namespace of its own, so it goes through
 * the same parser and never the constructor.
 */
public final class TestIds {

	private TestIds() {
	}

	/**
	 * Parses {@code namespace:path}.
	 *
	 * @param namespace the namespace, never blank
	 * @param path      the path, already lowercase
	 * @return the parsed id
	 */
	public static ResourceLocation of(String namespace, String path) {
		ResourceLocation id = ResourceLocation.tryParse(namespace + ":" + path);
		if (id == null) {
			throw new IllegalArgumentException("not an id: " + namespace + ":" + path);
		}
		return id;
	}
}
