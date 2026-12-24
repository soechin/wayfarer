package wayfarer.core.attacking;

import wayfarer.core.nav.Ground;
import wayfarer.core.nav.Keys;
import wayfarer.core.nav.Motion;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Stride;
import wayfarer.core.nav.Stride.At;

import java.util.ArrayList;
import java.util.List;

/**
 * Which way the player steps in a fight, against every kind of mob alike. They reach farther than most mobs, and a hit on a mob counts only 10 ticks
 * after the last one. So they hit it as soon as that counts, and walk meanwhile so that it is in their reach by then, but they are not in its reach.
 *
 * <p>For that they try, in thought, to stand and to go each way for a moment, and take what has the best {@link Outlook}.
 */
public final class Footwork {
	/** Derived: until a mob that was just hit can be hit again and that lands, and as long again as it takes to be seen, for one that comes from afar. */
	private static final int TICKS = Weapon.RECOVERY + 2 * (Melee.UNSEEN + 1);
	/** Derived: in so many ticks the player gets nearly as fast as they can, {@code 1 - 0.546^4} = 0.91 of it. */
	static final int RUN_UP = 4;
	/** Derived: how long before a mob comes into reach the player has to begin with this, to be on their way when they hit it. */
	public static final int HEAD_START = RUN_UP + Melee.UNSEEN + Melee.UNTIL_HIT;
	/** For a player without a shield, or who does not stand behind it. */
	public static final int UNGUARDED = Integer.MAX_VALUE;
	/** The angle between two of the eight ways. */
	private static final int TURN = 45;
	private static final int FULL_TURN = 360;

	/**
	 * What matters around the player.
	 *
	 * @param mobs   those that come to them
	 * @param blasts creepers that are about to explode
	 * @param shots  arrows and the like
	 * @param goal   where the player wants to be, or null
	 * @param leaves whether they only want to get there, and not to hit what comes
	 * @param guard  in how many game ticks a shield blocks for a player who stands from now on, or {@link #UNGUARDED}
	 */
	public record Around(List<Melee> mobs, List<Blast> blasts, List<Shot> shots, Goal goal, boolean leaves, int guard) {
		/** Only what comes so soon that they have to begin with something against it now: before that it only takes them out of their way. */
		List<Shot> dueShots() {
			int notice = guard == UNGUARDED ? RUN_UP : ShieldTiming.OPEN;
			return shots.stream().filter(shot -> shot.in() <= notice).toList();
		}
	}

	/** @param within how near to it is near enough */
	public record Goal(double x, double z, double within) {
	}

	/**
	 * What to do in the coming tick.
	 *
	 * @param yaw where to look for it
	 */
	public record Step(Keys keys, double yaw, boolean sprints, boolean jumps) {
		public static final Step NONE = new Step(Keys.NONE, 0, false, false);

		public boolean stands() {
			return keys == Keys.NONE;
		}
	}

	private Footwork() {
	}

	/**
	 * Whether a hit now pushes the mob at least as far away as that of a player who does not sprint.
	 *
	 * @param sprinted whether they sprinted in the last tick
	 * @param off      the angle between where they looked then and the mob, in degrees
	 */
	public static boolean pushesAway(boolean sprinted, double off) {
		return !sprinted || Pursuit.isPushedAway(off);
	}

	/**
	 * The best step for a player who moves like this.
	 *
	 * @param place   where they belong in the grid
	 * @param yaw     where they look, which is at the mob that they fight
	 * @param sprints whether they may sprint; they turn for that, and cannot hit unless they sprint at the mob
	 */
	public static Step best(Ground ground, Pos place, Motion m, double yaw, boolean sprints, Around around) {
		Step best = Step.NONE;
		Outlook brightest = null;
		for (Step step : steps(yaw, sprints)) {
			Stride.Result way = Stride.of(ground, place, m, step.keys(), step.yaw(), step.sprints(), TICKS);
			if (!step.stands() && !way.goes()) continue;
			Outlook outlook = Outlook.of(way.danger(), new Path(new At(m.x(), m.z()), way.path()), yaw, step, around);
			if (brightest != null && brightest.compareTo(outlook) <= 0) continue;
			brightest = outlook;
			best = new Step(step.keys(), step.yaw(), step.sprints(), way.climbs());
		}
		return best;
	}

	/** To stand comes first and to sprint last, so that the player does no more than is needed. */
	private static List<Step> steps(double yaw, boolean sprints) {
		List<Step> steps = new ArrayList<>();
		for (Keys keys : Keys.values()) steps.add(new Step(keys, yaw, false, false));
		if (sprints) for (int turn = 0; turn < FULL_TURN; turn += TURN) steps.add(new Step(Keys.FORWARD, yaw + turn, true, false));
		return steps;
	}
}
