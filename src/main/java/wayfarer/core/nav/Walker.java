package wayfarer.core.nav;

import java.util.List;

/**
 * Follows a route one game tick at a time: says which way to face, whether to walk and whether to jump. A step is
 * reached when the player stands in its block.
 */
public final class Walker {
	/**
	 * Design choice: the slowest move measured, a drop of 3, took {@link PathFinder#DROP_TICKS} (14.5) on average;
	 * almost three times that means the step is blocked. Cost: the player may push against something for 2 seconds
	 * before the walk gives up.
	 */
	public static final int STEP_TICKS = 40;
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
		STUCK
	}

	/**
	 * What to do this tick.
	 *
	 * @param yaw  Minecraft yaw in degrees (0 faces south, +z; 90 faces west, -x), or NaN to keep the current facing
	 * @param jump whether to press jump
	 */
	public record Move(State state, float yaw, boolean jump) {
	}

	private final List<Pos> steps;
	private int next;
	private int ticksOnStep;

	/** @param steps the route from {@link PathFinder}, without the start */
	public Walker(List<Pos> steps) {
		this.steps = List.copyOf(steps);
	}

	/**
	 * The most ticks the walk can last: each step gets {@link #STEP_TICKS}, and one more tick reports the result.
	 * The tick that reaches a step already counts toward the next one.
	 */
	public int maxTicks() {
		return steps.size() * STEP_TICKS + 1;
	}

	/**
	 * @param feet     the block the player's feet are in
	 * @param x        the player's exact x
	 * @param z        the player's exact z
	 * @param onGround whether the player stands on something
	 * @param blocked  whether the player ran into something sideways last tick
	 */
	public Move tick(Pos feet, double x, double z, boolean onGround, boolean blocked) {
		if (next < steps.size() && onGround && feet.equals(steps.get(next))) {
			next++;
			ticksOnStep = 0;
		}
		if (next == steps.size()) return new Move(State.ARRIVED, Float.NaN, false);
		if (++ticksOnStep > STEP_TICKS) return new Move(State.STUCK, Float.NaN, false);
		Pos target = steps.get(next);
		double dx = target.x() + BLOCK_CENTER - x;
		double dz = target.z() + BLOCK_CENTER - z;
		float yaw = Math.hypot(dx, dz) < AIM_EPSILON ? Float.NaN : (float) Math.toDegrees(Math.atan2(-dx, dz));
		boolean jump = onGround && blocked && target.y() > feet.y();
		return new Move(State.WALKING, yaw, jump);
	}
}
