package wayfarer.core.building;

import java.util.Locale;

/** Why one call begins with no further block although some are left. */
public enum Stop {
	/** The AI calls again. */
	TIME_UP("the time for one call is over"),
	/** One thing after another went wrong in the same place, as on a server that allows no placing. */
	STUCK("one thing after another went wrong"),
	/** The AI gets some. */
	NO_BLOCKS("you carry none of the blocks that are still to be placed"),
	/** The AI makes room. Only for work that digs. */
	INVENTORY_FULL("there is no room in the inventory for what is dug");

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
