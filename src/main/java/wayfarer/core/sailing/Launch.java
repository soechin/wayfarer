package wayfarer.core.sailing;

import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Moves;
import wayfarer.core.nav.Pos;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** From where somebody puts a boat onto the water and gets into it. */
public final class Launch {
	/**
	 * Derived: from 2 blocks above the water, the nearest point of the boat is 2.5 blocks below the eyes and less than 1 block to the side, which is in reach. Vanilla:
	 * {@code Attributes.ENTITY_INTERACTION_RANGE}, 3. One block higher it is out of reach.
	 */
	private static final int HIGHEST = 2;
	/** Design choice: a call walks as far as it rows at most, so that there is time left for that. Cost: who lives farther away from the water walks nearer to it first. */
	private static final double LONGEST_WALK = Voyage.FARTHEST * Moves.ticks(0);
	private static final int[][] SIDES = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};

	private Launch() {
	}

	/**
	 * Where a boat can begin whose player gets to these places: beside each, with its middle on a corner of the block next to it. The two blocks above the water are open,
	 * see {@link Water}, but what grows where they stand can still be in the way of a look at it.
	 *
	 * @param places how long it takes to get to each, in game ticks; those that take too long count for nothing
	 */
	public static List<Voyage.Start> from(Map<Pos, Double> places, Waters world) {
		Waters waters = world.remembered();
		List<Voyage.Start> starts = new ArrayList<>();
		places.forEach((place, ticks) -> {
			if (ticks > LONGEST_WALK) return;
			for (int[] side : SIDES) {
				for (int down = 0; down <= HIGHEST; down++) {
					Pos beside = place.offset(side[0], -down, side[1]);
					if (waters.at(beside).carries()) add(starts, place, beside, side, ticks);
				}
			}
		});
		return starts;
	}

	/** Where somebody who swims there comes up, from where they launch it. */
	public static Pos surface(Grid grid, Pos swims) {
		Pos top = swims;
		while (grid.swims(top.up(1))) top = top.up(1);
		return top;
	}

	/** Those with their middle at the far side of the block beside the place. */
	private static void add(List<Voyage.Start> starts, Pos place, Pos beside, int[] side, double ticks) {
		for (int along = 0; along <= 1; along++) {
			int x = side[0] == 0 ? along : (side[0] + 1) / 2;
			int z = side[1] == 0 ? along : (side[1] + 1) / 2;
			starts.add(new Voyage.Start(beside.offset(x, 0, z), place, ticks));
		}
	}

	/** Where one begins that floats already. */
	public static List<Voyage.Start> afloat(Boat boat, int y) {
		int x = (int) Math.floor(boat.x());
		int z = (int) Math.floor(boat.z());
		return Waters.around(new Pos(x + 1, y, z + 1)).map(corner -> new Voyage.Start(corner, null, Math.hypot(corner.x() - boat.x(), corner.z() - boat.z()) * Boat.TICKS)).toList();
	}
}
