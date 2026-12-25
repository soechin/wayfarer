package wayfarer.client.mining;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.breaking.Tools;
import wayfarer.client.road.NaturalDigging;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.ItemFlight;
import wayfarer.client.world.Sight;
import wayfarer.core.breaking.ToolChoice;
import wayfarer.core.mining.Lode;
import wayfarer.core.nav.Body;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Motion;
import wayfarer.core.nav.Pos;
import wayfarer.core.road.NaturalBlocks;

import java.util.function.Predicate;

/** What the player gets at from where they stand, or would stand. Client thread only. */
final class Access {
	/**
	 * Derived: whoever is inside a place with the whole body, as {@link Motion#isInside} tells, is at most so far off its middle to each side, 0.2. What is
	 * reached from the middle although it is so much smaller on each side is reached from everywhere in the place.
	 */
	private static final double OFF_MIDDLE = 0.5 - Body.HALF_WIDTH;
	/** Design choice: how many blocks one behind the other are looked at to find the one to begin with. Cost: with more in front, a block counts as hidden. */
	private static final int IN_FRONT = 4;

	private final LocalPlayer player;
	private final Lode lode;
	private final Predicate<Pos> stays;

	/** @param stays which blocks are not dug whatever they are in front of */
	Access(LocalPlayer player, Lode lode, Predicate<Pos> stays) {
		this.player = player;
		this.lode = lode;
		this.stays = stays;
	}

	/** Where the eyes are when the player stands in the middle of that place, or on so many blocks there. */
	Vec3 eyes(Grid grid, Pos place, int higher) {
		return feet(grid, place).add(0, higher + player.getEyeHeight(Pose.STANDING), 0);
	}

	private static Vec3 feet(Grid grid, Pos place) {
		return new Vec3(place.x() + 0.5, grid.floor(place), place.z() + 0.5);
	}

	/** Whether the hand gets so far for sure, whatever is in between. Much faster than to look. */
	boolean reaches(Vec3 eye, Pos block) {
		return new AABB(BlockSurroundings.at(block)).inflate(-OFF_MIDDLE, 0, -OFF_MIDDLE).distanceToSqr(eye) < Mth.square(player.blockInteractionRange());
	}

	/**
	 * What to dig next to get at a block with the eyes there: the block itself when it can be seen, or a natural one in front of it. Null when it cannot be
	 * got at like that.
	 *
	 * @param floor what the player stands on, which is neither of the two
	 */
	BlockPos toDig(Vec3 eye, Pos block, Pos floor) {
		BlockPos dig = BlockSurroundings.at(block);
		for (int i = 0; i <= IN_FRONT && dig != null; i++) {
			if (dig.equals(BlockSurroundings.at(floor)) || i > 0 && !mayDig(dig)) return null;
			Sight sight = Sight.from(player, eye, dig);
			if (sight.aim() != null) return dig;
			dig = sight.blocker();
		}
		return null;
	}

	private boolean mayDig(BlockPos inFront) {
		return isNatural(player.level().getBlockState(inFront)) && !stays.test(BlockSurroundings.pos(inFront));
	}

	/** Whether such a block may be dug when it is in the way: a natural one or one of the same kind, but no ore that would be wasted. */
	boolean isNatural(BlockState state) {
		String id = BlockSurroundings.id(state);
		return (lode.has(id) || NaturalDigging.isNatural(state))
			&& (Lode.of(id) == null || Tools.outcome(player, state, player.blockPosition()) == ToolChoice.Outcome.DROPS);
	}

	/** Whether what lies on that block lies up in a tree or a huge fungus: it is a part of one, or something natural on one, such as moss. */
	boolean isInTree(Pos block) {
		return isOfTree(block) || isOfTree(block.down(1)) && isNatural(player.level().getBlockState(BlockSurroundings.at(block)));
	}

	private boolean isOfTree(Pos block) {
		String id = BlockSurroundings.id(player.level().getBlockState(BlockSurroundings.at(block)));
		return NaturalBlocks.LOGS.contains(id) || NaturalBlocks.TREES.contains(id);
	}

	/** Whether an item there comes to a player who stands in that place, wherever in it. */
	boolean picksUp(Grid grid, Pos place, AABB item) {
		AABB body = player.getDimensions(Pose.STANDING).makeBoundingBox(feet(grid, place));
		return ItemFlight.pickup(body.inflate(-OFF_MIDDLE, 0, -OFF_MIDDLE)).intersects(item);
	}
}
