package wayfarer.client.building;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.core.building.WaysOut;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.Box;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/** A piece of the world with work to do in it. It looks anew each time. Client thread only. */
abstract class Plot {
	final LocalPlayer player;

	Plot(LocalPlayer player) {
		this.player = player;
	}

	/**
	 * The error when a part of the box is where the world has no blocks, or null.
	 *
	 * @param what what the AI has named that takes up the box
	 */
	static ToolResult outsideWorld(LocalPlayer player, String what, Box box) {
		if (Stream.of(new BlockPos(box.x1(), box.y1(), box.z1()), new BlockPos(box.x2(), box.y2(), box.z2())).allMatch(player.level()::isInWorldBounds)) return null;
		return ToolResult.error(ErrorCode.INVALID_ARGUMENT, what + " reaches outside the world");
	}

	/** What the work takes up. */
	abstract Box box();

	/** Whether a player at that place has not got away from the work yet. */
	boolean isWithin(Pos place) {
		return WaysOut.isAt(box(), place);
	}

	/** What the place means for walking once the work there is done, with the other place that this takes up as well, such as that of the second half of a door. */
	abstract Map<Pos, Cell> cells(Pos place);

	/**
	 * The hoppers into which nothing may fall from a helper block, those that are still to come as well. Where the work itself is to dig, there are none: what it
	 * digs over a hopper falls into it, too.
	 */
	Set<Pos> hoppers() {
		return Set.of();
	}

	/** Whether a way that is to be left open for as long as there is something to do goes through there: a doorway whose door the player does not open. */
	boolean bars(Pos place) {
		return false;
	}

	/** How clicks turn the block that is to be placed there, or null when that is all the same. */
	Turning turning(Pos place) {
		return null;
	}

	/** Whether the block is there that is to stay in that place. */
	boolean isDone(Pos place) {
		return false;
	}

	BlockState state(Pos place) {
		return player.level().getBlockState(BlockSurroundings.at(place));
	}

	/** Whether there is a block to place others against. */
	boolean isSolid(Pos place) {
		BlockState there = state(place);
		return !there.canBeReplaced() && !there.getShape(player.level(), BlockSurroundings.at(place)).isEmpty();
	}

	/** Whether there are full blocks on all sides of it, so that nobody sees it from anywhere. */
	boolean isBuried(Pos place) {
		BlockPos at = BlockSurroundings.at(place);
		return Stream.of(Direction.values()).map(at::relative).allMatch(side -> Block.isShapeFullBlock(player.level().getBlockState(side).getShape(player.level(), side)));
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

	/** Id of the water or lava next to it, or null. */
	String beside(BlockPos at) {
		for (Direction side : Direction.values()) {
			String fluid = BlockSurroundings.name(player.level().getFluidState(at.relative(side)));
			if (fluid != null) return fluid;
		}
		return null;
	}

	/** Whether there is anything now above a player who stands there, however far up. */
	boolean isCovered(Pos place) {
		return player.level().getHeight(Heightmap.Types.MOTION_BLOCKING, place.x(), place.z()) > place.y() + 2;
	}

	/** Whether a block is there when the work is done that nobody can walk through. */
	boolean fills(Pos place) {
		return false;
	}
}
