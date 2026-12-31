package wayfarer.core.sailing;

import wayfarer.core.going.PartWay;
import wayfarer.core.nav.Body;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Place;
import wayfarer.core.nav.Pos;

import java.util.Objects;
import java.util.stream.Stream;

/**
 * Where somebody gets out of a boat.
 *
 * @param pos where they stand then
 * @param up  how high the floor there is above the bottom of the water block beside it
 */
public record Shore(Pos pos, double up) {
	/**
	 * Derived: how high the top of a boat that floats is above the bottom of its water block (1.09, and measured as much). Vanilla: the water stands 8/9 high
	 * ({@code FlowingFluid.getOwnHeight}), and 0.65 of a boat that is 0.5625 high are in it ({@code AbstractBoat.floatBoat}, {@code EntityTypes.OAK_BOAT}).
	 */
	private static final double BOAT_TOP = 8 / 9F + (1 - 0.65) * 0.5625;
	/**
	 * Derived: a boat that rises by no more than this in a tick, or that is no more than this below where it comes to rest, does not rise by the 1e-7 blocks from which
	 * on it counts as being inside the player (vanilla {@code Shapes.EPSILON}).
	 */
	private static final double STILL = 1e-8;
	/**
	 * Derived: how many ticks a boat needs to bob up and down once (23.02), and it sinks in half of them. Vanilla: in each tick 0.04 pulls it down, and the water lifts it
	 * by 0.04 / 0.65 for each part of its height of 0.5625 that is in there, then 0.75 of its speed is left ({@code AbstractBoat.floatBoat}).
	 */
	public static final int BOBS = 24;
	/** Derived: from there nobody jumps any higher (2.34). */
	private static final double HIGHEST = BOAT_TOP + Body.JUMP_HEIGHT;
	/** Measured on 20 boats that were broken beside a bank: so high above the bottom of the water block is the top of the item, once somebody can pick it up. */
	private static final double ITEM_TOP = 1.06;
	/** Vanilla: how far below the feet somebody picks something up ({@code Player.aiStep}). */
	private static final double PICKUP = 0.5;

	/**
	 * The one onto which they get out of a boat that floats beside that block, or null when there is none where a walk may end. Vanilla: that is a floor from the
	 * bottom of the water block up to just below two blocks above it ({@code AbstractBoat.getDismountLocationForPassenger}). On a bank that is a whole block higher
	 * than the water they end up on top of the boat instead, and jump onto it from there.
	 *
	 * @param corner on which the middle of the boat is, see {@link Waters}
	 * @param block  beside the water, at its height
	 */
	static Shore beside(Grid land, Pos corner, Pos block) {
		Place place = Stream.of(block.up(1), block, block.up(2)).map(land::place).filter(Objects::nonNull).findFirst().orElse(null);
		if (place == null || !land.standable(place.pos()) || !PartWay.mayStop(land, place.pos())) return null;
		Shore shore = new Shore(place.pos(), place.floor() - block.y());
		return shore.up < 2 || shore.up <= HIGHEST && hasRoomToJump(land, corner, place) ? shore : null;
	}

	/** Whether there is as much room above the boat as above the place. */
	private static boolean hasRoomToJump(Grid land, Pos corner, Place to) {
		return land.open(to.room(to.floor()).stream().flatMap(room -> Waters.around(new Pos(corner.x(), room.y(), corner.z()))).toList());
	}

	/**
	 * Whether they get onto that shore over the top of the boat.
	 *
	 * @param water the height of the water block
	 */
	public static boolean isOverTheTop(Pos shore, int water) {
		return shore.y() - water >= 2;
	}

	/**
	 * Whether the top of a boat holds somebody who presses the key to get out now. The server puts them as high as its top is when it hears of that, and the client lets
	 * the boat bob on until it hears back. When it has risen meanwhile, by however little, it is inside their feet: they sink through its top, count as standing on
	 * nothing and cannot jump. So they get out when it begins to sink.
	 *
	 * @param top   how high its top is above the bottom of the water block
	 * @param rises how far it has risen in the last tick
	 */
	public static boolean holds(double top, double rises) {
		return top >= BOAT_TOP - STILL && rises <= STILL;
	}

	/** Whether somebody there picks up a boat that they break on the water. */
	boolean picksUp() {
		return picksUp(up, 0);
	}

	/**
	 * Whether somebody picks up what floats beside them. From a higher bank nobody does, and who swims after it does not get up there again.
	 *
	 * @param feet  how high their feet are, or NaN for somebody who swims
	 * @param water the height of the water block
	 */
	public static boolean picksUp(double feet, int water) {
		return !(feet - PICKUP >= water + ITEM_TOP);
	}
}
