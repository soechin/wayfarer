package wayfarer.core.attacking;

import wayfarer.core.attacking.Weapon.Charge;
import wayfarer.core.nav.Body;
import wayfarer.core.nav.Ground;
import wayfarer.core.nav.Keys;
import wayfarer.core.nav.Motion;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Stride;
import wayfarer.core.nav.Stride.At;
import wayfarer.core.nav.Stride.Leg;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.function.ToDoubleFunction;

/**
 * What the player does in the next tick of a fight, against every kind of mob alike: to step somewhere or to stand, behind their shield if they have
 * one, and to hit or not. For that they try, in thought, to stand and to go each way for a moment, and to hit now or later, and take what has the best
 * {@link Outlook}: what costs the least health until the end of the fight. After a hit they may go on in another way than before, as whoever steps up to a
 * mob to hit it and then steps back.
 *
 * <p>Neither to step aside nor to block comes first by rule. Whoever has room to go back pays less by that, and whoever has none pays less behind the
 * shield.
 */
public final class Footwork {
	/** Design choice: how many ticks it takes to the server and back. Cost: on a slower server some blows get through. */
	static final int SERVER = 2;
	/**
	 * How long the player is open to blows after a hit. Vanilla: a shield blocks 5 ticks after it was raised ({@code BlocksAttacks.blockDelaySeconds}), and the server
	 * hears of it later.
	 */
	public static final int OPEN = 5 + SERVER;
	/** Derived: how far to look ahead, to see each moment of a round for a hit and what comes until the shield is up again. */
	private static final int TICKS = Patience.ROUND + OPEN;
	/**
	 * Derived: how many steps ahead on a route the player wants to be, so far that they do not get there in {@link #TICKS} when they sprint. What they get to
	 * by walking, too, is no reason to sprint, so they would slow down again and again. At 1.3 / 4.63 blocks in a tick they get 7.6 blocks far: 10.7 steps
	 * where the route goes to a side as often as ahead.
	 */
	public static final int AHEAD = (int) Math.ceil(TICKS / Body.walkTicks() * Stride.SPRINT * Math.sqrt(2));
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
		/** Whether the player has to do something right now about what is shot at them or about to explode. */
		public boolean isUnderFire() {
			return !blasts.isEmpty() || !dueShots().isEmpty();
		}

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
		/** Derived: of the eight ways, the last that still leads there is 45 degrees off, and the next one 90. This is halfway between them. */
		private static final double FORWARD = Math.cos(Math.toRadians(67.5));

		public boolean stands() {
			return keys == Keys.NONE;
		}

