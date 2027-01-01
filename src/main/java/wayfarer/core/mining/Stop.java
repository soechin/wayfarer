package wayfarer.core.mining;

import wayfarer.core.others.Matter;

import java.util.Locale;

/** Why one call begins with no further block although some are left. */
public enum Stop {
	/** The AI calls again. */
	TIME_UP("the time for one call is over", "%s"),
	/** The AI decides about it, and calls again when it wants to go on. */
	EVENT(Matter.REASON, Matter.first("%s")),
	INVENTORY_FULL("there is no room in the inventory for what it drops", "make room with drop or chest, then %s"),
	/** The last tool with which the block drops anything, or which the AI has chosen, has broken or is gone. */
	NO_TOOL("you carry no tool any more to mine it with", "craft or choose another tool, then %s"),
	/** A tool that is too good for that would break. */
	TOOL_WEARS_OUT("the only tool to mine it with is about to break", "repair it with anvil, or craft or choose another tool, then %s"),
	/** One thing after another went wrong, as on a server that allows no digging. */
	STUCK("one thing after another went wrong", "go to another place with goto, then %s"),
	/** Of the vein or the tree. */
	NO_MORE("nothing more of it can be mined", "call mine for another vein or tree"),
	/** Of the ground or the rock, see {@link Face}. */
	NONE_NEAR("no place to dig it was found within " + GatherRules.NEAR + " blocks, where what is beside water, lava or something that may be built has to stay",
		"call goto to nearest=, then %s");

	private final String reason;
	private final String next;

	Stop(String reason, String next) {
		this.reason = reason;
		this.next = next;
	}

	/** Whether the next call goes on right where this one has ended, because nothing was wrong with the work. */
	boolean isBreak() {
		return this == TIME_UP || this == EVENT;
	}

	/** As a part of a sentence. */
	String reason() {
		return reason;
	}

	/**
	 * What the AI does then.
	 *
	 * @param again the call that goes on, such as {@code call mine again}
	 */
	String next(String again) {
		return next.formatted(again);
	}

	/** As it is written in a reply. */
	String word() {
		return name().toLowerCase(Locale.ROOT);
	}
}
