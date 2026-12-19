package io.github.dariusgm.entropy.core;

import java.util.Set;

/**
 * Blocks that use up a removal but stay in the world. Clearing them would only let the surroundings
 * refill the spot at once, which looks like the block was deleted and immediately replaced.
 * Water, lava and obsidian are counted this way. Not configurable, like {@link ProtectedBlocks#ALWAYS}.
 */
public final class ConsumedBlocks {

	public static final Set<String> ALWAYS = Set.of(
			"minecraft:water",
			"minecraft:lava",
			"minecraft:obsidian");

	private ConsumedBlocks() {
	}
}
