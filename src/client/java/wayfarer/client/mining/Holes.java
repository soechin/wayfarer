package wayfarer.client.mining;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.control.Ready;
import wayfarer.client.placing.Placing;
import wayfarer.client.road.Access;
import wayfarer.client.road.RoadBlocks;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Sight;
import wayfarer.core.mining.MineProgress;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.placing.WantedBlock;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.road.Attempts;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;

/** Where the player has mined a floor, so that a block belongs there again. Client thread only. */
final class Holes {
	/** Placing a block in one of them. */
	record Mending(Pos hole, Ready ready) {
	}

	private final LocalPlayer player;
	private final Access access;
	private final Set<Pos> holes = new HashSet<>();
	private final Attempts attempts = new Attempts();
	/** How it goes with mending alone, so that what is in the way of that does not keep the player from mining. */
	private final MineProgress progress = new MineProgress();

	Holes(LocalPlayer player, Access access) {
		this.player = player;
		this.access = access;
	}

	void add(Pos hole) {
		holes.add(hole);
	}

	/**
	 * Those that are still there and may still be mended, the nearest to that place first; none once several in a row could not be. Gravel can have filled one.
	 */
	List<Pos> open(Grid grid, Pos place) {
		if (progress.isStuck()) return List.of();
		holes.removeIf(hole -> grid.standable(hole.up(1)));
		return holes.stream().filter(attempts::isOpen).sorted(Comparator.comparingDouble(hole -> hole.distance(place))).toList();
	}

	/** Placing a block in the first of them that the player can mend from where they are, or null. */
	Mending fromHere(Grid grid, Pos place, List<Pos> open) {
		for (Pos hole : open) {
			Optional<String> block = isLowEnough(place, hole) && attempts.mayTry(hole, place) ? RoadBlocks.at(player, grid, hole) : Optional.empty();
			if (block.isEmpty()) continue;
			Ready ready = Placing.ready(player, BlockSurroundings.at(hole), new WantedBlock(block.get(), Map.of()));
			if (ready.action() != null) return new Mending(hole, ready);
		}
		return null;
	}

	/** Which places are right to mend one of them from. */
	Predicate<Pos> places(Grid grid, List<Pos> open) {
		return place -> open.stream().anyMatch(hole -> fits(grid, place, hole));
	}

	/** Takes note that none of those for which the place seemed right can be mended from there. */
	void failed(Grid grid, Pos place, List<Pos> open) {
		open.stream().filter(hole -> fits(grid, place, hole)).forEach(hole -> attempts.failed(hole, place, "it is out of sight or reach"));
	}

	void mended() {
		progress.worked();
	}

	/**
	 * Takes note that placing a block in the hole has begun from there and failed. A hole at the edge of what the player sees or reaches can be out of it a
	 * tick later, and is tried from another place. Any other is left. Design choice: not from another place either. To find that out takes 3 seconds
	 * ({@code WaitLimits.BLOCKED}), and what is in the way, such as a mob in the hole, is so from everywhere. Cost: the hole stays although the mob may
	 * leave.
	 */
	void failed(Pos hole, Pos from, ToolResult result) {
		if (result.code() == ErrorCode.CANNOT_REACH) {
			attempts.failed(hole, from, result.reason());
			return;
		}
		attempts.giveUp(hole, result.reason());
		progress.failed();
	}

	/** Whether the player can place a block in the hole from there, as far as that can be told from elsewhere. */
	private boolean fits(Grid grid, Pos place, Pos hole) {
		if (!isLowEnough(place, hole) || !attempts.mayTry(hole, place)) return false;
		// They lean out over the edge of the block they stand on, or jump out of the hole.
		if (hole.beside().contains(place.down(1)) || hole.equals(place)) return true;
		Vec3 eye = access.eyes(grid, place, 0).add(0, player.getEyeHeight(Pose.CROUCHING) - player.getEyeHeight(Pose.STANDING), 0);
		return access.reaches(eye, hole) && Stream.of(Direction.values()).anyMatch(way -> seesSide(eye, BlockSurroundings.at(hole).relative(way), way.getOpposite()));
	}

	/** From further down, the block could close the way out of where the player is. */
	private static boolean isLowEnough(Pos place, Pos hole) {
		return hole.y() <= place.y();
	}

	private boolean seesSide(Vec3 eye, BlockPos block, Direction side) {
		return !player.level().getBlockState(block).canBeReplaced() && !Sight.side(player, eye, block, side).isEmpty();
	}
}
