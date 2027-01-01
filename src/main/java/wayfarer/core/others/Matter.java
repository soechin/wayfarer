package wayfarer.core.others;

import wayfarer.core.result.Kv;

/**
 * Something that has happened to another player and that the AI decides about before it goes on with long work.
 *
 * @param event the line about it, such as {@code player_to_bed name=Alex sleeping=1 needed=2}
 * @param next  what the AI can do about it, as a part of a sentence
 */
public record Matter(String event, String next) {
	/** Why long work has ended, as the replies write it. */
	public static final String STOPPED = "event";
	/** The same as a part of a sentence. */
	public static final String REASON = "something has happened that you decide about first";

	/**
	 * The next step after work that has ended for it.
	 *
	 * @param again the call that goes on with it, such as {@code call mine again}
	 */
	public static String first(String again) {
		return "decide first what to do about what has happened; to go on, " + again;
	}

	/** The line among the events of a reply. */
	String line() {
		return Kv.of(event).quote("hint", next).toString();
	}
}
