package wayfarer.client.mining;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.LeavesBlock;
import wayfarer.client.nav.Walking;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Moves;
import wayfarer.core.nav.Pos;

/**
 * The blocks the client knows, for one who walks around a vein or a tree. Design choice: it leads only where the player can walk back, so never further
 * down than a jump gets them up again, around doors, and not over leaves, which go once the logs are gone. Cost: what can only be reached over those
 * counts as out of reach. Whoever got into water gets out of it wherever they can. Client thread only.
 */
final class MineGrid implements Grid {
	private final LocalPlayer player;
	private final Grid blocks;
	/** Who stands on leaves already gets down from them. */
	private final BlockPos under;

	MineGrid(LocalPlayer player) {
		this.player = player;
		blocks = Walking.around(player).withoutDoorways();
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
	public double delay(Pos before, Pos place, Pos next) {
		return swims(place) || Moves.canClimb(place(next), place(place)) ? 0 : Double.POSITIVE_INFINITY;
	}
}
