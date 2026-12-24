package wayfarer.core.using;

import wayfarer.core.control.WaitLimits;
import wayfarer.core.items.ArrivalProgress;
import wayfarer.core.result.ToolResult;

/** How long one call goes on bartering. */
public final class BarterProgress {
	/**
	 * Design choice: the reply has to come before the AI gives up waiting for it, which it does after 150 seconds when {@code bin/wayfarer-claude}
	 * has started it. The same as for a road and for fishing. Cost: for many ingots the AI has to call several times.
	 */
	public static final int MAX_TICKS = 140 * WaitLimits.SECOND;
	/** Derived: when an ingot is given now, and what the piglin throws for it is followed, the reply comes in time, however long all that takes. */
	static final int LAST_GIFT = MAX_TICKS - GiftProgress.MAX_TICKS - ArrivalProgress.MAX_TICKS;

	private final int count;
	private int ticks;

	/** @param count how many ingots to give */
	public BarterProgress(int count) {
		this.count = count;
	}

	/** Counts one more game tick. */
	public void tick() {
		ticks++;
	}

	/**
	 * The reply when no further ingot is given, or null when one is.
	 *
	 * @param left how many ingots the player still carries
	 */
	public ToolResult end(Barters barters, int left) {
		if (barters.given() >= count) return barters.told(left, null);
		if (ticks >= LAST_GIFT) return barters.told(left, "time_up");
		if (left > 0) return null;
		return barters.given() == 0 ? BarterRules.noGold() : barters.told(left, "no_gold");
	}
}
