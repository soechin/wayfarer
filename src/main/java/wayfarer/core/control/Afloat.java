package wayfarer.core.control;

/** How a player who presses no other key stays at the surface of water, where they can breathe, or of lava, while the AI thinks or does something else. */
public final class Afloat {
	private Afloat() {
	}

	/**
	 * Whether to press jump. Not for one who stands in shallow water with the head out, because they would only hop up and down, nor for one who
	 * rides or flies, because jump does something else then. Under a ceiling it does not help, but does no harm either.
	 */
	public static boolean pressesJump(boolean inLiquid, boolean onGround, boolean eyesInLiquid, boolean rides, boolean flies) {
		return inLiquid && (!onGround || eyesInLiquid) && !rides && !flies;
	}
}
