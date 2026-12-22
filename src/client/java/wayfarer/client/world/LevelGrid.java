package wayfarer.client.world;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Grid;

/** The blocks the client knows, as the path finder sees them. Use on the client thread only. */
public final class LevelGrid implements Grid {
	private final ClientLevel level;
	private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

	public LevelGrid(ClientLevel level) {
		this.level = level;
	}

	@Override
	public Cell cell(int x, int y, int z) {
		// ClientLevel.hasChunk always says yes; the chunk source knows.
		if (!level.getChunkSource().hasChunk(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z))) return Cell.UNLOADED;
		pos.set(x, y, z);
		BlockState state = level.getBlockState(pos);
		return Cell.of(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath(), !state.getFluidState().isEmpty(),
			state.getCollisionShape(level, pos).isEmpty(), state.isCollisionShapeFullBlock(level, pos));
	}
}
