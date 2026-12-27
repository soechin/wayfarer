package wayfarer.core.building;

import wayfarer.core.nav.Pos;

import java.util.Iterator;
import java.util.Map;
import java.util.function.BiPredicate;
import java.util.function.BooleanSupplier;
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

	/** Looks for the best place, in parts, so that it does not hold up the game when there are many to look at. */
	public static final class Search {
		private final Iterator<Map.Entry<Pos, Double>> places;
		private final int highest;
		private final double each;
		private final ToIntBiFunction<Pos, Integer> count;
		private final BiPredicate<Pos, Integer> proves;
		private StandChoice best;
		private double least = Double.POSITIVE_INFINITY;

		/**
		 * @param places  how many ticks the way to each takes, the nearest first
		 * @param highest on how many helper blocks the player can stand
		 * @param each    how many ticks it takes to place one of these and to take it away again
		 * @param count   how many blocks can be placed from there, as far as that can be told quickly
		 * @param proves  whether one of them really can be, which takes longer to find out
		 */
		public Search(Map<Pos, Double> places, int highest, double each, ToIntBiFunction<Pos, Integer> count, BiPredicate<Pos, Integer> proves) {
			this.places = places.entrySet().iterator();
			this.highest = highest;
			this.each = each;
			this.count = count;
			this.proves = proves;
		}

		/**
		 * Goes on looking; answers whether it is over.
		 *
		 * @param hasTime asked after each place whether to look at another one
		 */
		public boolean goOn(BooleanSupplier hasTime) {
			while (places.hasNext()) {
				if (!look(places.next())) return true;
				if (!hasTime.getAsBoolean()) return false;
			}
			return true;
		}

		/** The best place, or null when there is none. */
		public StandChoice best() {
			return best;
		}

		/** How many ticks it takes there for each block, or infinitely many when there is none. */
		public double least() {
			return least;
		}

		/** Looks at one place; answers whether one that is farther away can still be better. */
		private boolean look(Map.Entry<Pos, Double> way) {
			Pos place = way.getKey();
			for (int higher = 0; higher <= highest; higher++) {
				double ticks = way.getValue() + BEGIN + higher * each;
				if (ticks / ENOUGH >= least) return higher > 0;
				int blocks = Math.min(ENOUGH, count.applyAsInt(place, higher));
				if (blocks == 0 || ticks / blocks >= least || !proves.test(place, higher)) continue;
				best = new StandChoice(place, higher);
				least = ticks / blocks;
			}
			return true;
		}
	}
}
