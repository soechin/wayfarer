package wayfarer.client.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.attribute.EnvironmentAttributeReader;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;
import java.util.Map;

/**
 * The world as it would be with some blocks changed, for asking vanilla's own rules what would still hold.
 *
 * @param level   the world as it is
 * @param changes what is in some places instead; it grows while {@link Collapse} finds out what else changes with them
 */
record LevelWith(LevelReader level, Map<BlockPos, BlockState> changes) implements LevelReader {
	/** The places where nothing is left that keeps something out: not those of blocks that only changed. */
	List<BlockPos> emptied() {
		return changes.entrySet().stream().filter(change -> change.getValue().isAir() || change.getValue().is(Blocks.WATER))
			.map(Map.Entry::getKey).toList();
	}

	@Override
	public BlockState getBlockState(BlockPos pos) {
		BlockState changed = changes.get(pos);
		return changed != null ? changed : level.getBlockState(pos);
	}

	@Override
	public FluidState getFluidState(BlockPos pos) {
		BlockState changed = changes.get(pos);
		return changed != null ? changed.getFluidState() : level.getFluidState(pos);
	}

	@Override
	public BlockEntity getBlockEntity(BlockPos pos) {
		return changes.containsKey(pos) ? null : level.getBlockEntity(pos);
	}

	/** Vanilla asks this for the blocks that something can collide with, which have to be the changed ones. */
	@Override
	public BlockGetter getChunkForCollisions(int x, int z) {
		return this;
	}

	@Override
	public ChunkAccess getChunk(int x, int z, ChunkStatus status, boolean load) {
		return level.getChunk(x, z, status, load);
	}

	@Override
	@SuppressWarnings("deprecation") // vanilla declares it so, and it has to be there
	public boolean hasChunk(int x, int z) {
		return level.hasChunk(x, z);
	}

	@Override
	public int getHeight(Heightmap.Types type, int x, int z) {
		return level.getHeight(type, x, z);
	}

	@Override
	public int getSkyDarken() {
		return level.getSkyDarken();
	}

	@Override
	public Holder<Biome> getUncachedBiome(int x, int y, int z) {
		return level.getUncachedBiome(x, y, z);
	}

	@Override
	public boolean isClientSide() {
		return level.isClientSide();
	}

	@Override
	public int getSeaLevel() {
		return level.getSeaLevel();
	}

	@Override
	public DimensionType dimensionType() {
		return level.dimensionType();
	}

	@Override
	public RegistryAccess registryAccess() {
		return level.registryAccess();
	}

	@Override
	public FeatureFlagSet enabledFeatures() {
		return level.enabledFeatures();
	}

	@Override
	public EnvironmentAttributeReader environmentAttributes() {
		return level.environmentAttributes();
	}

	@Override
	public LevelLightEngine getLightEngine() {
		return level.getLightEngine();
	}

	@Override
	public WorldBorder getWorldBorder() {
		return level.getWorldBorder();
	}

	@Override
	public List<VoxelShape> getEntityCollisions(Entity entity, AABB box) {
		return level.getEntityCollisions(entity, box);
	}
}
