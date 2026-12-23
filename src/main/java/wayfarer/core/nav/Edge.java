package wayfarer.core.nav;

/**
 * Takes a sneaking player out over the edge of the block they stand on, as far as they need to see its side, and back onto it.
 * They look back at the block all the time, so that {@link Walker.Keys#BACK} leads out and {@link Walker.Keys#FORWARD} back.
 */
public final class Edge {
	/** Design choice: with the eyes this far past the edge, the whole side below shows. Cost: at most a tick more to walk. */
	private static final double NEAR = 0.05;
	/**
	 * Design choice: far enough to come to rest short of it, because a tick of sneaking is 0.065 blocks, and 0.1 less than where
	 * the block no longer holds the body up. So the player does not fall either when the keyboard is theirs again and they no
	 * longer sneak. Cost: a push of 0.1 blocks does it then.
	 */
	private static final double FAR = 0.2;
	/** Derived: where the middle of the body, and so the eyes, comes to rest past the edge. */
	public static final double OUT = (NEAR + FAR) / 2;

	private Edge() {
	}

	/** The key to press in this tick on the way out, from {@code block} toward its neighbor {@code beyond}. */
	public static Walker.Keys out(Motion m, Pos block, Pos beyond) {
		double rest = m.restDepth(block, beyond);
		if (rest < NEAR) return Walker.Keys.BACK;
		return rest > FAR ? Walker.Keys.FORWARD : Walker.Keys.NONE;
	}

	/** The key to press in this tick on the way back, until {@link #isBack}. */
	public static Walker.Keys back(Motion m, Pos block, Pos beyond) {
		return m.restDepth(block, beyond) > -Body.HALF_WIDTH ? Walker.Keys.FORWARD : Walker.Keys.NONE;
	}

	/** Whether no part of the body is past the edge any more. Vanilla stops a very slow player early, short of where they slide to. */
	public static boolean isBack(Motion m, Pos block, Pos beyond) {
		return m.depth(block, beyond) <= -Body.HALF_WIDTH;
	}
}
