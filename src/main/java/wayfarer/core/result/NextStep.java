package wayfarer.core.result;

/** Hints that several errors have in common. */
public final class NextStep {
	private NextStep() {
	}

	/**
	 * To call the tool again from another place.
	 *
	 * @param place such as {@code a place beside it}
	 */
	public static String from(String place) {
		return "call goto to " + place + ", then call it again; when goto finds no way, call make_path to that place, which digs and places blocks";
	}
}
