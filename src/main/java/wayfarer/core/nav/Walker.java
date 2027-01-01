package wayfarer.core.nav;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Walks along a route of places to stand.
 *
 * <p>Over open, level ground the player goes straight to a step farther on, see {@link Ground#isOpen}, and looks again every
 * tick. There it can also sprint. Everywhere else it goes from step to step. A step is reached when the player is in its block,
 * but the player turns toward the next one only when the whole body is inside, so that it does not cut the corner.
 *
 * <p>The walk ends when the player rests in the goal with its whole body, so that it stands on nothing else. The player brakes
 * by pressing back while facing the way it slides: before sliding or falling past a step, and before the walk ends early. The
 * walk ends early when a step takes too long, the player leaves the route, or the blocks on the way change.
 */
public final class Walker implements Follower {
	/**
	 * Design choice: a bit more than the slowest step, which is on blue ice with a turn and a drop behind it: 44 ticks
	 * (simulated), and 48 with Speed II, because the player brakes early and slides until the whole body is in the block. On ordinary
	 * ground it is 20 at most, for a drop of 3 after a turn, and out of a cobweb 41 (measured: 0.0245 blocks a tick there). Cost: the player
	 * may push against something for 2.5 seconds before the walk gives up.
	 */
	public static final int STEP_TICKS = 50;
	/**
	 * Design choice: the longest wait for the player to come to rest before a walk that failed answers. Braking from
	 * walking speed on blue ice takes about 7 ticks (calculated), so this also covers a push. Cost: after a hard push on
	 * ice, or a long fall, the player still moves when the keyboard comes back.
	 */
	static final int STOP_TICKS = 20;
	/**
	 * Design choice: a player who slides less than this many blocks further counts as standing still. Cost: the final
	 * position is off by up to this much.
	 */
	static final double STILL = 0.1;
	/**
	 * Design choice: before a drop the player lets go of the keys once it will slide this many blocks past the point
	 * where the ledge no longer holds it, half a body from the edge. Walking off at full speed carries the body into the
	 * block behind the landing (measured: 0.19 blocks after a drop of 1). Cost: each drop takes a few ticks longer.
	 */
	static final double LEDGE_MARGIN = 0.05;
	/**
	 * Derived: a player who sneaks where the floor burns lets go of sneak so near to the edge over which they step down. Vanilla: whoever sneaks does not get over
	 * an edge, and stops up to 0.05 blocks before it ({@code Player.maybeBackOffFromEdge}). One tick at a walk takes them farther than this, by 0.098 and what is left
	 * of their speed, so the floor does not burn them any more. Cost: it burns whoever is slowed down once.
	 */
	static final double EDGE = 0.1;
	/**
	 * Design choice: how many steps of the route the player looks ahead for a straight way over open ground. Cost: they see only then that they can cut
	 * off a turn, so the way is a little longer than the shortest one.
	 */
	static final int AHEAD = 6;
	/**
	 * Design choice: when the player sets out on a straight way, it has this much more room on each side than the player
	 * slides, so that a small push does not end it at once. Cost: past a wall or a step, the player sets out a little later.
	 */
	static final double SIDE_MARGIN = 0.1;
	/**
	 * Design choice: the player sprints only while they would come to rest more than a block before the middle of the step that they head for, so that they
	 * walk again when they get to a turn, a jump or the target. Derived: on ordinary ground a sprint ends 1.34 blocks before it, and at the side of that
	 * block the player is at most 5% faster than one who has walked all the way. Cost: the last block of each straight way takes a tick longer.
	 */
	static final double SPRINT_MARGIN = 1;
	/**
	 * Design choice: the player begins to sprint only with room for so many blocks of it, because on uneven ground they would otherwise begin again and again
	 * for some ticks (measured), and each time the view of who watches widens and narrows (vanilla {@code AbstractClientPlayer.getFieldOfViewModifier}).
	 * Cost: 1.1 ticks for each block that they walk instead (derived: 4.63 ticks at a walk, and 4.63 / 1.3 at a sprint).
	 */
	static final double SPRINT_LEAST = 2;
	/**
	 * Design choice: lengths that differ by less than a thousandth of a block count as equal: the height of the feet and
	 * of the floor, and the middle of the body and of a block, where the direction from one to the other is meaningless.
	 * Cost: none seen; the player walks about 0.2 blocks a tick, and floors differ by at least 1/16.
	 */
	static final double EPSILON = 1e-3;

	public enum State {
		WALKING,
		ARRIVED,
		/** A step took more than {@link #STEP_TICKS}, and what it takes to fall there. */
		STUCK,
		/**
		 * The player is neither in the last step, nor in the next one, nor about as high as them, nor in the air above, and gets straight to
		 * none of the next steps on level ground.
		 */
		OFF_ROUTE,
		/** Dragon's breath has come onto the way. */
		IN_BREATH,
		/** The blocks changed, so the next step can no longer be made or stood on, or a straight way no longer leads to any of the next ones. */
		WAY_CHANGED
	}

	/**
	 * What to do this tick.
	 *
	 * @param yaw    Minecraft yaw in degrees (0 faces south, +z; 90 faces west, -x), or NaN to keep the current facing
	 * @param jump   whether to press jump
	 * @param sneak  whether to press sneak, to get down in water or through scaffolding, to hold on to a ladder, or where the floor burns
	 * @param sprint whether there is room to sprint, for a player who wants to
	 */
	public record Move(State state, float yaw, Keys keys, boolean jump, boolean sneak, boolean sprint) {
		Move(State state, float yaw, Keys keys, boolean jump) {
			this(state, yaw, keys, jump, false, false);
		}

		/** The same with sneak. */
		private Move sneaking() {
			return new Move(state, yaw, keys, jump, true, false);
		}
	}

	private final Grid world;
	private final boolean keepsToSteps;
	/** The world for the player where they are now, so that they walk on out of a fire that comes to that place. */
	private Grid grid;
	private final List<Pos> steps;
	private final int maxTicks;
	/** The step reached or passed last, or the start. */
	private Pos last;
	private double lastFloor;
	private int next;
	/** The step that the player heads for: the next one, or one farther on. */
	private int ahead;
	private double floor;
	/** Where the player was in the last tick if they go straight to that step, or null if they go from step to step. */
	private Motion straightFrom;
	/** Whether to stop sliding to a side first, because there may be no room for that beside the straight way, or it has just ended. */
	private boolean slidesAside;
	/** Whether the player goes straight over open ground, and far enough to sprint. */
	private boolean sprints;
	/** Whether the way to the next step needs a jump. */
	private boolean climbs;
	/** Whether to come down on the next step slowly, because the player has to land, stop or turn on it. */
	private boolean lands;
	/** Whether the way to the next step leads over an edge where whoever sneaks stops. */
	private boolean drops;
	/** Whether the floor burns the player if they do not sneak, see {@link HotFloor}. */
	private boolean burns;
	/** Whether the player must not slide past the next step, because it has to land, stop or turn on it. */
	private boolean staysIn;
	private int ticksOnStep;
	private State failed;
	private int ticksStopping;

	/**
	 * @param grid         the world, read again on the way
	 * @param start        where the route starts
	 * @param steps        the route from {@link #stepsFrom}; at least one step
	 * @param keepsToSteps whether the player has to stay on the steps where they could also go straight over open ground
	 */
	public Walker(Grid grid, Pos start, List<Pos> steps, boolean keepsToSteps) {
		if (steps.isEmpty()) throw new IllegalArgumentException("a route needs a step");
		world = grid;
		this.keepsToSteps = keepsToSteps;
		this.grid = grid;
		this.steps = List.copyOf(steps);
		maxTicks = maxTicks(steps.size()) + fallTicks(Stream.concat(Stream.of(start), steps.stream()).toList());
		head(start, 0);
	}

	/**
	 * The steps for a player with the feet in {@code feet}. At the edge of a block the middle of the body can be beside the
	 * start that holds it up; then the start itself is the first step, unless the route leads down right there. It is also the
	 * only step when it is the goal, because part of the body can still be outside.
	 *
	 * @param route the route from {@link PathFinder}, without the start
	 */
	public static List<Pos> stepsFrom(Pos feet, Pos start, List<Pos> route) {
		if (!route.isEmpty() && (feet.sameColumn(start) || feet.sameColumn(route.getFirst()))) return route;
		List<Pos> steps = new ArrayList<>(route);
		steps.addFirst(start);
		return steps;
	}

	/** Makes {@code index} the next step. */
	private void head(Pos from, int index) {
		last = from;
		lastFloor = grid.floor(last);
		next = index;
		ticksOnStep = 0;
		goToNextStep();
	}

	private void goToNextStep() {
		straightFrom = null;
		slidesAside = false;
		ahead = next;
		Pos target = steps.get(next);
		floor = grid.floor(target);
		double step = step(target);
		climbs = step > Body.STEP_HEIGHT;
		lands = !Body.isLevel(-step) && !(Moves.walked(step) && walksStraightOn());
		staysIn = lands || !goesStraightOn();
		drops = step < -Body.STEP_HEIGHT;
	}

	/** {@link Moves#step} from the last step to {@code target}; 0 onto the start itself. */
	private double step(Pos target) {
		if (target.equals(last)) return grid.standable(target) ? 0 : Double.NaN;
		return Moves.step(grid, last, target);
	}

	/** Whether the route goes on in the same direction after the next step. */
	private boolean goesStraightOn() {
		return next < steps.size() - 1 && steps.get(next).straightOn(last, steps.get(next + 1));
	}

	/** The same, without a jump or a fall off a ledge. */
	private boolean walksStraightOn() {
		return goesStraightOn() && Moves.walked(Moves.step(grid, steps.get(next), steps.get(next + 1)));
	}

	/**
	 * The most ticks the walk can last: each step gets {@link #STEP_TICKS} and its {@link #fallTicks}, the next tick gives up, and stopping takes
	 * at most {@link #STOP_TICKS}. The tick that reaches a step already counts toward the next one.
	 */
	@Override
	public int maxTicks() {
		return maxTicks;
	}

	/** The same for a walk of so many steps without a deep fall. */
	public static int maxTicks(int steps) {
		return steps * STEP_TICKS + 1 + STOP_TICKS;
	}

	/** How many more ticks the way over these places can take, because a player whom no fall hurts falls deeper there than others would, see {@link Grid#mostDrop}. */
	public static int fallTicks(List<Pos> places) {
		int ticks = 0;
		for (int i = 1; i < places.size(); i++) ticks += fallTicks(places.get(i - 1), places.get(i));
		return ticks;
	}

	private static int fallTicks(Pos from, Pos to) {
		int down = from.y() - to.y();
		return down > Body.MAX_DROP ? Body.fallTicks(down) : 0;
	}

	/**
	 * How far the walk has come, and how far there is room to sprint now, for a player who wants to: to the step before the one that they head for, because
	 * they walk again about there, see {@link #SPRINT_MARGIN}.
	 */
	@Override
	public Way way() {
		List<Way.Spot> ahead = new ArrayList<>();
		ahead.add(Way.Spot.of(grid, last));
		for (Pos step : steps.subList(next, steps.size())) ahead.add(Way.Spot.of(grid, step));
		return new Way(ahead, Way.Spot.of(grid, steps.getLast()), next, steps.size(), sprints && failed == null ? this.ahead - next : 0);
	}

	@Override
	public Move tick(Motion m) {
		if (failed == null) failed = advance(m);
		burns = HotFloor.burns(grid, m);
		Move move = go(m);
		return burns && !isAtEdge(m) ? move.sneaking() : move;
	}

	/** Whether the player is where they step down, and have to do that without sneaking. */
	private boolean isAtEdge(Motion m) {
		return failed == null && drops && m.onGround() && m.depth(last, steps.get(next)) > Body.HALF_WIDTH - EDGE;
	}

	private Move go(Motion m) {
		if (failed != null) return stop(m);
		Pos target = steps.get(ahead);
		boolean inGoal = ahead == steps.size() - 1 && standsOn(m, target);
		if (inGoal && m.restsInside(target)) {
			// Until it has slid in, the answer would say that the player is where it is not yet.
			boolean arrived = m.isInside(target) && m.coast() <= STILL;
			return new Move(arrived ? State.ARRIVED : State.WALKING, Float.NaN, Keys.NONE, false);
		}
		return walk(m, target);
	}

	/** Moves on to the next step when this one is reached, and decides where to go; answers why the walk has to end, or null. */
	private State advance(Motion m) {
		Pos headedFor = steps.get(ahead);
		grid = world.leaving(m.over(headedFor) ? headedFor : straightFrom == null ? last : m.feet());
		moveOn(m);
		if (grid.breath().barAny(last, steps.subList(next, steps.size()))) return State.IN_BREATH;
		Motion before = straightFrom;
		boolean straight = !keepsToSteps && goesStraight(m, headedFor);
		sprints &= straight;
		if (!straight && before != null) {
			goToNextStep();
			// The player can be in that step already: on a straight way it counts as passed only once they are as near to its end.
			moveOn(m);
			slidesAside = true;
		}
		if (++ticksOnStep > STEP_TICKS + fallTicks(last, steps.get(next))) return State.STUCK;
		if (straight) return null;
		Pos target = steps.get(next);
		if (wayChanged(m, target)) return State.WAY_CHANGED;
		if (onRoute(m, target)) return null;
		return before != null && !new Straight(grid, before).isLevel(headedFor, 0) ? State.WAY_CHANGED : State.OFF_ROUTE;
	}

	/** Makes the step after the one that the player heads for the next one, when that is reached. */
	private void moveOn(Motion m) {
		Pos headedFor = steps.get(ahead);
		if (ahead < steps.size() - 1 && reached(m, headedFor)) head(headedFor, ahead + 1);
	}

	/**
	 * Goes straight as far ahead as possible, where the ground is open. Elsewhere, a player who is on no step, because the
	 * ground was open until now or something pushed them, goes straight back to one that they get to on level ground.
	 */
	private boolean goesStraight(Motion m, Pos headedFor) {
		Straight way = new Straight(grid, m);
		// Only when they set out, or turn: a player who is on that way already has a part of the slide behind them.
		int index = Guide.ahead(steps, next - 1, AHEAD, to -> way.isOpen(to, to.equals(headedFor) ? 0 : m.coastAside(to) + SIDE_MARGIN));
		// A straight way goes on to the middle of its last step, so that the player does not turn to a side right before it.
		boolean open = index > next || straightFrom != null && way.isOpen(steps.get(next), 0);
		if (!open) index = onRoute(m, steps.get(next)) ? -1 : back(m, way);
		if (index < 0) return false;
		Pos target = steps.get(index);
		// A step beside the way is passed when the player is as near to the end of the way as the step is.
		while (next < index && m.distance(target) <= steps.get(next).distance(target)) head(steps.get(next), next + 1);
		straightFrom = m;
		ahead = index;
		floor = grid.floor(target);
		climbs = false;
		lands = false;
		drops = false;
		staysIn = index > next || !goesStraightOn();
		slidesAside = !way.isOpen(target, m.coastAside(target));
		sprints = open && m.distance(target) - m.coast() > SPRINT_MARGIN + (sprints ? 0 : SPRINT_LEAST);
		return true;
	}

	/**
	 * The first of the next steps that the player gets to on level ground, or -1. One where their slide to a side has room comes first,
	 * because there may be a fire beside the way.
	 */
	private int back(Motion m, Straight way) {
		int roomy = firstAhead(to -> way.isLevel(to, m.coastAside(to)));
		return roomy < 0 ? firstAhead(to -> way.isLevel(to, 0)) : roomy;
	}

	private int firstAhead(Predicate<Pos> isGood) {
		for (int i = next; i < Math.min(next + AHEAD, steps.size()); i++) {
			if (isGood.test(steps.get(i))) return i;
		}
		return -1;
	}

	/**
	 * Whether the blocks no longer let the player go on. In the column of the step before, the whole move has to be possible.
	 * Past it only the target counts: the block behind may go, but while it still holds up part of the body, the player would
	 * not notice by falling that the target is gone.
	 */
	private boolean wayChanged(Motion m, Pos target) {
		return m.over(last) ? Double.isNaN(step(target)) : !grid.standable(target);
	}

	/**
	 * Whether the player can go on from this step. Where it lands, it has to stand on the floor first. Otherwise the feet
	 * may still be on the edge of the block before, or in the air above stairs, as long as no more than a step is left. A
	 * bounce on slime can carry the body right onto the edge of the step after this one; then there is nothing left to do here.
	 */
	private boolean reached(Motion m, Pos step) {
		Pos after = steps.get(ahead + 1);
		if (m.onGround() && m.over(step) && m.touches(after) && Math.abs(m.y() - grid.floor(after)) < EPSILON) return true;
		return lands ? standsOn(m, step) : m.over(step) && m.y() > floor - EPSILON && m.y() - floor <= Body.STEP_HEIGHT;
	}

	private boolean standsOn(Motion m, Pos step) {
		return m.onGround() && m.over(step) && Math.abs(m.y() - floor) < EPSILON;
	}

	/**
	 * Whether the player is in the column of one of the two steps, or on the way onto the start at least held up by it, no
	 * more than a step lower than both, and does not stand more than a step higher than both. In the air it may be higher,
	 * because slime throws the player up again after a drop.
	 */
	private boolean onRoute(Motion m, Pos target) {
		boolean inColumn = target.equals(last) ? m.touches(target) : m.over(last) || m.over(target);
		return inColumn && m.y() >= Math.min(lastFloor, floor) - Body.STEP_HEIGHT
			&& (!m.onGround() || m.y() <= Math.max(lastFloor, floor) + Body.STEP_HEIGHT);
	}

	private Move walk(Motion m, Pos target) {
		// What the leaf of a door leaves free at both ends of the step. A straight way leads through no doorway.
		Gap gap = straightFrom == null ? Gap.at(grid, last).and(Gap.at(grid, target)) : Gap.WHOLE;
		// Going on while the body reaches over a side would drag it through the block at the inner corner, which may burn, or against the
		// leaf of a door. On a straight way there is none.
		Pos aim = straightFrom == null && m.over(last) && m.reachesOverSide(last, target, gap) ? last : target;
		if (slidesAside && canBrake(m, Math.hypot(m.asideX(aim), m.asideZ(aim)))) return brake(m.asideX(aim), m.asideZ(aim));
		slidesAside = false;

		// A straight step has one side axis; sliding along it leaves the route, for example after a turn on ice. Where the
		// player has to land, stop or turn, both axes matter, already on the way there: on ice, braking inside is too late.
		// Not during a jump until it is over the block, because it needs its speed to get there.
		boolean bothAxes = staysIn && (m.onGround() || !climbs || m.over(target));
		double overX = bothAxes || target.x() == last.x() ? m.excessX(target, gap) : 0;
		double overZ = bothAxes || target.z() == last.z() ? m.excessZ(target, gap) : 0;
		if (canBrake(m, Math.hypot(overX, overZ))) return brake(overX, overZ);

		boolean onLedge = lands && m.over(target) && m.onGround() && m.y() > floor + EPSILON;
		// Without any speed, something higher than the floor holds the body up, and only walking on gets it down. Whoever sneaks is slow enough.
		boolean slidesOff = onLedge && !burns && m.speed() > 0 && m.restDepth(last, target) > Body.HALF_WIDTH + LEDGE_MARGIN;
		if (slidesOff) return new Move(State.WALKING, Float.NaN, Keys.NONE, false);

		double dx = m.toMiddleX(aim, gap);
		double dz = m.toMiddleZ(aim, gap);
		float yaw = Math.hypot(dx, dz) < EPSILON ? Float.NaN : yaw(dx, dz);
		boolean jump = climbs && aim.equals(target) && m.onGround() && m.blocked() && floor - m.y() > Body.STEP_HEIGHT;
		return new Move(State.WALKING, yaw, Keys.FORWARD, jump, false, sprints);
	}

	/** Brakes until the player is at rest or {@link #STOP_TICKS} have passed, then answers why the walk ended. */
	private Move stop(Motion m) {
		if (m.onGround() && m.coast() <= STILL || ++ticksStopping > STOP_TICKS) return new Move(failed, Float.NaN, Keys.NONE, false);
		return canBrake(m, m.speed()) ? brake(m.vx(), m.vz()) : new Move(State.WALKING, Float.NaN, Keys.NONE, false);
	}

	/** Derived: below half a push, pressing back would leave the player faster the other way than it was before. */
	private static boolean canBrake(Motion m, double speed) {
		return speed > m.push() / 2;
	}

	private static Move brake(double vx, double vz) {
		return new Move(State.WALKING, yaw(vx, vz), Keys.BACK, false);
	}

	/** The way to look to go there. */
	static float yaw(double dx, double dz) {
		return (float) Math.toDegrees(Math.atan2(-dx, dz));
	}
}
