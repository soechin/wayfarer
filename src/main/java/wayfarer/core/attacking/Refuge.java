package wayfarer.core.attacking;

import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Moves;
import wayfarer.core.nav.PathFinder.Target;
import wayfarer.core.nav.Pos;

import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/** Where the player goes in a fight: to a mob, behind something, or away from all of them. */
public final class Refuge {
	/**
	 * Design choice: a little farther than the player looks for mobs ({@code Nearby.RADIUS}, 16 blocks), so that they do not stop before they
	 * have got away. From there a zombie needs 9 seconds and a hoglin 5, in which the AI can answer. Cost: a longer way back.
	 */
	private static final double AWAY = 20;
	/** Design choice: how near to a mob the player rather goes around it, which is a little more than it reaches. Cost: detours. */
	private static final double NEAR = 3;
	/** Design choice: how many times as long another way may be. Cost: when it is longer still, they pass right beside the mob. */
	private static final double DEARER_WHEN_NEAR = 5;
	/** Design choice: how many times as long a way out may be that hurts less. Cost: when it is longer still, they take the one that hurts. */
	private static final double DEARER_WHERE_IT_HURTS = 5;
	/**
	 * Design choice: how much of the way to where the AI wants to go counts. Cost: they go up to twice as far as they had to for it, though not past the mobs, see
	 * {@link Away#factor}.
	 */
	private static final double TOWARD = 0.5;
	/** Derived: the player reaches 3 blocks from the eyes, so a mob two blocks away can be hit when it is up to two blocks higher or lower. */
	private static final int BESIDE = 2;
	/** Vanilla: how high the eyes of a player are who stands ({@code Avatar.DEFAULT_EYE_HEIGHT}). */
	private static final double EYES = 1.62;

	private Refuge() {
	}

	/**
	 * A place next to a mob, from which the player can hit it.
	 *
	 * @param height how high it is, as from above the player reaches less far to a low one
	 * @param open   whether nothing like a pane of glass is between that place and the mob
	 */
	public static Target beside(Pos mob, double height, Predicate<Pos> open) {
		return new Beside(mob, height, open);
	}

	/**
	 * A place that none of the mobs is near.
	 *
	 * @param from   where the player is
	 * @param toward where the player would rather be, or null
	 */
	public static Target awayFrom(List<Pos> mobs, Pos from, Goal toward) {
		return new Away(mobs, from, toward);
	}

	/** The next place at which nobody can shoot. */
	public static Target hidden(Predicate<Pos> inSight) {
		return new Hidden(inSight);
	}

	/**
	 * The next place that fits and where nothing hurts. On the way, one that hurts counts more.
	 *
	 * @param middle around which it is
	 * @param least  how far from there it is at least, in blocks
	 * @param most   and at most
	 */
	public static Target around(Pos middle, double least, double most, Predicate<Pos> fits, Predicate<Pos> hurts) {
		return new Around(middle, least, most, fits, hurts);
	}

	/** The nearest to walk to of these places. */
	public static Target oneOf(Set<Pos> places) {
		return new OneOf(places.stream().map(Goal::at).toList());
	}

	private record OneOf(List<Goal> places) implements Target {
		@Override
		public boolean reachedAt(Pos p) {
			return places.stream().anyMatch(place -> place.reachedAt(p));
		}

		@Override
		public double distance(Pos p) {
			return least(place -> place.distance(p));
		}

		@Override
		public double estimate(Pos p) {
			return least(place -> place.estimate(p));
		}

		/** Without any place, none is near. */
		private double least(ToDoubleFunction<Goal> of) {
			return places.stream().mapToDouble(of).min().orElse(Double.MAX_VALUE);
		}
	}

	/** The next place at which nothing happens to them. It keeps in mind at which of those that were tried the least does, for when there is none. */
	public static final class Safest implements Target {
		private final ToDoubleFunction<Pos> harm;
		private Pos best;
		private double least = Double.POSITIVE_INFINITY;

		/** @param harm how much happens to them there, or infinity where they may not stop */
		public Safest(ToDoubleFunction<Pos> harm) {
			this.harm = harm;
		}

		/** The next one to walk to of those at which the least happens, or null when they may stop at none. */
		public Pos best() {
			return best;
		}

		/** How much that is. */
		public double least() {
			return least;
		}

		@Override
		public boolean reachedAt(Pos p) {
			double here = harm.applyAsDouble(p);
			if (here < least) {
				least = here;
				best = p;
			}
			return here == 0;
		}

		@Override
		public double distance(Pos p) {
			return 0;
		}

		@Override
		public double estimate(Pos p) {
			return 0;
		}
	}

	private record Around(Pos middle, double least, double most, Predicate<Pos> fits, Predicate<Pos> hurts) implements Target {
		@Override
		public boolean reachedAt(Pos p) {
			return distance(p) == 0 && fits.test(p) && !hurts.test(p);
		}

		@Override
		public double distance(Pos p) {
			double far = Math.hypot(p.x() - middle.x(), p.z() - middle.z());
			return Math.max(0, Math.max(least - far, far - most));
		}

		@Override
		public double estimate(Pos p) {
			return distance(p) * Moves.ticks(0);
		}

		@Override
		public double factor(Pos p) {
			return hurts.test(p) ? DEARER_WHERE_IT_HURTS : 1;
		}
	}

	private record Beside(Pos mob, double height, Predicate<Pos> open) implements Target {
		@Override
		public boolean reachedAt(Pos p) {
			double above = Math.max(0, p.y() + EYES - mob.y() - height);
			return p.stepsToColumn(mob) <= BESIDE && Math.abs(p.y() - mob.y()) <= BESIDE && Math.hypot(p.stepsToColumn(mob), above) <= FightOdds.PLAYER_REACH
				&& open.test(p);
		}

		@Override
		public double distance(Pos p) {
			return p.stepsToColumn(mob);
		}

		@Override
		public double estimate(Pos p) {
			return Math.max(0, p.stepsToColumn(mob) - BESIDE) * Moves.ticks(0);
		}
	}

	private record Away(List<Pos> mobs, Pos from, Goal toward) implements Target {
		private double nearest(Pos p) {
			return mobs.stream().mapToDouble(mob -> Goal.at(mob).distance(p)).min().orElse(AWAY);
		}

		@Override
		public boolean reachedAt(Pos p) {
			return nearest(p) >= AWAY;
		}

		@Override
		public double distance(Pos p) {
			return AWAY - nearest(p);
		}

		@Override
		public double estimate(Pos p) {
			return toward == null ? 0 : TOWARD * toward.distance(p) * Moves.ticks(0);
		}

		/** What is nearer to a mob than to the player lies behind it or beside it, and to get there they would have to pass it. */
		@Override
		public double factor(Pos p) {
			return nearest(p) < Math.max(NEAR, Goal.at(from).distance(p)) ? DEARER_WHEN_NEAR : 1;
		}
	}

	private record Hidden(Predicate<Pos> inSight) implements Target {
		@Override
		public boolean reachedAt(Pos p) {
			return !inSight.test(p);
		}

		@Override
		public double distance(Pos p) {
			return 0;
		}

		@Override
		public double estimate(Pos p) {
			return 0;
		}
	}
}
