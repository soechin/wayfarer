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
	public static class Search {
		private final Iterator<Map.Entry<Pos, Double>> places;
		private final int highest;
		final double each;
		private final ToIntBiFunction<Pos, Integer> count;
		private final BiPredicate<Pos, Integer> proves;
		private StandChoice best;
		private double least = Double.POSITIVE_INFINITY;
		private double ticks;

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

		/** How many ticks it takes until the player is at work in the best place. */
		public double ticks() {
			return ticks;
		}

		/** Whether a place to which the way takes so many ticks can be better than the best one so far. */
		boolean canBeBetter(double way) {
			return way < least;
		}

		/** On how many helper blocks the player stands at least. */
		int lowest() {
			return 0;
		}

		/** What is the less the better the place is. */
		double cost(double way, int higher, int blocks) {
			return way + (BEGIN + higher * each) / blocks;
		}

		/** Looks at one place; answers whether one that is farther away can still be better. */
		private boolean look(Map.Entry<Pos, Double> way) {
			if (!canBeBetter(way.getValue())) return false;
			Pos place = way.getKey();
			for (int higher = lowest(); higher <= highest; higher++) {
				int blocks = count.applyAsInt(place, higher);
				if (blocks == 0) continue;
				double cost = cost(way.getValue(), higher, blocks);
				if (cost >= least || !proves.test(place, higher)) continue;
				best = new StandChoice(place, higher);
				least = cost;
				ticks = way.getValue() + BEGIN + higher * each;
			}
			return true;
		}
	}

	/**
	 * Looks for the best place for a pillar from which blocks are taken away. Each one takes longer than the way to the next place for one. So what counts is how
	 * many blocks they get at for the time that all of it takes, or they would put one up for each column of a wall.
	 */
	public static final class Pillars extends Search {
		private final double sooner;

		/**
		 * The others are those of {@link Search}.
		 *
		 * @param sooner in how many ticks the player can be at work without a pillar: one that takes longer is none
		 */
		public Pillars(Map<Pos, Double> places, int highest, double each, ToIntBiFunction<Pos, Integer> count, BiPredicate<Pos, Integer> proves, double sooner) {
			super(places, highest, each, count, proves);
			this.sooner = sooner;
		}

		@Override
		boolean canBeBetter(double way) {
			return way + BEGIN + each < sooner;
		}

		@Override
		int lowest() {
			return 1;
		}

		@Override
		double cost(double way, int higher, int blocks) {
			double ticks = way + BEGIN + higher * each;
			return ticks < sooner ? ticks / blocks : Double.POSITIVE_INFINITY;
		}
	}
}
