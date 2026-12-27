package wayfarer.client.road;

import net.minecraft.client.player.LocalPlayer;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.road.Flooring;

import java.util.Optional;

/** What the player has with them to make a floor of. Client thread only. */
public final class RoadBlocks {
	private RoadBlocks() {
	}

	/** Id of the block that the player carries to place at {@code floor}, if there is any, see {@link Flooring}. */
	public static Optional<String> at(LocalPlayer player, Grid grid, Pos floor) {
		return Flooring.block(grid, floor, pos -> BlockSurroundings.id(player.level().getBlockState(BlockSurroundings.at(pos))),
			id -> Carried.toPlace(player, Carried.item(id)) > 0);
	}
}
