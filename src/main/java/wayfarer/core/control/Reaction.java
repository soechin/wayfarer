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
	/** @param by the kinds of mobs that attack the player */
	public static Reaction fight(String by) {
		return new Reaction(ErrorCode.ATTACKED, "you are fighting off " + by, "you have been attacked by " + by,
			Kv.of("attacked").put("by", by).put("fighting", true).toString());
	}

	/** Getting out of the breath of the ender dragon. */
	public static Reaction leaveBreath() {
		return new Reaction(ErrorCode.ATTACKED, "you are getting out of the breath of the ender_dragon", "you have been in the breath of the ender_dragon",
			"attacked by=ender_dragon with=dragon_breath escaping=true");
	}

	/** Getting out of lava. */
	public static Reaction escape() {
		return new Reaction(ErrorCode.IN_LAVA, "you are getting out of lava", "you have been in lava", "in_lava escaping=true");
	}
}
