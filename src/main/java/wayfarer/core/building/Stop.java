package wayfarer.core.building;

import wayfarer.core.others.Matter;

import java.util.Locale;

/** Why one call begins with no further block although some are left. */
public enum Stop {
	/** The AI calls again. */
	TIME_UP("the time for one call is over"),
	/** The AI decides about it, and calls again when it wants to go on. */
	EVENT(Matter.REASON),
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

	/** Whether the next call goes on right where this one has ended, because nothing was wrong with the work. */
	public boolean isBreak() {
		return this == TIME_UP || this == EVENT;
	}

	/**
	 * The next step after one of these.
	 *
	 * @param again the call that goes on, such as {@code call build again}
	 */
	public String next(String again) {
		return this == EVENT ? Matter.first(again) : again;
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
