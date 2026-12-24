package wayfarer.core.road;

import wayfarer.core.nav.Body;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Danger;
import wayfarer.core.nav.Place;
import wayfarer.core.nav.Pos;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Which blocks have to be placed so that a road has a floor, and a wider one where it hangs. The one place that decides it, for the
 * search and again before each block. It looks only at a place and what is around it, never at the direction of the road, so that the
 * way back does not need more blocks.
 */
final class Paving {
	/**
	 * The ticks that each block takes. Measured in the game, with the walk back into the middle: 11.8 a block on roads with turns and
	 * steps up. Cost: a straight road over a gap counts for more than the 6.5 a block that it takes, because the player sees most of
	 * the sides without leaning out over the edge.
	 */
	static final int TICKS = 12;

	/** Derived: how many blocks above its floor a road needs where it goes up or down: 2 for the body, and 1 for the jump. */
	static final int ROOM = (int) Math.ceil(Body.HEIGHT) + Body.CLIMB;

	private final Ground ground;
	private final Set<Obstacle> obstacles;
	/** The world as it is, without anything dug. */
	private final CaveIn now;

	/** @param obstacles where to add why a floor cannot be placed */
	Paving(Ground ground, Set<Obstacle> obstacles) {
		this.ground = ground;
		this.obstacles = obstacles;
		now = new CaveIn(ground, Set.of());
	}

	/**
	 * The blocks to place so that {@code to}, a place beside {@code from} without a floor, gets one, in this order; none if it cannot
	 * get one from there. Never for a step down: measured in the game, whoever has just walked to the edge does not see where to
	 * place that block, 12 times out of 16.
	 */
	List<Pos> floor(Place from, Pos to) {
		List<Pos> blocks = to.y() < from.pos().y() ? List.of() : upTo(from, to.down(1));
		for (Pos block : blocks) {
			Material there = ground.material(block);
			if (there.free()) continue;
			if (there.fluid()) obstacles.add(Obstacle.FLUID);
			return List.of();
		}
		if (blocks.isEmpty() || !isLoose(from)) return blocks;
		obstacles.add(Obstacle.LOOSE);
		return List.of();
	}

	/** The block, after the one below it if that is needed to place it against. */
	private List<Pos> upTo(Place from, Pos block) {
		if (isInReach(from, block)) return List.of(block);
		Pos below = block.down(1);
		return isBesideFloor(from, below) ? List.of(below, block) : List.of();
	}

	/**
	 * The blocks to place around the floor of {@code place}, so that a hit does not throw the player off: on each of the four sides
	 * where they would fall deep or into something that hurts, or off a bridge into water. Without blocks there are none.
	 */
	List<Pos> sides(Place place) {
		List<Pos> sides = new ArrayList<>();
		if (ground.blocks() == 0 || isLoose(place)) return sides;
		for (Pos beside : place.pos().beside()) {
			Pos side = beside.down(1);
			if (hangs(place.pos(), beside) && isInReach(place, side) && ground.material(side).free()) sides.add(side);
		}
		return sides;
	}

	/** Whether the block goes into the room above a floor that somebody can stand on. */
	boolean fillsRoom(Pos block) {
		for (int down = 0; down < ROOM; down++) {
			if (ground.standable(block.down(down))) return true;
		}
		return false;
	}

	private boolean hangs(Pos place, Pos beside) {
		if (!ground.open(List.of(beside, beside.up(1)))) return false;
		if (Danger.beside(ground, beside.x(), beside.y(), beside.z()) > 1) return true;
		// Not deep, so something is there. At any height above the water, or a road would go up to need fewer blocks.
		Pos below = beside.down(1);
		while (isOpen(below)) below = below.down(1);
		boolean isBridge = isOpen(place.down(2)) || ground.material(place.down(2)).fluid();
		return isBridge && ground.material(below).fluid();
	}

	private boolean isOpen(Pos pos) {
		return ground.cell(pos).kind() == Cell.Kind.OPEN;
	}

	/** Whether a player in that place sees a full block to place {@code block} against: the one below it, or the one they stand on. */
	private boolean isInReach(Place from, Pos block) {
		return ground.cell(block.down(1)).top() == 1 || isBesideFloor(from, block);
	}

	/**
	 * Whether the block is at the same height as the full block that the place has for a floor. Measured in the game: on a partial
	 * block, such as soul sand, the player cannot lean out over the edge far enough to place one there.
	 */
	private static boolean isBesideFloor(Place place, Pos block) {
		return place.ground().top() == 1 && block.y() == place.pos().y() - 1;
	}

	/** Whether the floor of the place is a falling block over nothing, which comes down as soon as a block is placed beside it. */
	private boolean isLoose(Place place) {
		return now.isLoose(place.pos().down(1));
	}
}
