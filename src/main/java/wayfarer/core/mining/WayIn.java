package wayfarer.core.mining;

import wayfarer.core.nav.Moves;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Region;

import java.util.Comparator;
import java.util.Map;

/** Where to begin a way through the rock: somewhere that the player can walk to, such as in a cave or a tunnel that is there already. */
public final class WayIn {
	/**
	 * How many ticks a step takes that has to be dug. Derived: two blocks and the walk, where a block of stone takes 14 with an iron pickaxe (measured, see
	 * {@code Digging.NEXT_BLOCK}). Cost: with another tool, or on the way down, where a step takes a third block, it is not exact, so that the player walks
	 * a little less or more than is worth it.
	 */
	static final double STEP = 2 * 14 + Moves.ticks(0);

	private WayIn() {
	}

	/**
	 * The place from which the player gets to the target the soonest, when they walk there and dig the rest.
	 *
	 * @param place  where they are, which is the answer when they can walk nowhere
	 * @param region where they can walk to
	 */
	public static Pos to(Pos target, Pos place, Region region) {
		return region.ticks().entrySet().stream().min(Comparator.comparingDouble(way -> way.getValue() + way.getKey().steps(target) * STEP))
			.map(Map.Entry::getKey).orElse(place);
	}
}
