package wayfarer.core.going;

import wayfarer.core.nav.Body;
import wayfarer.core.nav.Pos;

/**
 * How the player gets up a wall that is too high for a jump: on blocks that they place under their own feet, and take away again from above.
 *
 * @param spare how many blocks the player has for it on the whole way. Those that they take away again lie at the foot of the wall then, out of reach.
 */
public record Lift(int spare, Ticks ticks) {
	/**
	 * Design choice: how many blocks at most, for a wall one block higher. Derived: so high that the player gets down again without harm, and so back the
	 * same way. Cost: a wall of 4 blocks or more is one for good.
	 */
	public static final int MOST = Body.MAX_DROP - Body.CLIMB;
	/** For who has no blocks for it. */
	public static final Lift NONE = new Lift(0, (_, _) -> Double.POSITIVE_INFINITY);

	/** How many ticks it takes to place so many at the foot of a wall and to take them away again, besides the walking; without end if that is not possible. */
	public interface Ticks {
		double of(Pos foot, int blocks);
	}
}
