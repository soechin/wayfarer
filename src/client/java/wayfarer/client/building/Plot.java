package wayfarer.client.building;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.Box;

/** A piece of the world with work to do in it. It looks anew each time. Client thread only. */
abstract class Plot {
	final LocalPlayer player;

	Plot(LocalPlayer player) {
		this.player = player;
	}

	/** What the work takes up. */
	abstract Box box();

	/** What the place means for walking once the work there is done. */
	abstract Cell cell(Pos place);

	BlockState state(Pos place) {
		return player.level().getBlockState(BlockSurroundings.at(place));
	}

	/** Whether there is a block to place others against. */
	boolean isSolid(Pos place) {
		BlockState there = state(place);
		return !there.canBeReplaced() && !there.getShape(player.level(), BlockSurroundings.at(place)).isEmpty();
	}

	/** Whether something is there that keeps blocks out and may go away, such as a mob. */
	boolean isOccupied(Pos place) {
		return !player.level().getEntities(player, new AABB(BlockSurroundings.at(place)), entity -> entity.blocksBuilding).isEmpty();
	}

	/** Whether water or lava is there or beside it, so that whoever takes a block away there lets it flow. */
	boolean isWet(Pos place) {
		BlockPos at = BlockSurroundings.at(place);
		return BlockPos.betweenClosedStream(at.offset(-1, -1, -1), at.offset(1, 1, 1)).filter(near -> near.distManhattan(at) <= 1)
			.anyMatch(near -> !player.level().getFluidState(near).isEmpty());
	}
}
