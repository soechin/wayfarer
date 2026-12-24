package wayfarer.core.using;

import wayfarer.core.observe.SeenMob;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

/** When the player does not barter with piglins, and what to say then. Which piglin they barter with is in {@link AnimalRules}. */
public final class BarterRules {
	/** Design choice: a stack, more than one call has the time for. Cost: none, a call that ends before that is followed by another. */
	public static final int MAX_COUNT = 64;
	/** Vanilla: {@code PiglinAi.BARTERING_ITEM}. */
	static final String GOLD = "gold_ingot";

	private BarterRules() {
	}

	/**
	 * Why the player cannot give so many, or null.
	 *
	 * @param count what the AI has said, or null
	 */
	public static ToolResult count(Integer count) {
		return count == null || count >= 1 && count <= MAX_COUNT ? null
			: ToolResult.error(ErrorCode.INVALID_ARGUMENT, "count must be from 1 to " + MAX_COUNT);
	}

	static ToolResult noGold() {
		return ToolResult.error(ErrorCode.NO_ITEM, "you carry no " + GOLD, "smelt raw_gold, or craft it from 9 gold_nugget");
	}

	/**
	 * Why piglins would attack the player instead, or null.
	 *
	 * @param wears   whether they wear something that calms piglins
	 * @param carried id of something like that which they carry, or null
	 */
	public static ToolResult armor(boolean wears, String carried) {
		return wears ? null : ToolResult.error(ErrorCode.NOT_ALLOWED, "piglins attack you, because you wear no gold armor",
			(carried != null ? "equip " + carried : "craft golden_boots from 4 " + GOLD + " and equip them") + " first");
	}

	/** The answer when there is neither a piglin nor a brute. */
	public static ToolResult nobody() {
		return SeenMob.none("piglin", "mobs");
	}

	/**
	 * The answer when the player could not click on a piglin.
	 *
	 * @param busy what keeps them from clicking, or null when that is something else, such as a mob in between
	 */
	public static ToolResult blocked(String busy) {
		return ToolResult.error(ErrorCode.NOT_BARTERED, busy != null ? busy : "something is in the way of the piglin");
	}

	/**
	 * The answer when nothing came of a click. Vanilla ({@code PiglinAi.canAdmire}): only the server knows whether a player has hit the piglin in the
	 * last 400 ticks, or whether it is on its way to gold that lies around.
	 */
	public static ToolResult refused(String pos) {
		return ToolResult.error(ErrorCode.NOT_BARTERED, "the piglin at " + pos + " did not take the " + GOLD, "a piglin takes none for 20 seconds after"
			+ " a player has hit it, nor while it goes for gold on the ground: wait, or go to another one");
	}

	/** The answer when the piglin does not put it away. */
	public static ToolResult unanswered(String pos) {
		return ToolResult.error(ErrorCode.NOT_BARTERED, "the piglin at " + pos + " has looked at the " + GOLD + " for too long; the server may be slow",
			"stay near it, and look with get_surroundings what it throws");
	}
}
