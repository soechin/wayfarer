package wayfarer.core.using;

import wayfarer.core.control.WaitLimits;
import wayfarer.core.items.ArrivalProgress;
import wayfarer.core.others.Matter;
import wayfarer.core.result.ToolResult;

/** How long one call goes on bartering. */
public final class BarterProgress {
	/** Design choice: as long as a call may take. Cost: for many ingots the AI has to call several times. */
	public static final int MAX_TICKS = WaitLimits.LONGEST_CALL;
	/** Derived: when an ingot is given now, and what the piglin throws for it is followed, the reply comes in time, however long all that takes. */
	static final int LAST_GIFT = MAX_TICKS - GiftProgress.MAX_TICKS - ArrivalProgress.MAX_TICKS;

	private static final String AGAIN = "call barter again";

	private final int count;
	private int ticks;
	private boolean windsUp;

	/** @param count how many ingots to give */
	public BarterProgress(int count) {
		this.count = count;
	}

	/** Counts one more game tick. */
	public void tick() {
		ticks++;
	}

	/** No further ingot is given, because something has happened that the AI decides about first. */
	public void windUp() {
		windsUp = true;
	}

	/**
	 * The reply when no further ingot is given, or null when one is.
	 *
	 * @param left how many ingots the player still carries
	 */
	public ToolResult end(Barters barters, int left) {
		if (barters.given() >= count) return barters.told(left, null, null);
		if (windsUp) return barters.told(left, Matter.STOPPED, Matter.first(AGAIN));
		if (ticks >= LAST_GIFT) return barters.told(left, "time_up", AGAIN + " to go on");
		if (left > 0) return null;
		return barters.given() == 0 ? BarterRules.noGold() : barters.told(left, "no_gold", BarterRules.noGold().hint() + ", then call barter again");
	}
}
