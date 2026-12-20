package io.github.dariusgm.entropy;

import io.github.dariusgm.entropy.core.BlockAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Adapts a {@link ServerLevel} to the world operations used by the block remover. */
final class LevelBlockAccess implements BlockAccess {

	private final ServerLevel level;

	LevelBlockAccess(ServerLevel level) {
		this.level = level;
	}

	@Override
	public boolean isAvailable(int x, int y, int z) {
		BlockPos pos = new BlockPos(x, y, z);
		return !level.isOutsideBuildHeight(pos) && level.isLoaded(pos);
	}

	@Override
	public boolean isAir(int x, int y, int z) {
		return level.getBlockState(new BlockPos(x, y, z)).isAir();
	}

	@Override
	public boolean isExposed(int x, int y, int z) {
		BlockPos pos = new BlockPos(x, y, z);
		for (Direction direction : Direction.values()) {
			BlockPos neighbour = pos.relative(direction);
			if (level.isOutsideBuildHeight(neighbour) || !level.isLoaded(neighbour)) {
				continue;
			}
			BlockState state = level.getBlockState(neighbour);
			if (state.isAir() || !state.getFluidState().isEmpty()) {
				return true;
			}
		}
		return false;
	}

	@Override
	public String blockId(int x, int y, int z) {
		BlockState state = level.getBlockState(new BlockPos(x, y, z));
		return BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
	}

	@Override
	public boolean isMultiBlockPart(int x, int y, int z) {
		BlockState state = level.getBlockState(new BlockPos(x, y, z));
		return state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
				|| state.hasProperty(BlockStateProperties.BED_PART);
	}

	@Override
	public boolean containsFluid(int x, int y, int z) {
		return !level.getBlockState(new BlockPos(x, y, z)).getFluidState().isEmpty();
	}

	@Override
	public boolean hasBlockEntity(int x, int y, int z) {
		return level.getBlockState(new BlockPos(x, y, z)).hasBlockEntity();
	}

	@Override
	public void removeBlockEntity(int x, int y, int z) {
		level.removeBlockEntity(new BlockPos(x, y, z));
	}

	@Override
	public void clearBlock(int x, int y, int z) {
		// UPDATE_CLIENTS only: no neighbour shape or physics updates.
		level.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
	}
}
