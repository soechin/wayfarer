package wayfarer.client.road;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.LeavesBlock;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Fumes;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;

/**
 * Some blocks for one who works at a tree and does not walk over its leaves, which go once the logs are gone. Cost: what can only be reached over those
 * counts as out of reach. Client thread only.
 */
public final class OffLeaves implements Grid {
	private final LocalPlayer player;
	private final Grid blocks;
	/** Who stands on leaves already gets down from them. */
	private final BlockPos under;

	public OffLeaves(LocalPlayer player, Grid blocks) {
		this.player = player;
		this.blocks = blocks;
		under = player.getOnPos();
	}

	@Override
	public Cell cell(int x, int y, int z) {
		Cell cell = blocks.cell(x, y, z);
		if (cell.kind() != Cell.Kind.FLOOR) return cell;
		BlockPos at = new BlockPos(x, y, z);
		return player.level().getBlockState(at).getBlock() instanceof LeavesBlock && !at.equals(under) ? Cell.AVOID : cell;
	}

	@Override
	public boolean hurts(int x, int y, int z) {
		return blocks.hurts(x, y, z);
	}

	@Override
	public Fumes breath() {
		return blocks.breath();
	}

	@Override
	public boolean allows(Pos place, Pos next) {
		return blocks.allows(place, next);
	}

	@Override
	public double delay(Pos before, Pos place, Pos next) {
		return blocks.delay(before, place, next);
	}

	@Override
	public boolean sparesHealth() {
		return blocks.sparesHealth();
	}
}
