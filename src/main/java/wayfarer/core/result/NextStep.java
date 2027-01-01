package wayfarer.core.result;

/** Hints that several errors have in common. */
public final class NextStep {
	/** When a mob, another player or the like is in front of what the player has to click on. They can stay there, so that the same call would end the same way. */
	public static final String PAST_WHO_IS_IN_FRONT = from("a place from which nothing is between you and it");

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
