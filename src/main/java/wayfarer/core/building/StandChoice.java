package wayfarer.core.building;

import wayfarer.core.nav.Pos;

import java.util.Map;
import java.util.function.BiPredicate;
import java.util.function.ToIntBiFunction;

/**
 * Where to go next: to where it takes the least time for each block that can be placed from there.
 *
 * @param place  where the player goes
 * @param higher on how many helper blocks they stand there
 */
public record StandChoice(Pos place, int higher) {
	/**
	 * Design choice: a place from which so many can be placed is as good as one with more. Measured with three buildings of 212 to 288 blocks: with 64 they
	 * took 6,590 game ticks together, and with 16 they took 6,910. Cost: the way to an even better place farther away is not taken. Without a limit, the
	 * search would look at every place around a large building.
	 */
	static final int ENOUGH = 64;
	/**
	 * How many ticks it counts to go to another place besides the way there, so that one right beside for a single block is not the best. Measured with the
	 * same buildings: 6,520 game ticks with 10, and 6,590 with 20.
	 */
	static final int BEGIN = 10;

	/**
	 * The best place, or null when there is none.
	 *
	 * @param places  how many ticks the way to each takes, the nearest first
	 * @param highest on how many helper blocks the player can stand
	 * @param each    how many ticks it takes to place one of these and to take it away again
	 * @param count   how many blocks can be placed from there, as far as that can be told quickly
	 * @param proves  whether one of them really can be, which takes longer to find out
	 */
	public static StandChoice best(Map<Pos, Double> places, int highest, double each, ToIntBiFunction<Pos, Integer> count, BiPredicate<Pos, Integer> proves) {
		StandChoice best = null;
		double least = Double.POSITIVE_INFINITY;
		for (Map.Entry<Pos, Double> way : places.entrySet()) {
			Pos place = way.getKey();
			for (int higher = 0; higher <= highest; higher++) {
				double ticks = way.getValue() + BEGIN + higher * each;
				if (ticks / ENOUGH >= least) {
					if (higher == 0) return best;
					break;
				}
				int blocks = Math.min(ENOUGH, count.applyAsInt(place, higher));
				if (blocks == 0 || ticks / blocks >= least || !proves.test(place, higher)) continue;
				best = new StandChoice(place, higher);
				least = ticks / blocks;
			}
		}
		return best;
	}
}
