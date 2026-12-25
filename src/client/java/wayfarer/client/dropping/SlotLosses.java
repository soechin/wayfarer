package wayfarer.client.dropping;

/**
 * How many items have gone out of the slots of a player's inventory. The server can fill a slot again at once, such as with more of the same from
 * the ground. When the client hears of both between two of its ticks, no tick finds the slot emptier. Mixed into {@code Inventory}.
 */
public interface SlotLosses {
	/** Counts from now on, beginning with 0. */
	void wayfarer$watch();

	/** How many have gone out of the slot with that number, whatever has come into it since; 0 before the first {@link #wayfarer$watch}. */
	int wayfarer$gone(int slot);
}
