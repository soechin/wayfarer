package wayfarer.core.nav;

import java.util.ArrayList;
import java.util.List;

/**
 * Follows a route one game tick at a time: says which way to face and which keys to press. A step is reached when the
 * player is in its block, but the player turns toward the next one only when the whole body is inside, so that it does
 * not cut the corner. The walk ends when the player rests in the goal with its whole body, so that it stands on nothing
 * else. The player brakes by pressing back while facing the way it slides: before sliding or falling past a step, and before
 * the walk ends early. The walk ends early when a step takes too long, the player leaves the route, or the blocks on the way
 * change.
 */
public final class Walker {
	/**
	 * Design choice: a bit more than the slowest step, which is on blue ice with a turn and a drop behind it: 44 ticks
	 * (simulated), because the player brakes early and slides until the whole body is in the block. Others take 14 at most
	 * ({@link Moves#ticks}). Cost: the player may push against something for 2.5 seconds before the walk gives up.
	 */
	public static final int STEP_TICKS = 50;
	/**
	 * Design choice: the longest wait for the player to come to rest before a walk that failed answers. Braking from
	 * walking speed on blue ice takes about 6 ticks (calculated), so this also covers a push. Cost: after a hard push on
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
	/** Derived: a block is one unit wide, so its center is half a block in from its corner. */
	static final double BLOCK_CENTER = 0.5;
	/**
	 * Design choice: lengths that differ by less than a thousandth of a block count as equal: the height of the feet and
	 * of the floor, and the middle of the body and of a block, where the direction from one to the other is meaningless.
	 * Cost: none seen; the player walks about 0.2 blocks a tick, and floors differ by at least 1/16.
	 */
	static final double EPSILON = 1e-3;

	public enum State {
		WALKING,
		ARRIVED,
		/** A step took more than {@link #STEP_TICKS}. */
		STUCK,
		/** The player is neither in the last step, nor in the next one, nor about as high as them, nor in the air above. */
		OFF_ROUTE,
		/** The blocks changed, so the next step can no longer be made or stood on. */
		WAY_CHANGED
	}

	/** Which of the two walking keys to press. */
	public enum Keys {
		NONE, FORWARD, BACK
	}

	/**
	 * What to do this tick.
	 *
	 * @param yaw  Minecraft yaw in degrees (0 faces south, +z; 90 faces west, -x), or NaN to keep the current facing
	 * @param jump whether to press jump
	 */
	public record Move(State state, float yaw, Keys keys, boolean jump) {
	}

	private final Grid world;
	/** The world for the player where they are now, so that they walk on out of a fire that comes to that place. */
	private Grid grid;
	private final List<Pos> steps;
	private Pos last;
	private double lastFloor;
	private int next;
	private double floor;
	/** Whether the way to the next step needs a jump. */
	private boolean climbs;
	/** Whether to come down on the next step slowly, because the player has to land, stop or turn on it. */
	private boolean lands;
	/** Whether the player must not slide past the next step, because it has to land, stop or turn on it. */
	private boolean staysIn;
	private int ticksOnStep;
	private State failed;
	private int ticksStopping;

	/**
	 * @param grid  the world, read again on the way
	 * @param start where the route starts
	 * @param steps the route from {@link #stepsFrom}; at least one step
	 */
	public Walker(Grid grid, Pos start, List<Pos> steps) {
		if (steps.isEmpty()) throw new IllegalArgumentException("a route needs a step");
		world = grid;
		this.grid = grid;
		this.steps = List.copyOf(steps);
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
		next = index;
		ticksOnStep = 0;
		Pos target = steps.get(next);
		lastFloor = grid.floor(last);
		floor = grid.floor(target);
		double step = step(target);
		climbs = step > Body.STEP_HEIGHT;
		// A fall of a single tick, such as from grass onto a dirt path, does not carry the player anywhere.
		lands = step < 0 && Body.fallTicks(-step) > 1 && !(Moves.walked(step) && walksStraightOn());
		staysIn = lands || !goesStraightOn();
	}

	/** {@link Moves#step} from the last step to {@code target}; 0 onto the start itself. */
	private double step(Pos target) {
		if (target.equals(last)) return grid.standable(target) ? 0 : Double.NaN;
		return Moves.step(grid, last, target);
	}

