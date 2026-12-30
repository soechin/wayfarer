package wayfarer.core.nav;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * The moves of a player who gets out of water, or out of lava, in which they swim in the same way, but slower: straight up to the surface, along it to the next block of water, and onto the shore. In a
 * waterfall it is also straight down, to the water at its foot, and below a ladder it is up onto that, see {@link Climb}. No route leads into water from the
 * shore. Design choice: nobody dives anywhere else.
 * Cost: there is no way out from under a ceiling, such as ice.
 */
final class Swim {
	// The numbers are those for water. In lava every way takes about 3 to 5 times as long, whichever shore it leads to, so the nearest one is the same.
	/** Vanilla: how much speed is left after a tick in water, up and down as well as to a side ({@code Fluid.getDrag}, which {@code Fluids} sets to 0.8f). */
	private static final double DRAG = 0.8;
	/** Vanilla: the speed that a tick of the walking keys adds in water ({@code LivingEntity.travelInWater}, 0.02f). */
	private static final double PUSH = 0.02 * Body.INPUT_SCALE;
	/** Vanilla: the upward speed that a tick of jump adds in water ({@code LivingEntity.jumpInLiquid}). */
	private static final double LIFT = 0.04;
	/** Vanilla: the part of the gravity that is left in water ({@code LivingEntity.getFluidFallingAdjustedMovement}). */
	private static final double WEIGHT = Body.GRAVITY / 16;
	/** Derived: ticks to swim one block at full speed, at 0.0196 / (1 - 0.8) blocks per tick (10.2). */
	static final double ALONG = (1 - DRAG) / PUSH;
	/** Derived: ticks to rise one block at full speed, at 0.035 / (1 - 0.8) blocks per tick (5.7). */
	static final double UP = (1 - DRAG) / (LIFT - WEIGHT);
	/**
	 * Derived: ticks to dive one block at full speed, at 0.045 / (1 - 0.8) blocks per tick (4.4). Vanilla: sneak adds as much downward as jump does upward
	 * ({@code LivingEntity.goDownInWater}). Beside a wall a waterfall carries the player down even faster ({@code FlowingFluid.getFlow}).
	 */
	static final double DOWN = (1 - DRAG) / (LIFT + WEIGHT);

	private Swim() {
	}

	/** The moves away from {@code from}, which is in water. */
	static List<Moves.Move> from(Grid grid, Pos from) {
		Pos above = from.up(1);
		boolean atSurface = isFree(grid, above);
		List<Moves.Move> out = new ArrayList<>();
		Pos below = from.down(1);
		// Also from the stream that runs over the edge, and into the lake that the waterfall ends in.
		if (grid.swims(below) && (falls(grid, from) || falls(grid, below))) out.add(new Moves.Move(below, -1, DOWN));
		if (grid.swims(above) || grid.hangs(above)) out.add(new Moves.Move(above, 1, UP));
		else if (!atSurface) return out;
		for (Pos side : from.beside()) {
			// Also from the foot of a waterfall, which is no surface itself.
			if (grid.swims(side) && isFree(grid, side.up(1))) out.add(new Moves.Move(side, 0, ALONG));
			Place shore = shore(grid, from, side);
			if (shore != null) out.add(new Moves.Move(shore.pos(), shore.floor() - from.y(), ALONG));
		}
		return out;
	}

	/**
	 * The place to stand that a swimmer gets onto from the water beside it, or null when that is not at the surface or there is none: on the block
	 * that is as high as the water, or on one that is lower. Vanilla: whoever swims against a block is lifted by about a block ({@code LivingEntity.jumpOutOfFluid}), so one that is higher is a
	 * wall. The body has to have room at the height of the water, on both sides of the edge. Where the water is only one block deep the player
	 * stands on the bottom, and does not have to get higher than the shore, as in a flooded tunnel.
	 */
	static Place shore(Grid grid, Pos from, Pos side) {
		if (!isFree(grid, from.up(1))) return null;
		double surface = from.y() + 1;
		boolean stands = grid.cell(from.down(1)).top() == 1;
		return Stream.of(side.up(1), side).map(grid::place).filter(place -> place != null && place.floor() <= surface).findFirst().filter(place -> {
			double feet = stands ? place.floor() : surface;
			boolean rises = feet + Body.HEIGHT > surface + 1;
			return (!rises || isFree(grid, from.up(2))) && place.room(feet).stream().allMatch(p -> isFree(grid, p));
		}).orElse(null);
	}

	private static boolean falls(Grid grid, Pos p) {
		return grid.cell(p).kind() == Cell.Kind.WATERFALL;
	}

	/** Not in a doorway either, because its leaf could be in the way. A ladder is not, because what it hangs on is. */
	private static boolean isFree(Grid grid, Pos p) {
		Cell cell = grid.cell(p);
		return cell.kind() == Cell.Kind.OPEN || cell.isClimbable();
	}
}
