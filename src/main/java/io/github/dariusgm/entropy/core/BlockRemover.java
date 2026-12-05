package io.github.dariusgm.entropy.core;

import java.util.Set;
import java.util.random.RandomGenerator;

/**
 * Removes up to {@code n} blocks at random positions in a cube around a centre.
 *
 * <p>For each block, up to {@code attemptsPerBlock} random positions are drawn. Positions that are
 * unavailable, air, protected, or hold a block entity (unless deleting those is allowed) are
 * skipped and the next position is tried. With {@code onlyVisible}, blocks without a neighbouring
 * air or fluid block are skipped as well, so every removal is visible to the player. This is the
 * rule set of the mod, kept free of Minecraft types so it can be tested.
 */
public final class BlockRemover {

	private BlockRemover() {
	}

	public record Settings(int radius, int attemptsPerBlock, Set<String> protectedBlockIds,
			boolean deleteBlockEntities, boolean onlyVisible) {

		public Settings(int radius, int attemptsPerBlock, Set<String> protectedBlockIds,
				boolean deleteBlockEntities) {
			this(radius, attemptsPerBlock, protectedBlockIds, deleteBlockEntities, false);
		}

		public Settings {
			if (radius < 1) {
				throw new IllegalArgumentException("radius must be >= 1: " + radius);
			}
			if (attemptsPerBlock < 1) {
				throw new IllegalArgumentException("attemptsPerBlock must be >= 1: " + attemptsPerBlock);
			}
			protectedBlockIds = Set.copyOf(protectedBlockIds);
		}
	}

	/** {@code drawn}: random positions tried. {@code hits}: non-air blocks found. {@code removed}: blocks cleared. */
	public record Result(int removed, int drawn, int hits) {
	}

	public static Result removeBlocks(BlockAccess world, int cx, int cy, int cz, int n,
			Settings settings, RandomGenerator random) {
		int r = settings.radius();
		int removed = 0;
		int drawn = 0;
		int hits = 0;
		for (int i = 0; i < n; i++) {
			for (int attempt = 0; attempt < settings.attemptsPerBlock(); attempt++) {
				int x = cx + random.nextInt(2 * r) - r;
				int y = cy + random.nextInt(2 * r) - r;
				int z = cz + random.nextInt(2 * r) - r;
				drawn++;
				if (!world.isAvailable(x, y, z) || world.isAir(x, y, z)) {
					continue;
				}
				hits++;
				if (settings.protectedBlockIds().contains(world.blockId(x, y, z))) {
					continue;
				}
				if (settings.onlyVisible() && !world.isExposed(x, y, z)) {
					continue;
				}
				if (world.hasBlockEntity(x, y, z)) {
					if (!settings.deleteBlockEntities()) {
						continue;
					}
					world.removeBlockEntity(x, y, z);
				}
				world.clearBlock(x, y, z);
				removed++;
				break;
			}
		}
		return new Result(removed, drawn, hits);
	}
}
