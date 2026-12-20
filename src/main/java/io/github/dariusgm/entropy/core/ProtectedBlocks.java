package io.github.dariusgm.entropy.core;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

/**
 * Blocks that are never removed, whatever the config says: the blocks that cannot be broken in
 * survival (bedrock, barriers, command and structure blocks, jigsaw, structure void, reinforced
 * deepslate), the portal blocks, the dragon egg, beacons and ender chests. Beacons and ender chests
 * stay even when block entities may be deleted. Water, lava and obsidian are not here: they are
 * counted as removed without being cleared, see {@link ConsumedBlocks}. End crystals are entities,
 * not blocks, so block removal never touches them. The config list can only add to this set.
 */
public final class ProtectedBlocks {

	public static final Set<String> ALWAYS = Set.of(
			"minecraft:bedrock",
			"minecraft:reinforced_deepslate",
			"minecraft:barrier",
			"minecraft:command_block",
			"minecraft:chain_command_block",
			"minecraft:repeating_command_block",
			"minecraft:structure_block",
			"minecraft:jigsaw",
			"minecraft:structure_void",
			"minecraft:nether_portal",
			"minecraft:end_portal",
			"minecraft:end_gateway",
			"minecraft:end_portal_frame",
			"minecraft:dragon_egg",
			"minecraft:beacon",
			"minecraft:ender_chest");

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