	/** Whether the route goes on in the same direction after the next step. */
	private boolean goesStraightOn() {
		if (next == steps.size() - 1) return false;
		return steps.get(next).straightOn(last, steps.get(next + 1));
	}

	/** The same, without a jump or a fall off a ledge. */
	private boolean walksStraightOn() {
		return goesStraightOn() && Moves.walked(Moves.step(grid, steps.get(next), steps.get(next + 1)));
	}

	/**
	 * The most ticks the walk can last: each step gets {@link #STEP_TICKS}, the next tick gives up, and stopping takes
	 * at most {@link #STOP_TICKS}. The tick that reaches a step already counts toward the next one.
	 */
	public int maxTicks() {
		return steps.size() * STEP_TICKS + 1 + STOP_TICKS;
	}

	/** How far the walk has come, with at most {@code most} of the next steps. */
	public Way way(int most) {
		List<Way.Spot> ahead = new ArrayList<>();
		ahead.add(Way.Spot.of(grid, last));
		for (Pos step : steps.subList(next, Math.min(steps.size(), next + most))) ahead.add(Way.Spot.of(grid, step));
		return new Way(ahead, Way.Spot.of(grid, steps.getLast()), next, steps.size());
	}

	public Move tick(Motion m) {
		if (failed == null) failed = advance(m);
		if (failed != null) return stop(m);
		Pos target = steps.get(next);
		boolean inGoal = next == steps.size() - 1 && standsOn(m, target);
		if (inGoal && m.restsInside(target)) {
			// Until it has slid in, the answer would say that the player is where it is not yet.
			boolean arrived = m.isInside(target) && m.coast() <= STILL;
			return new Move(arrived ? State.ARRIVED : State.WALKING, Float.NaN, Keys.NONE, false);
		}
		return walk(m, target);
	}

	/** Moves on to the next step when this one is reached; answers why the walk has to end, or null. */
	private State advance(Motion m) {
		Pos ahead = steps.get(next);
		grid = world.leaving(m.over(ahead) ? ahead : last);
		if (next < steps.size() - 1 && reached(m, ahead)) head(ahead, next + 1);
		Pos target = steps.get(next);
		if (++ticksOnStep > STEP_TICKS) return State.STUCK;
		if (wayChanged(m, target)) return State.WAY_CHANGED;
		return onRoute(m, target) ? null : State.OFF_ROUTE;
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
		Pos after = steps.get(next + 1);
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
		// A straight step has one side axis; sliding along it leaves the route, for example after a turn on ice. Where the
		// player has to land, stop or turn, both axes matter, already on the way there: on ice, braking inside is too late.
		// Not during a jump until it is over the block, because it needs its speed to get there.
		boolean bothAxes = staysIn && (m.onGround() || !climbs || m.over(target));
		double overX = bothAxes || target.x() == last.x() ? m.excessX(target) : 0;
		double overZ = bothAxes || target.z() == last.z() ? m.excessZ(target) : 0;
		if (canBrake(m, Math.hypot(overX, overZ))) return brake(overX, overZ);

		boolean onLedge = lands && m.over(target) && m.onGround() && m.y() > floor + EPSILON;
		// Without any speed, something higher than the floor holds the body up, and only walking on gets it down.
		boolean slidesOff = onLedge && m.speed() > 0 && m.restDepth(last, target) > Body.HALF_WIDTH + LEDGE_MARGIN;
		if (slidesOff) return new Move(State.WALKING, Float.NaN, Keys.NONE, false);

		// Going on while the body reaches over a side would drag it through the block at the inner corner, which may burn.
		Pos aim = m.over(last) && m.reachesOverSide(last, target) ? last : target;
		double dx = aim.x() + BLOCK_CENTER - m.x();
		double dz = aim.z() + BLOCK_CENTER - m.z();
		float yaw = Math.hypot(dx, dz) < EPSILON ? Float.NaN : yaw(dx, dz);
		boolean jump = climbs && aim.equals(target) && m.onGround() && m.blocked() && floor - m.y() > Body.STEP_HEIGHT;
		return new Move(State.WALKING, yaw, Keys.FORWARD, jump);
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

	private static float yaw(double dx, double dz) {
		return (float) Math.toDegrees(Math.atan2(-dx, dz));
	}
}
