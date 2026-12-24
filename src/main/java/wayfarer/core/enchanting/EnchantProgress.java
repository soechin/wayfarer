package wayfarer.core.enchanting;

import wayfarer.core.control.WaitLimits;

import java.util.List;

/** Follows an item that lies in an enchanting table, one game tick at a time, until the server has told what the table offers for it. */
public final class EnchantProgress {
	public enum State {
		/** Wait for the server. */
		WAITING,
		/** The offers are there. */
		OFFERED,
		/** The item is not in the table any more: the server has put it back. */
		TAKEN_BACK,
		/** The server did not tell of any offer. */
		UNANSWERED
	}

	/**
	 * Design choice: the server tells the enchantments right after the levels, estimated well below a second. Cost: when there is no
	 * enchantment for a level, see {@link Offer#isThere}, the AI waits this long.
	 */
	static final int SHOWN = WaitLimits.SECOND;
	/** Derived: the most game ticks from the first {@link #tick} to a final state. */
	public static final int MAX_TICKS = WaitLimits.UNCONFIRMED + SHOWN + 1;

	private int unanswered;
	private int unshown;

	/**
	 * What has come of it in this tick.
	 *
	 * @param inside whether the item lies in the table
	 * @param offers all three, as far as the server has told them
	 */
	public State tick(boolean inside, List<Offer> offers) {
		if (!inside) return State.TAKEN_BACK;
		// Vanilla: there is always a first offer (EnchantmentHelper.getEnchantmentCost).
		if (offers.stream().allMatch(offer -> offer.level() == 0)) return ++unanswered > WaitLimits.UNCONFIRMED ? State.UNANSWERED : State.WAITING;
		boolean shown = offers.stream().allMatch(offer -> offer.level() == 0 || offer.shows() != null);
		return shown || ++unshown > SHOWN ? State.OFFERED : State.WAITING;
	}
}