		/** Whether it leads that way, and not to the side or back. */
		public boolean leadsTo(double x, double z) {
			return keys.x(yaw) * x + keys.z(yaw) * z > FORWARD * Math.hypot(x, z);
		}
	}

	/**
	 * What to do in the coming tick.
	 *
	 * @param hit   the index of the mob to hit right now, or {@link #NOBODY}
	 * @param could whether some way would let the player hit one soon
	 * @param down  whether they go down a drop that hurts, because all else is worse
	 */
	public record Choice(Step step, int hit, boolean could, Outlook outlook, boolean down) {
		public static final int NOBODY = Hits.NOBODY;
	}

	/** One thing to do, and what comes of it. */
	private record Plan(Step step, Hits hits, Outlook outlook, boolean down) {
		static final Comparator<Plan> ORDER = Comparator.comparing(Plan::outlook);

		Plan(Step step, Hits hits, Outlook outlook) {
			this(step, hits, outlook, false);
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
	 * What is best now for a player who moves like this.
	 *
	 * @param place   where they belong in the grid
	 * @param yaw     where they look, which is at the mob that they fight
	 * @param sprints whether they may sprint; they turn for that, and cannot hit unless they sprint at the mob
	 */
	public static Choice best(Ground ground, Pos place, Motion m, double yaw, boolean sprints, Around around) {
		List<Plan> plans = new ArrayList<>();
		List<Plan> open = new ArrayList<>();
		for (Step step : steps(yaw, sprints)) {
			Stride.Result way = Stride.of(ground, place, m, step.keys(), step.yaw(), step.sprints(), TICKS);
			if (way.halts()) plans.add(goingDown(ground, place, m, step, yaw, around));
			if (!step.stands() && !way.goes()) continue;
			Forecast forecast = forecast(ground, place, m, way, around);
			if (step.stands() && around.me().guard() != UNGUARDED && !around.leaves()) {
				plans.addAll(guarded(way.danger(), yaw, forecast, around));
				continue;
			}
			open.add(going(step, way, yaw, forecast, around, false));
		}
		plans.addAll(open);
		int soonest = plans.stream().mapToInt(plan -> plan.hits().next(around.mobs())).min().orElseThrow();
		Plan best = Collections.min(plans, Plan.ORDER);
		// Design choice: not while a creeper swells. In simulated fights a hit that was foreseen came a little later again and again, until there was no time
		// left to get away, and it exploded in 10 of 30. Cost: beside one, what is hardly pushed away still hits now and then.
		if (!around.leaves() && around.blasts().isEmpty()) best = turning(ground, place, m, open, best, around);
		return new Choice(best.step(), best.hits().first(), soonest <= Weapon.RECOVERY, best.outlook(), best.down());
	}

	/** To go on with that step and to hit what comes into reach, as far as they look at it. */
	private static Plan going(Step step, Stride.Result way, double yaw, Forecast forecast, Around around, boolean down) {
		Hits hits = step.yaw() == yaw ? Hits.soon(around, forecast.path(), forecast.walks()) : Hits.none(around.mobs());
		return new Plan(new Step(step.keys(), step.yaw(), step.sprints(), way.climbs()), hits, forecast.outlook(way.danger(), hits, _ -> 0), down);
	}

	/** The same when they do not halt before a drop that hurts. */
	private static Plan goingDown(Ground ground, Pos place, Motion m, Step step, double yaw, Around around) {
		Stride.Result way = Stride.down(ground, place, m, step.keys(), step.yaw(), step.sprints(), TICKS);
		return going(step, way, yaw, forecast(ground, place, m, way, around), around, true);
	}

	/** What comes of it when the player goes on with that step, without a shield and without a hit. */
	public static Outlook outlook(Ground ground, Pos place, Motion m, Step step, Around around) {
		Stride.Result way = Stride.of(ground, place, m, step.keys(), step.yaw(), step.sprints(), TICKS);
		return forecast(ground, place, m, way, around).outlook(way.danger(), Hits.none(around.mobs()), _ -> 0);
	}

	private static Forecast forecast(Ground ground, Pos place, Motion m, Stride.Result way, Around around) {
		Path free = new Path(new At(m.x(), m.z()), way.path(), way.higher(), way.falls());
		Path path = free.heldFrom(around.mobs().stream().mapToInt(mob -> mob.meets(free)).min().orElse(Hits.NEVER));
		return new Forecast(path, new Falls(ground, place, path, around.me().health()), around);
	}

	/**
	 * The best of these plans when the player may go on in another way from their next hit on. Without that, to step up to a mob or to wait for it looks as if
	 * they had to stay there after the hit and be struck, so they would rather go back before it, as far as there is ground.
	 *
	 * @param plans without the shield
	 * @param best  the best that is known so far
	 */
	private static Plan turning(Ground ground, Pos place, Motion m, List<Plan> plans, Plan best, Around around) {
		for (Plan plan : plans.stream().sorted(Comparator.comparing(plan -> plan.outlook().atBest())).toList()) {
			// Neither this one nor what comes after it can be better, whichever way the player turns.
			if (best.outlook().compareTo(plan.outlook().atBest()) <= 0) break;
			int click = plan.hits().next(around.mobs()) - Melee.UNTIL_HIT;
			// Who hits right now turns right now, which is a plan of its own.
			if (click <= 0 || click >= TICKS) continue;
			Step step = plan.step();
			for (Keys then : Keys.values()) {
				// Vanilla: whoever sprints away from a mob does not hit it any more, so they walk until the hit has been answered.
				Stride.Result way = Stride.of(ground, place, m, step.yaw(), List.of(new Leg(step.keys(), step.sprints(), click), new Leg(then, false, TICKS)));
				Forecast forecast = forecast(ground, place, m, way, around);
				Hits hits = Hits.soon(around, forecast.path(), forecast.walks());
				Plan turned = new Plan(step, hits, forecast.outlook(way.danger(), hits, _ -> 0).after(plan.outlook().late()));
				if (Plan.ORDER.compare(turned, best) < 0) best = turned;
			}
		}
		return best;
	}

	/** To stand behind the shield and hold out, or to hit one of the mobs at some moment. */
	private static List<Plan> guarded(double danger, double yaw, Forecast forecast, Around around) {
		Path path = forecast.path();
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
