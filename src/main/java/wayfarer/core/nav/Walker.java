package wayfarer.core.nav;

import java.util.List;

/**
 * Follows a route one game tick at a time: says which way to face and which keys to press. A step is reached when the
 * player stands in its block, but the player turns toward the next one only when the whole body is inside, so that it does
 * not cut the corner. The player brakes by pressing back while facing the way it slides: at the goal, before sliding or
 * falling past a step, and before the walk ends early. The walk ends early when a step takes too long, the player leaves
 * the route, or the blocks on the way change.
 */
public final class Walker {
	/**
	 * Design choice: the slowest move, a drop of 3, takes about 14 ticks ({@link PathFinder#ticks}); almost three times
	 * that means the step is blocked. Cost: the player may push against something for 2 seconds before the walk gives up.
	 */
	public static final int STEP_TICKS = 40;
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
	 * Design choice: closer than a thousandth of a block to the center, the direction to it is meaningless, so the
	 * facing is kept. Cost: none seen; the player walks about 0.2 blocks a tick, far more than this.
	 */
	static final double AIM_EPSILON = 1e-3;

	public enum State {
		WALKING,
		ARRIVED,
		/** A step took more than {@link #STEP_TICKS}. */
		STUCK,
		/** The player is neither in the last step, nor in the next one, nor between them, nor in the air above them. */
		OFF_ROUTE,
		/** The blocks changed, so the next step can no longer be made. */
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

	private final Grid grid;
	private final List<Pos> steps;
	private Pos last;
	private int next;
	private int ticksOnStep;
	private State failed;
	private int ticksStopping;

	/**
	 * @param grid  the world, read again on the way
	 * @param start where the route starts
	 * @param steps the route from {@link PathFinder}, without the start; at least one step
	 */
	public Walker(Grid grid, Pos start, List<Pos> steps) {
		if (steps.isEmpty()) throw new IllegalArgumentException("a route needs a step");
		this.grid = grid;
		this.last = start;
		this.steps = List.copyOf(steps);
	}

	/**
	 * The most ticks the walk can last: each step gets {@link #STEP_TICKS}, the next tick gives up, and stopping takes
	 * at most {@link #STOP_TICKS}. The tick that reaches a step already counts toward the next one.
	 */
	public int maxTicks() {
		return steps.size() * STEP_TICKS + 1 + STOP_TICKS;
	}

	public Move tick(Motion m) {
		if (failed == null) failed = advance(m);
		if (failed != null) return stop(m);
		Pos target = steps.get(next);
		if (next == steps.size() - 1 && standsIn(m, target)) {
			boolean rests = m.restsIn(target);
			if (rests && m.coast() <= STILL) return new Move(State.ARRIVED, Float.NaN, Keys.NONE, false);
			if (canBrake(m, m.speed())) return brake(m.vx(), m.vz());
			if (rests) return new Move(State.WALKING, Float.NaN, Keys.NONE, false);
		}
		return walk(m, target);
	}

	/** Moves on to the next step when this one is reached; answers why the walk has to end, or null. */
	private State advance(Motion m) {
		if (next < steps.size() - 1 && standsIn(m, steps.get(next))) {
			last = steps.get(next++);
			ticksOnStep = 0;
		}
		Pos target = steps.get(next);
		if (++ticksOnStep > STEP_TICKS) return State.STUCK;
		if (!onRoute(m, last, target)) return State.OFF_ROUTE;
		if (m.feet().equals(last) && !PathFinder.moves(grid, last).contains(target)) return State.WAY_CHANGED;
		return null;
	}

	private static boolean standsIn(Motion m, Pos step) {
		return m.onGround() && m.feet().equals(step);
	}

	/**
	 * Whether the player is in the column of one of the two steps, no lower than both, and does not stand higher than
	 * both. In the air it may be higher, because slime throws the player up again after a drop.
	 */
	private static boolean onRoute(Motion m, Pos a, Pos b) {
		Pos feet = m.feet();
		boolean column = feet.x() == a.x() && feet.z() == a.z() || feet.x() == b.x() && feet.z() == b.z();
		return column && feet.y() >= Math.min(a.y(), b.y()) && (!m.onGround() || feet.y() <= Math.max(a.y(), b.y()));
	}

	private Move walk(Motion m, Pos target) {
		// A straight step has one side axis; sliding along it leaves the route, for example after a turn on ice. In a
		// drop, both axes matter: the whole body should land in the target's block, not partly in the one behind it.
		boolean dropping = m.feet().x() == target.x() && m.feet().z() == target.z() && m.feet().y() > target.y();
		double overX = dropping || target.x() == last.x() ? m.excessX(target) : 0;
		double overZ = dropping || target.z() == last.z() ? m.excessZ(target) : 0;
		if (canBrake(m, Math.hypot(overX, overZ))) return brake(overX, overZ);

		boolean slidesOff = dropping && m.onGround() && m.restDepth(last, target) > Body.HALF_WIDTH + LEDGE_MARGIN;
		if (slidesOff) return new Move(State.WALKING, Float.NaN, Keys.NONE, false);

		// Going on while the body reaches over a side would drag it through the block at the inner corner, which may burn.
		Pos aim = m.feet().equals(last) && m.reachesOverSide(last, target) ? last : target;
		double dx = aim.x() + BLOCK_CENTER - m.x();
		double dz = aim.z() + BLOCK_CENTER - m.z();
		float yaw = Math.hypot(dx, dz) < AIM_EPSILON ? Float.NaN : yaw(dx, dz);
		boolean jump = m.onGround() && m.blocked() && aim.y() > m.feet().y();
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
