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
			cleared.add(key(x, y, z));
			blocks.remove(key(x, y, z));
		}
	}

	private static BlockRemover.Settings settings(int radius, int attempts, boolean deleteBe, String... protectedIds) {
		return new BlockRemover.Settings(radius, attempts, Set.of(protectedIds), deleteBe, Set.of());
	}

	private static BlockRemover.Settings settingsWithConsumed(int radius, int attempts, String... consumedIds) {
		return new BlockRemover.Settings(radius, attempts, Set.of(), false, Set.of(consumedIds));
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

	@Test
	void waterIsCountedButNotCleared() {
		FakeWorld world = new FakeWorld();
		for (int x = -2; x < 2; x++) {
			for (int y = -2; y < 2; y++) {
				for (int z = -2; z < 2; z++) {
					world.put(x, y, z, "minecraft:water");
				}
			}
		}
		BlockRemover.Result result = BlockRemover.removeBlocks(world, 0, 0, 0, 12,
				settingsWithConsumed(2, 10, "minecraft:water"), new Random(8));
		assertEquals(12, result.removed(), "each request must use up one removal");
		assertTrue(world.cleared.isEmpty(), "water must stay in the world");
		assertEquals(64, world.blocks.size(), "no block may be taken out of the world");
	}

	@Test
	void obsidianIsCountedButNotCleared() {
		FakeWorld world = new FakeWorld();
		world.put(0, 0, 0, "minecraft:obsidian");
		BlockRemover.Result result = BlockRemover.removeBlocks(world, 0, 0, 0, 1,
				settingsWithConsumed(1, 200, "minecraft:obsidian"), new Random(9));
		assertEquals(1, result.removed());
		assertEquals("minecraft:obsidian", world.blockId(0, 0, 0));
		assertTrue(world.cleared.isEmpty());
	}

	@Test
	void consumedBlocksDoNotHideOtherBlocks() {
		FakeWorld world = new FakeWorld();
		for (int x = -1; x <= 1; x++) {
			for (int y = -1; y <= 1; y++) {
				for (int z = -1; z <= 1; z++) {
					world.put(x, y, z, (x + y + z) % 2 == 0 ? "minecraft:water" : "minecraft:stone");
				}
			}
		}
		BlockRemover.Result result = BlockRemover.removeBlocks(world, 0, 0, 0, 10,
				settingsWithConsumed(1, 10, "minecraft:water"), new Random(10));
		assertEquals(10, result.removed());
		assertFalse(world.cleared.isEmpty(), "stone must still be cleared");
		for (String k : world.cleared) {
			String[] p = k.split(",");
			int sum = Integer.parseInt(p[0]) + Integer.parseInt(p[1]) + Integer.parseInt(p[2]);
			assertFalse(Math.abs(sum) % 2 == 0, "cleared a water position: " + k);
		}
	}
}
