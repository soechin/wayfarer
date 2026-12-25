package wayfarer.core.attacking;

import wayfarer.core.attacking.Weapon.Charge;
import wayfarer.core.nav.Ground;
import wayfarer.core.nav.Keys;
import wayfarer.core.nav.Motion;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Stride;
import wayfarer.core.nav.Stride.At;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.ToDoubleFunction;

/**
 * What the player does in the next tick of a fight, against every kind of mob alike: to step somewhere or to stand, behind their shield if they have
 * one, and to hit or not. For that they try, in thought, to stand and to go each way for a moment, and to hit now or later, and take what has the best
 * {@link Outlook}: what costs the least health until the end of the fight.
 *
 * <p>Neither to step aside nor to block comes first by rule. Whoever has room to go back pays less by that, and whoever has none pays less behind the
 * shield.
 */
public final class Footwork {
	/**
	 * How long the player is open to blows after a hit. Vanilla: a shield blocks 5 ticks after it was raised ({@code BlocksAttacks.blockDelaySeconds}).
	 * Design choice: 2 more for the way to the server and back. Cost: on a slower server some blows get through.
	 */
	public static final int OPEN = 5 + 2;
	/** Derived: how far to look ahead, to see each moment of a round for a hit and what comes until the shield is up again. */
	private static final int TICKS = Patience.ROUND + OPEN;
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
	 * @param mobs    those that come to them
	 * @param blasts  creepers that are about to explode
	 * @param shots   arrows and the like
	 * @param goal    where the player wants to be, or null
	 * @param leaves  whether they only want to get there, and not to hit what comes
	 * @param me      the player
	 * @param within in how many ticks they have to get on, see {@link Patience#within}
	 */
	public record Around(List<Melee> mobs, List<Blast> blasts, List<Shot> shots, Goal goal, boolean leaves, Me me, int within) {
		/** Only what comes so soon that they have to begin with something against it now: before that it only takes them out of their way. */
		List<Shot> dueShots() {
			int notice = me.guard() == UNGUARDED ? RUN_UP : OPEN;
			return shots.stream().filter(shot -> shot.in() <= notice).toList();
		}
	}

	/**
	 * How the player is.
	 *
	 * @param guard  in how many game ticks a shield blocks for a player who stands from now on, or {@link #UNGUARDED}
	 * @param ready  in how many they can hit again, because the last hit has not been answered yet
	 * @param charge how strong their next hits are
	 * @param health what they have left
	 * @param hurt   the last hit that they have taken
	 */
	public record Me(int guard, int ready, Charge charge, double health, Hurt hurt) {
	}

	/** @param within how near to it is near enough */
	public record Goal(double x, double z, double within) {
	}

	/**
	 * How to go in the coming tick.
	 *
	 * @param yaw where to look for it
	 */
	public record Step(Keys keys, double yaw, boolean sprints, boolean jumps) {
		public static final Step NONE = new Step(Keys.NONE, 0, false, false);

		public boolean stands() {
			return keys == Keys.NONE;
		}
	}

	/**
	 * What to do in the coming tick.
	 *
	 * @param hit   the index of the mob to hit right now, or {@link #NOBODY}
	 * @param could whether some way would let the player hit one soon
	 */
	public record Choice(Step step, int hit, boolean could, Outlook outlook) {
		public static final int NOBODY = Hits.NOBODY;
	}

	/** One thing to do, and what comes of it. */
	private record Plan(Step step, Hits hits, Outlook outlook) {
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
	 * What is best now for a player who moves like this.
	 *
	 * @param place   where they belong in the grid
	 * @param yaw     where they look, which is at the mob that they fight
	 * @param sprints whether they may sprint; they turn for that, and cannot hit unless they sprint at the mob
	 */
	public static Choice best(Ground ground, Pos place, Motion m, double yaw, boolean sprints, Around around) {
		List<Plan> plans = new ArrayList<>();
		for (Step step : steps(yaw, sprints)) {
			Stride.Result way = Stride.of(ground, place, m, step.keys(), step.yaw(), step.sprints(), TICKS);
			if (!step.stands() && !way.goes()) continue;
			Path free = new Path(new At(m.x(), m.z()), way.path());
			Path path = free.heldFrom(around.mobs().stream().mapToInt(mob -> mob.meets(free)).min().orElse(Hits.NEVER));
			Forecast forecast = new Forecast(path, new Falls(ground, place, path, around.me().health()), around);
			if (step.stands() && around.me().guard() != UNGUARDED && !around.leaves()) {
				plans.addAll(guarded(way.danger(), path, yaw, forecast, around));
				continue;
			}
			Hits hits = step.yaw() == yaw ? Hits.soon(around, path, forecast.walks()) : Hits.none(around.mobs());
			plans.add(new Plan(new Step(step.keys(), step.yaw(), step.sprints(), way.climbs()), hits, forecast.outlook(way.danger(), hits, _ -> 0)));
		}
		Plan best = plans.stream().min(Comparator.comparing(Plan::outlook)).orElseThrow();
		int soonest = plans.stream().mapToInt(plan -> plan.hits().next(around.mobs())).min().orElseThrow();
		return new Choice(best.step(), best.hits().first(), soonest <= Weapon.RECOVERY, best.outlook());
	}

	/** To stand behind the shield and hold out, or to hit one of the mobs at some moment. */
	private static List<Plan> guarded(double danger, Path path, double yaw, Forecast forecast, Around around) {
		Hits none = Hits.none(around.mobs());
		double[] faces = Facing.of(forecast.courses(none), path.ticks(), yaw);
		Step step = new Step(Keys.NONE, faces[1], false, false);
		ToDoubleFunction<Blow> held = blow -> blow.tick() > around.me().guard() ? blow.stopped(faces[Math.min(blow.tick(), path.ticks())]) : 0;
		List<Plan> plans = new ArrayList<>();
		plans.add(new Plan(step, none, forecast.outlook(danger, none, held)));
		for (int i = 0; i < around.mobs().size(); i++) {
			for (int t = around.me().ready(); t <= Patience.ROUND; t++) {
				if (!Hits.canHit(around.mobs().get(i), forecast.walks().get(i), path, t)) continue;
				Hits hit = Hits.one(around, i, t);
				int down = t;
				// Whoever lowers it in the tick in which a blow is due has not seen yet whether that has come.
				plans.add(new Plan(step, hit, forecast.outlook(danger, hit, blow -> blow.tick() >= down && blow.tick() <= down + OPEN ? 0 : held.applyAsDouble(blow))));
			}
		}
		return plans;
	}

	/** To stand comes first and to sprint last, so that the player does no more than is needed. */
	private static List<Step> steps(double yaw, boolean sprints) {
		List<Step> steps = new ArrayList<>();
		for (Keys keys : Keys.values()) steps.add(new Step(keys, yaw, false, false));
		if (sprints) for (int turn = 0; turn < FULL_TURN; turn += TURN) steps.add(new Step(Keys.FORWARD, yaw + turn, true, false));
		return steps;
	}
}
