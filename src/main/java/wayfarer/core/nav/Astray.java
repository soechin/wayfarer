package wayfarer.core.nav;

/**
 * Tells of a walk that has ended before its goal whether the player looks for the way again from where they are: when they have stepped aside, such as from an arrow, and
 * have not got to another step since. Otherwise something else has moved them, and the AI hears of it.
 */
public final class Astray {
	/** How many steps they had reached when they last stepped aside, or -1 when they are back on the route for sure. */
	private int aside = -1;

	/** Takes note that they have stepped aside, and can be beside the route now. */
	public void steppedAside(int reached) {
		aside = reached;
	}

	/** Whether to look for the way again, for a walk that has ended after so many steps. */
	public boolean looksAgain(int reached) {
		return reached == aside;
	}

	/** Takes note that they are on the route, such as where another one begins. */
	public void isBack() {
		aside = -1;
	}
}
