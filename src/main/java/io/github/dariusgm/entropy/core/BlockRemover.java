package io.github.dariusgm.entropy.core;

import java.util.Set;
import java.util.random.RandomGenerator;

/**
 * Removes up to {@code n} blocks at random positions in a cube around a centre.
 *
 * <p>For each block, up to {@code attemptsPerBlock} random positions are drawn. Positions that are
 * unavailable, air, closer than {@code minDistance} to the centre, protected, or hold a block entity
 * (unless deleting those is allowed) are skipped and the next position is tried. Depending on
 * {@link Visibility}, buried blocks are skipped too, or used as a fallback when no visible block was
 * found. This is the rule set of the mod, kept free of Minecraft types so it can be tested.
 */
public final class BlockRemover {

	private BlockRemover() {
	}

	/**
	 * @param consumedWithoutClearingIds blocks that count as removed but stay in the world, see {@link ConsumedBlocks}
	 */
	public record Settings(int radius, int attemptsPerBlock, Set<String> protectedBlockIds,
			boolean deleteBlockEntities, Visibility visibility, int minDistance,
			Set<String> consumedWithoutClearingIds) {

		public Settings(int radius, int attemptsPerBlock, Set<String> protectedBlockIds,
				boolean deleteBlockEntities, Visibility visibility, int minDistance) {
			this(radius, attemptsPerBlock, protectedBlockIds, deleteBlockEntities, visibility, minDistance,
					ConsumedBlocks.ALWAYS);
		}

		public Settings(int radius, int attemptsPerBlock, Set<String> protectedBlockIds,
				boolean deleteBlockEntities) {
			this(radius, attemptsPerBlock, protectedBlockIds, deleteBlockEntities, Visibility.ANY, 0);
		}

		public Settings {
			if (radius < 1) {
				throw new IllegalArgumentException("radius must be >= 1: " + radius);
			}
			if (attemptsPerBlock < 1) {
				throw new IllegalArgumentException("attemptsPerBlock must be >= 1: " + attemptsPerBlock);
			}
			if (minDistance < 0) {
				throw new IllegalArgumentException("minDistance must be >= 0: " + minDistance);
			}
			protectedBlockIds = Set.copyOf(protectedBlockIds);
			consumedWithoutClearingIds = Set.copyOf(consumedWithoutClearingIds);
		}
	}

	/** {@code drawn}: random positions tried. {@code hits}: non-air blocks found. {@code removed}: blocks cleared. */
	public record Result(int removed, int drawn, int hits) {
	}

	public static Result removeBlocks(BlockAccess world, int cx, int cy, int cz, int n,
			Settings settings, RandomGenerator random) {
		int r = settings.radius();
		long minDistanceSquared = (long) settings.minDistance() * settings.minDistance();
		int removed = 0;
		int drawn = 0;
		int hits = 0;
		for (int i = 0; i < n; i++) {
			int[] fallback = null;
			boolean done = false;
			for (int attempt = 0; attempt < settings.attemptsPerBlock() && !done; attempt++) {
				int x = cx + random.nextInt(2 * r) - r;
				int y = cy + random.nextInt(2 * r) - r;
				int z = cz + random.nextInt(2 * r) - r;
				drawn++;
				long dx = x - cx;
				long dy = y - cy;
				long dz = z - cz;
				if (dx * dx + dy * dy + dz * dz < minDistanceSquared) {
					continue;
				}
				if (!world.isAvailable(x, y, z) || world.isAir(x, y, z)) {
					continue;
				}
				hits++;
				if (settings.protectedBlockIds().contains(world.blockId(x, y, z))) {
					continue;
				}
				if (world.isMultiBlockPart(x, y, z)) {
					continue;
				}
				if (world.hasBlockEntity(x, y, z) && !settings.deleteBlockEntities()) {
					continue;
				}
				if (settings.visibility() != Visibility.ANY && !world.isExposed(x, y, z)) {
					if (settings.visibility() == Visibility.PREFER && fallback == null) {
						fallback = new int[] {x, y, z};
					}
					continue;
				}
				remove(world, x, y, z, settings);
				removed++;
				done = true;
			}
			if (!done && fallback != null) {
				remove(world, fallback[0], fallback[1], fallback[2], settings);
				removed++;
			}
		}
		return new Result(removed, drawn, hits);
	}

	/**
	 * Counts the removal. Clears the block unless it is consumed without clearing: a listed block or
	 * anything that holds a fluid, since the fluid would flow back into the spot.
	 */
	private static void remove(BlockAccess world, int x, int y, int z, Settings settings) {
		if (settings.consumedWithoutClearingIds().contains(world.blockId(x, y, z)) || world.containsFluid(x, y, z)) {
			return;
		}
		clear(world, x, y, z);
	}

	private static void clear(BlockAccess world, int x, int y, int z) {
		if (world.hasBlockEntity(x, y, z)) {
			world.removeBlockEntity(x, y, z);
		}
		world.clearBlock(x, y, z);
	}
}
