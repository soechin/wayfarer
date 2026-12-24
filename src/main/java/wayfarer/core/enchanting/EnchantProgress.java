package wayfarer.core.enchanting;

import wayfarer.core.control.WaitLimits;

import java.util.List;

/**
 * Follows an item that lies in an enchanting table, one game tick at a time: until the server has told what the table offers for it, and when
 * one of the offers was taken, until the server has enchanted it.
 */
public final class EnchantProgress {
	public enum State {
		/** Wait for the server. */
		WAITING,
		/** The offers are there: take one of them now, or none. This comes only once, so that none is taken twice. */
		OFFERED,
		/** The server has enchanted the item. */
		ENCHANTED,
		/** The item is not in the table any more: the server has put it back. */
		TAKEN_BACK,
		/** The server did not tell of any offer. */
		UNANSWERED,
		/** The server did not say that it has enchanted the item. */
		UNCONFIRMED
	}

	/**
	 * Design choice: the server tells the enchantments right after the levels, estimated well below a second. Cost: when there is no
	 * enchantment for a level, see {@link Offer#isThere}, the AI waits this long.
	 */
	static final int SHOWN = WaitLimits.SECOND;
	/** Derived: the most game ticks from the first {@link #tick} to a final state, over {@link State#OFFERED}. */
	public static final int MAX_TICKS = WaitLimits.UNCONFIRMED + SHOWN + 1 + WaitLimits.UNCONFIRMED + 1;

	private int unanswered;
	private int unshown;
	private boolean offered;
	private int unconfirmed;

	/**
	 * What has come of it in this tick. After {@link State#OFFERED} only when an offer was taken.
	 *
	 * @param inside    whether the item lies in the table
	 * @param offers    all three, as far as the server has told them
	 * @param enchanted whether the item is enchanted
	 */
	public State tick(boolean inside, List<Offer> offers, boolean enchanted) {
		if (enchanted) return State.ENCHANTED;
		if (offered) return ++unconfirmed > WaitLimits.UNCONFIRMED ? State.UNCONFIRMED : State.WAITING;
		if (!inside) return State.TAKEN_BACK;
		// Vanilla: there is always a first offer (EnchantmentHelper.getEnchantmentCost).
		if (offers.stream().allMatch(offer -> offer.level() == 0)) return ++unanswered > WaitLimits.UNCONFIRMED ? State.UNANSWERED : State.WAITING;
		boolean shown = offers.stream().allMatch(offer -> offer.level() == 0 || offer.shows() != null);
		offered = shown || ++unshown > SHOWN;
		return offered ? State.OFFERED : State.WAITING;
	}
}
