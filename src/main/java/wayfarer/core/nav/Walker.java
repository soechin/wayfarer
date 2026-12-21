package wayfarer.core.nav;

import java.util.List;

/**
 * Follows a route one game tick at a time: says which way to face, whether to walk and whether to jump. A step is
 * reached when the player stands in its block.
 */
public final class Walker {
	/**
	 * Design choice: a flat step takes about 5 ticks at vanilla walking speed (4.3 blocks per second) and a jump or a
	 * fall of {@link PathFinder#MAX_DROP} not much more, so a step that takes 2 seconds is blocked. Cost: the player
	 * may push against something for 2 seconds before the walk gives up.
	 */
	public static final int STEP_TICKS = 40;
	/** Below this horizontal distance (blocks) the direction to the step is noise, so the facing is kept. */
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
		double dx = target.x() + 0.5 - x;
		double dz = target.z() + 0.5 - z;
		float yaw = Math.hypot(dx, dz) < AIM_EPSILON ? Float.NaN : (float) Math.toDegrees(Math.atan2(-dx, dz));
		boolean jump = onGround && blocked && target.y() > feet.y();
		return new Move(State.WALKING, yaw, jump);
	}
}
