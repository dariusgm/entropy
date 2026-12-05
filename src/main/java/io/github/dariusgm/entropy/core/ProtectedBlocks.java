package io.github.dariusgm.entropy.core;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

/**
 * Blocks that are never removed, whatever the config says: bedrock, obsidian (which also frames
 * nether portals) and the portal blocks themselves. The config list can only add to this set.
 */
public final class ProtectedBlocks {

	public static final Set<String> ALWAYS = Set.of(
			"minecraft:bedrock",
			"minecraft:obsidian",
			"minecraft:nether_portal",
			"minecraft:end_portal",
			"minecraft:end_gateway",
			"minecraft:end_portal_frame");

	private ProtectedBlocks() {
	}

	/** The always-protected blocks plus the configured ones. */
	public static Set<String> merged(Collection<String> configured) {
		Set<String> all = new HashSet<>(ALWAYS);
		if (configured != null) {
			all.addAll(configured);
		}
		return all;
	}
}
