package io.github.dariusgm.entropy.core;

/**
 * The world operations the block remover needs. Implemented by the Minecraft adapter at runtime
 * and by a fake grid in unit tests.
 */
public interface BlockAccess {

	/** False for positions outside build height or in chunks that are not loaded. */
	boolean isAvailable(int x, int y, int z);

	boolean isAir(int x, int y, int z);

	/** Registry id of the block at the position, for example {@code minecraft:stone}. */
	String blockId(int x, int y, int z);

	/**
	 * True if at least one of the six neighbours is air or a fluid, i.e. the block can be seen from
	 * outside. Neighbours in unloaded chunks do not count.
	 */
	boolean isExposed(int x, int y, int z);

	boolean hasBlockEntity(int x, int y, int z);

	void removeBlockEntity(int x, int y, int z);

	/** Sets the block to air without triggering neighbour updates. */
	void clearBlock(int x, int y, int z);
}
