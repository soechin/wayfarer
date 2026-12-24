package wayfarer.client.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import wayfarer.core.observe.AreaList;
import wayfarer.core.observe.BlockKind;

/** The blocks that the client knows, seen or not, in the words of {@link AreaList}. Use on the client thread only. */
public record AreaBlocks(Level level) implements AreaList.Blocks {
	@Override
	public String at(int x, int y, int z) {
		BlockPos pos = new BlockPos(x, y, z);
		if (!level.isInWorldBounds(pos)) return AreaList.OUTSIDE_WORLD;
		LevelChunk chunk = level.getChunkSource().getChunkNow(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z));
		return chunk == null ? AreaList.NOT_LOADED : kind(chunk.getBlockState(pos));
	}

	/** Vanilla has several kinds of air, which make no difference to a player. */
	private static String kind(BlockState state) {
		if (state.isAir()) return AreaList.AIR;
		return BlockKind.text(BlockSurroundings.id(state), BlockSurroundings.properties(state), BlockSurroundings.properties(state.getBlock().defaultBlockState()));
	}
}
