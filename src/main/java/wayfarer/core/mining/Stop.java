package wayfarer.core.mining;

import java.util.Locale;

/** Why one call begins with no further block although some are left. */
public enum Stop {
	/** The AI calls again. */
	TIME_UP("the time for one call is over"),
	INVENTORY_FULL("there is no room in the inventory for what it drops"),
	/** The last tool with which the block drops anything has broken, or is gone. */
	NO_TOOL("you carry no tool any more with which it drops anything"),
	/** A tool that is too good for that would break. */
	TOOL_WEARS_OUT("the only tool with which it drops anything is about to break"),
	/** One thing after another went wrong, as on a server that allows no digging. */
	STUCK("one thing after another went wrong"),
	/** Of the ground or the rock, see {@link GatherRules}. */
	NONE_NEAR("none within " + GatherRules.NEAR + " blocks is as high as your feet or higher, and free of water, lava and what may be built beside it");

	private final String reason;

	Stop(String reason) {
		this.reason = reason;
	}

	/** As a part of a sentence. */
	String reason() {
		return reason;
	}

	/** As it is written in a reply. */
	String word() {
		return name().toLowerCase(Locale.ROOT);
	}
}
