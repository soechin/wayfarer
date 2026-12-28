package wayfarer.core.building;

import wayfarer.core.nav.Pos;

import java.util.Iterator;
import java.util.Map;
import java.util.function.BiPredicate;
import java.util.function.BooleanSupplier;
import java.util.function.ToIntBiFunction;

/**
 * Where to go next. All of the blocks have to be placed at some time, so it does not make the way to a place any shorter that many can be placed from there:
 * whoever left the last few behind for them would have to come back. What they do there once for all of these blocks counts less for each of them, though.
 *
 * @param place  where the player goes
 * @param higher on how many helper blocks they stand there
 */
public record StandChoice(Pos place, int higher) {
	/**
	 * Estimated: how many ticks it takes to get to work in another place besides the way there. Whoever has the choice between two places side by side goes to
	 * the one from which more can be placed.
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

		/** How many ticks the way to it takes and for each block what else it takes to get to work there, or infinitely many when there is none. */
		public double least() {
			return least;
		}

		/** Looks at one place; answers whether one that is farther away can still be better. */
		private boolean look(Map.Entry<Pos, Double> way) {
			if (way.getValue() >= least) return false;
			Pos place = way.getKey();
			for (int higher = 0; higher <= highest; higher++) {
				int blocks = count.applyAsInt(place, higher);
				double ticks = way.getValue() + (BEGIN + higher * each) / blocks;
				if (blocks == 0 || ticks >= least || !proves.test(place, higher)) continue;
				best = new StandChoice(place, higher);
				least = ticks;
			}
			return true;
		}
	}
}
