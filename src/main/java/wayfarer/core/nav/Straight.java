package wayfarer.core.nav;

/** The straight ways from where the player is in one tick. */
final class Straight {
	/**
	 * Derived: the farthest that a player is from a step within {@link Guide#AHEAD} of the one they are on, a step more because they need not be
	 * in the middle of it. Farther away than that, something has moved them.
	 */
	private static final double REACH = Guide.AHEAD + 1;

	private final Ground ground;
	private final Motion m;
	/** The place below the player, or null without one that they can fall onto. */
	private final Pos feet;
	/** Whether they stand there, rather than on the edge of something higher, and do not bounce either. */
	private final boolean stands;

	Straight(Grid grid, Motion m) {
		this.m = m;
		ground = new Ground(grid);
		feet = ground.below(m.feet());
		stands = feet != null && m.onGround() && m.vy() <= 0 && Body.isLevel(m.y() - grid.floor(feet));
	}

	/**
	 * Whether the player can go to the middle of that place without looking where they step, see {@link Ground#isOpen}.
	 *
	 * @param room how much of it there has to be on each side of the body
	 */
	boolean isOpen(Pos to, double room) {
		return stands && m.distance(to) <= REACH && ground.isOpen(feet, m.x(), m.z(), to, room);
	}

	/** Whether the player gets to the middle of that place without a step up or down, or touching something. In the air, once they have landed. */
	boolean isLevel(Pos to) {
		boolean lands = feet != null && !m.onGround();
		return (stands || lands) && m.distance(to) <= REACH && ground.isLevel(feet, m.x(), m.z(), to);
	}
}
