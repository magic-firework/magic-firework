package com.magic.firework;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * A resource tree held in memory, so the reload path that lists and opens pack files can be driven
 * without a running game. Only {@link #listResources} and {@link #getResource} answer; the two
 * stack-shaped views and the pack list are empty, because no loader reads them.
 */
public final class ScriptedResourceManager implements ResourceManager {
	private final Map<ResourceLocation, byte[]> files = new LinkedHashMap<>();

	/** @return this manager, with {@code path} holding exactly {@code content} */
	public ScriptedResourceManager with(String path, String content) {
		files.put(ResourceLocation.tryParse(path), content.getBytes(StandardCharsets.UTF_8));
		return this;
	}

	@Override
	public Set<String> getNamespaces() {
		return files.keySet().stream().map(ResourceLocation::getNamespace).collect(Collectors.toSet());
	}

	@Override
	public Optional<Resource> getResource(ResourceLocation location) {
		byte[] content = files.get(location);
		return content == null ? Optional.empty() : Optional.of(resourceOf(content));
	}

	@Override
	public List<Resource> getResourceStack(ResourceLocation location) {
		return getResource(location).map(List::of).orElse(List.of());
	}

	@Override
	public Map<ResourceLocation, Resource> listResources(String directory,
			Predicate<ResourceLocation> filter) {
		String prefix = directory.endsWith("/") ? directory : directory + "/";
		Map<ResourceLocation, Resource> listed = new LinkedHashMap<>();
		files.forEach((location, content) -> {
			if (location.getPath().startsWith(prefix) && filter.test(location)) {
				listed.put(location, resourceOf(content));
			}
		});
		return listed;
	}

	@Override
	public Map<ResourceLocation, List<Resource>> listResourceStacks(String directory,
			Predicate<ResourceLocation> filter) {
		Map<ResourceLocation, List<Resource>> listed = new LinkedHashMap<>();
		listResources(directory, filter).forEach((location, resource) -> listed.put(location, List.of(resource)));
		return listed;
	}

	@Override
	public Stream<PackResources> listPacks() {
		return Stream.empty();
	}

	private static Resource resourceOf(byte[] content) {
		return new Resource(null, () -> new ByteArrayInputStream(content));
	}
}
