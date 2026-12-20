package io.github.dariusgm.entropy.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class BlockRemoverTest {

	/** Sparse fake world. Missing positions are air. Unavailable positions are listed explicitly. */
	static final class FakeWorld implements BlockAccess {
		final Map<String, String> blocks = new HashMap<>();
		final Set<String> blockEntities = new HashSet<>();
		final Set<String> unavailable = new HashSet<>();
		final Set<String> cleared = new HashSet<>();
		final Set<String> beRemoved = new HashSet<>();
		final Set<String> visited = new HashSet<>();
		final Set<String> hiddenCleared = new HashSet<>();

		static String key(int x, int y, int z) {
			return x + "," + y + "," + z;
		}

		void put(int x, int y, int z, String id) {
			blocks.put(key(x, y, z), id);
		}

		@Override
		public boolean isAvailable(int x, int y, int z) {
			visited.add(key(x, y, z));
			return !unavailable.contains(key(x, y, z));
		}

		@Override
		public boolean isAir(int x, int y, int z) {
			return !blocks.containsKey(key(x, y, z));
		}

		@Override
		public String blockId(int x, int y, int z) {
			return blocks.getOrDefault(key(x, y, z), "minecraft:air");
		}

		@Override
		public boolean isExposed(int x, int y, int z) {
			int[][] directions = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
			for (int[] d : directions) {
				String k = key(x + d[0], y + d[1], z + d[2]);
				if (!unavailable.contains(k) && !blocks.containsKey(k)) {
					return true;
				}
			}
			return false;
		}

		final Set<String> multiBlock = new HashSet<>();
		final Set<String> fluid = new HashSet<>();

		@Override
		public boolean isMultiBlockPart(int x, int y, int z) {
			return multiBlock.contains(key(x, y, z));
		}

		@Override
		public boolean containsFluid(int x, int y, int z) {
			return fluid.contains(key(x, y, z));
		}

		@Override
		public boolean hasBlockEntity(int x, int y, int z) {
			return blockEntities.contains(key(x, y, z));
		}

		@Override
		public void removeBlockEntity(int x, int y, int z) {
			beRemoved.add(key(x, y, z));
			blockEntities.remove(key(x, y, z));
		}

		@Override
		public void clearBlock(int x, int y, int z) {
			if (!isExposed(x, y, z)) {
				hiddenCleared.add(key(x, y, z));
			}
			cleared.add(key(x, y, z));
			blocks.remove(key(x, y, z));
		}
	}

	private static BlockRemover.Settings settings(int radius, int attempts, boolean deleteBe, String... protectedIds) {
		return new BlockRemover.Settings(radius, attempts, Set.of(protectedIds), deleteBe);
	}

	@Test
	void solidWorldLosesExactlyTheRequestedCount() {
		FakeWorld world = new FakeWorld();
		// Fill the whole 8x8x8 cube with stone so every draw hits a block.
		for (int x = -4; x < 4; x++) {
			for (int y = -4; y < 4; y++) {
				for (int z = -4; z < 4; z++) {
					world.put(x, y, z, "minecraft:stone");
				}
			}
		}
		BlockRemover.Result result = BlockRemover.removeBlocks(world, 0, 0, 0, 25,
				settings(4, 10, false), new Random(1));
		assertEquals(25, result.removed());
		assertEquals(25, world.cleared.size());
		assertEquals(25, result.hits());
		// Once a block is cleared, a later draw can land on that new air, so drawn may exceed hits.
		assertTrue(result.drawn() >= 25, "drawn=" + result.drawn());
	}

	@Test
	void drawsStayInsideTheCube() {
		FakeWorld world = new FakeWorld();
		BlockRemover.removeBlocks(world, 100, 64, -50, 200, settings(5, 10, false), new Random(2));
		for (String k : world.visited) {
			String[] p = k.split(",");
			int x = Integer.parseInt(p[0]);
			int y = Integer.parseInt(p[1]);
			int z = Integer.parseInt(p[2]);
			assertTrue(x >= 95 && x < 105, "x out of cube: " + x);
			assertTrue(y >= 59 && y < 69, "y out of cube: " + y);
			assertTrue(z >= -55 && z < -45, "z out of cube: " + z);
		}
	}

	@Test
	void airOnlyWorldRemovesNothingAndUsesAllAttempts() {
		FakeWorld world = new FakeWorld();
		BlockRemover.Result result = BlockRemover.removeBlocks(world, 0, 0, 0, 7,
				settings(3, 10, false), new Random(3));
		assertEquals(0, result.removed());
		assertEquals(0, result.hits());
		assertEquals(70, result.drawn());
	}

	@Test
	void protectedBlocksAreNeverRemoved() {
		FakeWorld world = new FakeWorld();
		for (int x = -2; x < 2; x++) {
			for (int y = -2; y < 2; y++) {
				for (int z = -2; z < 2; z++) {
					world.put(x, y, z, "minecraft:bedrock");
				}
			}
		}
		BlockRemover.Result result = BlockRemover.removeBlocks(world, 0, 0, 0, 20,
				settings(2, 10, false, "minecraft:bedrock"), new Random(4));
		assertEquals(0, result.removed());
		assertTrue(world.cleared.isEmpty());
		assertEquals(20 * 10, result.drawn(), "each block should exhaust its attempts");
	}

	@Test
	void blockEntitiesAreKeptByDefault() {
		FakeWorld world = new FakeWorld();
		world.put(0, 0, 0, "minecraft:chest");
		world.blockEntities.add(FakeWorld.key(0, 0, 0));
		BlockRemover.Result result = BlockRemover.removeBlocks(world, 0, 0, 0, 1,
				settings(1, 200, false), new Random(5));
		assertFalse(world.cleared.contains(FakeWorld.key(0, 0, 0)));
		assertTrue(world.beRemoved.isEmpty());
		assertEquals(0, result.removed());
	}

	@Test
	void blockEntitiesAreRemovedWhenAllowed() {
		FakeWorld world = new FakeWorld();
		world.put(0, 0, 0, "minecraft:chest");
		world.blockEntities.add(FakeWorld.key(0, 0, 0));
		BlockRemover.Result result = BlockRemover.removeBlocks(world, 0, 0, 0, 1,
				settings(1, 200, true), new Random(5));
		assertTrue(world.beRemoved.contains(FakeWorld.key(0, 0, 0)));
		assertTrue(world.cleared.contains(FakeWorld.key(0, 0, 0)));
		assertEquals(1, result.removed());
	}

	@Test
	void unavailablePositionsAreSkipped() {
		FakeWorld world = new FakeWorld();
		for (int x = -1; x <= 1; x++) {
			for (int y = -1; y <= 1; y++) {
				for (int z = -1; z <= 1; z++) {
					world.unavailable.add(FakeWorld.key(x, y, z));
					world.put(x, y, z, "minecraft:stone");
				}
			}
		}
		BlockRemover.Result result = BlockRemover.removeBlocks(world, 0, 0, 0, 5,
				settings(1, 10, false), new Random(6));
		assertEquals(0, result.removed());
		assertEquals(0, result.hits(), "unavailable positions must not be read as hits");
	}

	@Test
	void zeroRequestRemovesNothing() {
		FakeWorld world = new FakeWorld();
		BlockRemover.Result result = BlockRemover.removeBlocks(world, 0, 0, 0, 0,
				settings(2, 10, false), new Random(7));
		assertEquals(0, result.drawn());
		assertEquals(0, result.removed());
	}

	@Test
	void invalidSettingsAreRejected() {
		org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
				() -> settings(0, 10, false));
		org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
				() -> settings(4, 0, false));
	}

	private static FakeWorld solidCube(int min, int maxExclusive) {
		FakeWorld world = new FakeWorld();
		for (int x = min; x < maxExclusive; x++) {
			for (int y = min; y < maxExclusive; y++) {
				for (int z = min; z < maxExclusive; z++) {
					world.put(x, y, z, "minecraft:stone");
				}
			}
		}
		return world;
	}

	@Test
	void onlyVisibleNeverClearsAFullyEnclosedBlock() {
		FakeWorld world = solidCube(-3, 3);
		BlockRemover.Settings only = new BlockRemover.Settings(4, 30, Set.of(), false, Visibility.ONLY, 0);
		BlockRemover.Result result = BlockRemover.removeBlocks(world, 0, 0, 0, 40, only, new Random(11));
		assertTrue(result.removed() > 0);
		assertTrue(world.hiddenCleared.isEmpty(), "hidden blocks cleared: " + world.hiddenCleared);
	}

	@Test
	void anyVisibilityCanClearEnclosedBlocks() {
		FakeWorld world = solidCube(-3, 3);
		BlockRemover.Settings any = new BlockRemover.Settings(4, 30, Set.of(), false, Visibility.ANY, 0);
		BlockRemover.removeBlocks(world, 0, 0, 0, 150, any, new Random(11));
		assertFalse(world.hiddenCleared.isEmpty());
	}

	@Test
	void onlyVisibleRemovesNothingInsideSolidRock() {
		// The drawn region [-3, 2]^3 lies deep inside a 12x12x12 block of stone.
		FakeWorld world = solidCube(-6, 6);
		BlockRemover.Settings only = new BlockRemover.Settings(3, 30, Set.of(), false, Visibility.ONLY, 0);
		BlockRemover.Result result = BlockRemover.removeBlocks(world, 0, 0, 0, 20, only, new Random(5));
		assertEquals(0, result.removed());
	}

	@Test
	void preferVisibleFallsBackToBuriedBlocksInsideSolidRock() {
		FakeWorld world = solidCube(-6, 6);
		BlockRemover.Settings prefer = new BlockRemover.Settings(3, 30, Set.of(), false, Visibility.PREFER, 0);
		BlockRemover.Result result = BlockRemover.removeBlocks(world, 0, 0, 0, 20, prefer, new Random(5));
		assertEquals(20, result.removed());
	}

	@Test
	void preferVisibleChoosesAVisibleBlockWhenOneIsFound() {
		FakeWorld world = solidCube(-3, 3);
		BlockRemover.Settings prefer = new BlockRemover.Settings(4, 60, Set.of(), false, Visibility.PREFER, 0);
		BlockRemover.removeBlocks(world, 0, 0, 0, 1, prefer, new Random(2));
		assertEquals(1, world.cleared.size());
		assertTrue(world.hiddenCleared.isEmpty());
	}

	@Test
	void blocksCloserThanMinDistanceAreNeverRemoved() {
		FakeWorld world = solidCube(-8, 8);
		int minDistance = 5;
		BlockRemover.Settings settings = new BlockRemover.Settings(8, 10, Set.of(), false, Visibility.ANY, minDistance);
		BlockRemover.removeBlocks(world, 0, 0, 0, 3000, settings, new Random(21));
		assertFalse(world.cleared.isEmpty());
		for (String key : world.cleared) {
			String[] parts = key.split(",");
			int x = Integer.parseInt(parts[0]);
			int y = Integer.parseInt(parts[1]);
			int z = Integer.parseInt(parts[2]);
			assertTrue(x * x + y * y + z * z >= minDistance * minDistance, "too close: " + key);
		}
	}

	@Test
	void blocksAtExactlyMinDistanceMayBeRemoved() {
		FakeWorld world = new FakeWorld();
		world.put(5, 0, 0, "minecraft:stone");
		BlockRemover.Settings settings = new BlockRemover.Settings(6, 20000, Set.of(), false, Visibility.ANY, 5);
		BlockRemover.Result result = BlockRemover.removeBlocks(world, 0, 0, 0, 1, settings, new Random(8));
		assertEquals(1, result.removed());
	}

	@Test
	void obsidianIsCountedButNotCleared() {
		FakeWorld world = new FakeWorld();
		world.put(3, 0, 0, "minecraft:obsidian");
		BlockRemover.Settings settings = new BlockRemover.Settings(
				4, 20000, ProtectedBlocks.merged(Set.of()), false, Visibility.PREFER, 0);
		BlockRemover.Result result = BlockRemover.removeBlocks(world, 0, 0, 0, 1, settings, new Random(8));
		assertEquals(1, result.removed(), "obsidian must use up the removal");
		assertTrue(world.cleared.isEmpty(), "obsidian must stay in the world");
		assertEquals("minecraft:obsidian", world.blockId(3, 0, 0));
	}

	@Test
	void waterIsCountedButNotCleared() {
		FakeWorld world = new FakeWorld();
		for (int x = -3; x < 3; x++) {
			for (int y = -3; y < 3; y++) {
				for (int z = -3; z < 3; z++) {
					world.put(x, y, z, "minecraft:water");
				}
			}
		}
		BlockRemover.Settings settings = new BlockRemover.Settings(
				4, 30, ProtectedBlocks.merged(Set.of()), false, Visibility.PREFER, 0);
		BlockRemover.Result result = BlockRemover.removeBlocks(world, 0, 0, 0, 50, settings, new Random(4));
		assertEquals(50, result.removed(), "each request must use up one removal");
		assertTrue(world.cleared.isEmpty(), "water must stay in the world");
		assertEquals(6 * 6 * 6, world.blocks.size(), "no water may be taken out of the world");
	}

	@Test
	void solidBlockNextToWaterIsStillClearedWhileWaterStays() {
		FakeWorld world = new FakeWorld();
		world.put(3, 0, 0, "minecraft:water");
		world.put(3, 1, 0, "minecraft:sand");
		BlockRemover.Settings settings = new BlockRemover.Settings(
				4, 20000, ProtectedBlocks.merged(Set.of()), false, Visibility.ANY, 0);
		BlockRemover.Result result = BlockRemover.removeBlocks(world, 0, 0, 0, 200, settings, new Random(6));
		assertTrue(world.cleared.contains(FakeWorld.key(3, 1, 0)), "sand must be cleared");
		assertEquals("minecraft:water", world.blockId(3, 0, 0), "water must stay");
		assertEquals(200, result.removed(), "water hits keep counting after the sand is gone");
	}

	@Test
	void multiBlockPartsAreNeverRemoved() {
		FakeWorld world = new FakeWorld();
		world.put(0, 0, 0, "minecraft:oak_door");
		world.put(0, 1, 0, "minecraft:oak_door");
		world.multiBlock.add(FakeWorld.key(0, 0, 0));
		world.multiBlock.add(FakeWorld.key(0, 1, 0));
		BlockRemover.Result result = BlockRemover.removeBlocks(world, 0, 0, 0, 5,
				new BlockRemover.Settings(1, 50, Set.of(), false, Visibility.ANY, 0), new Random(11));
		assertEquals(0, result.removed());
		assertTrue(world.cleared.isEmpty());
	}

	@Test
	void fluidContainingBlockIsCountedNotCleared() {
		FakeWorld world = new FakeWorld();
		world.put(0, 0, 0, "minecraft:seagrass");
		world.fluid.add(FakeWorld.key(0, 0, 0));
		BlockRemover.Result result = BlockRemover.removeBlocks(world, 0, 0, 0, 1,
				new BlockRemover.Settings(1, 200, Set.of(), false, Visibility.ANY, 0), new Random(12));
		assertEquals(1, result.removed());
		assertTrue(world.cleared.isEmpty());
		assertEquals("minecraft:seagrass", world.blockId(0, 0, 0));
	}

	@Test
	void unbreakableBlocksStayWhenProtected() {
		FakeWorld world = new FakeWorld();
		world.put(0, 0, 0, "minecraft:reinforced_deepslate");
		BlockRemover.Result result = BlockRemover.removeBlocks(world, 0, 0, 0, 1,
				new BlockRemover.Settings(1, 200, ProtectedBlocks.merged(Set.of()), false, Visibility.ANY, 0),
				new Random(13));
		assertEquals(0, result.removed());
		assertTrue(world.cleared.isEmpty());
	}
}
