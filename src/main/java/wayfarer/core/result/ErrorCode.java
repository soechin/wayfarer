package wayfarer.core.result;

/**
 * Error codes returned to the AI. {@link #hint()} is the usual next step; a tool may give a more specific one.
 */
public enum ErrorCode {
	INVALID_ARGUMENT(null),
	/** The player is not in a world, e.g. on the title screen. */
	NOT_IN_WORLD("wait for the player to open a world"),
	/** The player paused the AI. */
	PAUSED("wait, and call status to see when you are resumed"),
	/** goto or break_block was called while the player is dead, or the player died meanwhile. */
	DEAD("ask the player to respawn, then call status to see where you are"),
	/** goto found no walking route. */
	NO_PATH("pick another target, or call surroundings to look around"),
	/** goto stopped before the target: a step took too long, or something disturbed the walk. */
	STUCK("call goto again, or pick another target"),
	/** The block must stay; the reason names the rule. */
	NOT_ALLOWED("pick another block"),
	/** break_block found no block there, or the player cannot see or reach it from here. */
	CANNOT_REACH("go closer with goto"),
	/** break_block stopped before the block was gone for good. */
	NOT_BROKEN("call break_block again, or pick another block"),
	/** goto or break_block was called while one of them was still running. */
	BUSY("wait for the current action to finish"),
	/** The game did not answer in time. */
	TIMEOUT("try again"),
	/** A bug in the mod, not a mistake by the AI. */
	INTERNAL("try another approach");

	private final String hint;

	ErrorCode(String hint) {
		this.hint = hint;
	}

	/** The default next step, or null if there is none. */
	public String hint() {
		return hint;
	}
}
