package wayfarer.core.result;

/** Hints that several errors have in common. */
public final class NextStep {
	private NextStep() {
	}

	/**
	 * To call the tool again from another place. When there is no way to it, goto says so and names make_path, so that the AI digs up the ground only where it has to.
	 *
	 * @param place such as {@code a place beside it}
	 */
	public static String from(String place) {
		return "call goto to " + place + ", then call it again";
	}
}
