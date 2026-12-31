package wayfarer.core.control;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;

/**
 * Something that the player does by themselves, as the AI is told of it.
 *
 * @param error what an action answers from when it begins until the AI has been told how it went
 * @param now   what the player is doing
 * @param past  what has happened when it is over
 * @param event the line about it while it goes on
 */
public record Reaction(ErrorCode error, String now, String past, String event) {
	private static final String UNTIL_OUT = "call get_status until it no longer says escaping=true";

	/** @param by the kinds of mobs that attack the player */
	public static Reaction fight(String by) {
		return new Reaction(ErrorCode.ATTACKED, "you are fighting off " + by, "you have been attacked by " + by,
			Kv.of("attacked").put("by", by).put("fighting", true).toString());
	}

	/** Getting out of the breath of the ender dragon. */
	public static Reaction leaveBreath() {
		return new Reaction(ErrorCode.ATTACKED, "you are getting out of the breath of the ender_dragon", "you have been in the breath of the ender_dragon",
			Kv.of("attacked").put("by", "ender_dragon").put("with", "dragon_breath").put("escaping", true).quote("hint", UNTIL_OUT).toString());
	}

	/** Getting out of lava. */
	public static Reaction escape() {
		return new Reaction(ErrorCode.IN_LAVA, "you are getting out of lava", "you have been in lava",
			Kv.of("in_lava").put("escaping", true).quote("hint", UNTIL_OUT).toString());
	}

	/**
	 * The line about a mob that attacks the player and that they do not fight by themselves.
	 *
	 * @param by   its kind
	 * @param away how they get away from it
	 */
	public static String notFought(String by, String away) {
		return Kv.of("attacked").put("by", by).put("fought", false)
			.quote("hint", "you do not fight this one now, and what you were doing went on; when it keeps hurting you, " + away).toString();
	}
}
