package wayfarer.client.control;

/** What there is to show of an {@link Action} to the player who watches it. */
public interface Watchable {
	/** What the player is doing, for a call that has to wait, such as {@code walking to 1,2,3}. Never null. */
	String doing();
}
